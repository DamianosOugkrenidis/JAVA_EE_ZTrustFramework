package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.telecom.DiameterMessage;
import org.ztrust.risk.telecom.MqttPacket;
import org.ztrust.risk.telecom.RtcpPacket;
import org.ztrust.risk.telecom.RtpPacket;
import org.ztrust.risk.telecom.SipMessage;
import org.ztrust.risk.telecom.SliceManager;
import org.ztrust.risk.telecom.SrtpContext;
import org.ztrust.risk.telecom.VolteCall;

class ProtocolTest {

    @Test
    void sipRequestAndResponseParsing() {
        var invite = SipMessage.parse("INVITE sip:bob@ztrust SIP/2.0\r\n"
                + "Via: SIP/2.0/UDP 10.0.0.1\r\nFrom: <sip:alice@ztrust>;tag=1\r\n"
                + "Call-ID: abc\r\nCSeq: 1 INVITE\r\n\r\nv=0");
        assertTrue(invite.isRequest());
        assertEquals("INVITE", invite.method());
        assertEquals("<sip:alice@ztrust>;tag=1", invite.header("From"));
        assertEquals("abc", invite.header("Call-ID"));
        assertEquals("v=0", invite.body());

        var response = SipMessage.parse("SIP/2.0 200 OK\r\nCall-ID: xyz\r\n\r\n");
        assertFalse(response.isRequest());
        assertEquals(200, response.statusCode());
        assertEquals("xyz", response.header("Call-ID"));
    }

    @Test
    void diameterRoundTrip() {
        var original = new DiameterMessage(0x80, 316, 16777251L, 11, 22,
                "hello".getBytes(StandardCharsets.UTF_8));
        var parsed = DiameterMessage.parse(original.encode());
        assertEquals(1, parsed.version());
        assertEquals(316, parsed.commandCode());
        assertEquals(16777251L, parsed.applicationId());
        assertTrue(parsed.isRequest());
        assertEquals("hello", new String(parsed.payload(), StandardCharsets.UTF_8));
    }

    @Test
    void mqttPublishRoundTrip() {
        byte[] wire = MqttPacket.publish("telemetry/ue-1", "{\"rsrp\":-85}");
        var parsed = MqttPacket.parse(wire);
        assertEquals(MqttPacket.PUBLISH, parsed.type());
        assertEquals("telemetry/ue-1", parsed.topic());
        assertEquals("{\"rsrp\":-85}", parsed.message());
    }

    @Test
    void rtpRoundTrip() {
        var packet = new RtpPacket(97, true, 1024, 90000, 0x11223344L, new byte[] { 1, 2, 3, 4 });
        var parsed = RtpPacket.parse(packet.encode());
        assertEquals(2, parsed.version());
        assertEquals(97, parsed.payloadType());
        assertEquals(1024, parsed.sequence());
        assertTrue(parsed.marker());
        assertEquals(0x11223344L, parsed.ssrc());
        assertArrayEquals(new byte[] { 1, 2, 3, 4 }, parsed.payload());
    }

    @Test
    void srtpProtectUnprotect() {
        var ctx = new SrtpContext(new byte[] { 1, 2, 3, 4 }, new byte[] { 9, 8, 7 });
        byte[] plain = new byte[] { 10, 20, 30, 40, 50 };
        byte[] protectedBytes = ctx.protect(plain);
        assertNotEquals(new String(plain), new String(protectedBytes));
        assertArrayEquals(plain, ctx.unprotect(protectedBytes));
    }

    @Test
    void rtcpParsing() {
        byte[] sr = new byte[] { (byte) 0x80, (byte) 200, 0, 6, 0x11, 0x22, 0x33, 0x44 };
        var parsed = RtcpPacket.parse(sr);
        assertEquals(2, parsed.version());
        assertEquals(200, parsed.packetType());
        assertEquals(0x11223344L, parsed.ssrc());
    }

    @Test
    void volteLifecycle() {
        var call = new VolteCall("alice", "bob");
        assertEquals(VolteCall.State.INIT, call.state());
        assertTrue(call.invite().startsWith("INVITE"));
        assertEquals(VolteCall.State.INVITED, call.state());
        call.ringing();
        call.answer();
        assertEquals(VolteCall.State.ACTIVE, call.state());
        assertTrue(call.terminate().startsWith("BYE"));
        assertEquals(VolteCall.State.TERMINATED, call.state());
    }

    @Test
    void sliceManagerCreateList() {
        var manager = new SliceManager();
        int before = manager.count();
        manager.create(3, "000003");
        assertEquals(before + 1, manager.count());
        assertFalse(manager.list().isEmpty());
    }
}
