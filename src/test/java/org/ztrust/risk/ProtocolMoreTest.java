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

class ProtocolMoreTest {

    @Test
    void sipMultipleHeadersAndResponse() {
        var m = SipMessage.parse("INVITE sip:x SIP/2.0\r\nVia: a\r\nVia: b\r\nCall-ID: c\r\n\r\nbody");
        assertEquals(2, m.headers().get("Via").size());
        assertEquals("body", m.body());

        var resp = SipMessage.parse("SIP/2.0 404 Not Found\r\nCall-ID: z\r\n\r\n");
        assertFalse(resp.isRequest());
        assertEquals(404, resp.statusCode());
        assertEquals("z", resp.header("Call-ID"));
    }

    @Test
    void sipToWireRoundTrip() {
        var original = SipMessage.parse("INVITE sip:x SIP/2.0\r\nFrom: a\r\nCSeq: 1 INVITE\r\n\r\nv=0");
        var reparsed = SipMessage.parse(original.toWire());
        assertEquals("INVITE", reparsed.method());
        assertEquals("a", reparsed.header("From"));
        assertEquals("v=0", reparsed.body());
    }

    @Test
    void diameterResponseFlag() {
        var response = new DiameterMessage(0x00, 316, 1L, 2L, 3L, "x".getBytes(StandardCharsets.UTF_8));
        var parsed = DiameterMessage.parse(response.encode());
        assertFalse(parsed.isRequest());
        assertEquals(316, parsed.commandCode());
    }

    @Test
    void mqttPublishDecodes() {
        var parsed = MqttPacket.parse(MqttPacket.publish("a/b", "hi"));
        assertEquals(MqttPacket.PUBLISH, parsed.type());
        assertEquals("a/b", parsed.topic());
        assertEquals("hi", parsed.message());
    }

    @Test
    void rtpWithoutMarker() {
        var packet = new RtpPacket(96, false, 1, 0, 1L, new byte[] { 9 });
        var parsed = RtpPacket.parse(packet.encode());
        assertFalse(parsed.marker());
        assertEquals(96, parsed.payloadType());
        assertArrayEquals(new byte[] { 9 }, parsed.payload());
    }

    @Test
    void srtpTamperIsRejected() {
        var ctx = new SrtpContext(new byte[] { 1, 2, 3 }, new byte[] { 4, 5 });
        byte[] protectedBytes = ctx.protect(new byte[] { 10, 20, 30 });
        protectedBytes[protectedBytes.length - 1] ^= 0x01;
        assertThrows(SecurityException.class, () -> ctx.unprotect(protectedBytes));
    }

    @Test
    void rtcpHeaderParsed() {
        var parsed = RtcpPacket.parse(new byte[] { (byte) 0x80, (byte) 201, 0, 1, 1, 2, 3, 4 });
        assertEquals(2, parsed.version());
        assertEquals(201, parsed.packetType());
        assertEquals(0x01020304L, parsed.ssrc());
    }

    @Test
    void volteInviteAndTerminate() {
        var call = new VolteCall("a", "b");
        assertTrue(call.invite().startsWith("INVITE"));
        assertEquals(VolteCall.State.INVITED, call.state());
        assertTrue(call.terminate().startsWith("BYE"));
        assertEquals(VolteCall.State.TERMINATED, call.state());
    }

    @Test
    void sliceManagerDelete() {
        var manager = new SliceManager();
        int before = manager.count();
        var slice = manager.create(4, "000004");
        String id = slice.get("id").toString();
        assertTrue(manager.delete(id));
        assertEquals(before, manager.count());
        assertFalse(manager.delete(id));
    }
}
