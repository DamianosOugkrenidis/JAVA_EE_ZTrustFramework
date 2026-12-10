package org.ztrust.risk.api;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.telecom.DiameterMessage;
import org.ztrust.risk.telecom.MqttPacket;
import org.ztrust.risk.telecom.RtcpPacket;
import org.ztrust.risk.telecom.RtpPacket;
import org.ztrust.risk.telecom.SipMessage;
import org.ztrust.risk.telecom.SliceManager;
import org.ztrust.risk.telecom.SrtpContext;
import org.ztrust.risk.telecom.VolteCall;

/** Exercises the telecom protocol internals (SIP, Diameter, MQTT, RTP/SRTP/RTCP, VoLTE, slices). */
@Path("/api/telecom/protocols")
@Produces(MediaType.APPLICATION_JSON)
public class TelecomProtocolResource {

    @Inject
    SliceManager slices;

    @GET
    @Path("/sip")
    public Response sip() {
        var invite = "INVITE sip:bob@ztrust SIP/2.0\r\nVia: SIP/2.0/UDP 10.0.0.1:5060\r\n"
                + "From: <sip:alice@ztrust>;tag=1\r\nTo: <sip:bob@ztrust>\r\nCall-ID: abc\r\n"
                + "CSeq: 1 INVITE\r\n\r\nv=0\r\n";
        SipMessage m = SipMessage.parse(invite);
        return Response.ok(Map.of(
                "method", m.method(),
                "isRequest", m.isRequest(),
                "from", m.header("From"),
                "callId", m.header("Call-ID"),
                "bodyLength", m.body().length())).build();
    }

    @GET
    @Path("/diameter")
    public Response diameter() {
        DiameterMessage original = new DiameterMessage(0x80, 316, 16777251L, 1, 2,
                "test".getBytes(StandardCharsets.UTF_8));
        DiameterMessage parsed = DiameterMessage.parse(original.encode());
        return Response.ok(Map.of(
                "version", parsed.version(),
                "commandCode", parsed.commandCode(),
                "applicationId", parsed.applicationId(),
                "isRequest", parsed.isRequest(),
                "payload", new String(parsed.payload(), StandardCharsets.UTF_8))).build();
    }

    @GET
    @Path("/mqtt")
    public Response mqtt() {
        byte[] wire = MqttPacket.publish("telemetry/ue-1", "{\"rsrp\":-85}");
        MqttPacket parsed = MqttPacket.parse(wire);
        return Response.ok(Map.of(
                "type", parsed.type(),
                "topic", parsed.topic(),
                "message", parsed.message())).build();
    }

    @GET
    @Path("/rtp")
    public Response rtp() {
        RtpPacket packet = new RtpPacket(97, true, 1024, 90000, 0x11223344L, new byte[] { 1, 2, 3, 4, 5 });
        RtpPacket parsed = RtpPacket.parse(packet.encode());
        return Response.ok(Map.of(
                "version", parsed.version(),
                "payloadType", parsed.payloadType(),
                "sequence", parsed.sequence(),
                "marker", parsed.marker(),
                "ssrc", parsed.ssrc(),
                "payloadLength", parsed.payload().length)).build();
    }

    @GET
    @Path("/srtp")
    public Response srtp() {
        var ctx = new SrtpContext(new byte[] { 1, 2, 3, 4 }, new byte[] { 9, 8, 7 });
        byte[] plain = new byte[] { 10, 20, 30, 40, 50 };
        byte[] protectedBytes = ctx.protect(plain);
        byte[] restored = ctx.unprotect(protectedBytes);
        return Response.ok(Map.of(
                "protectedLength", protectedBytes.length,
                "roundTripOk", java.util.Arrays.equals(plain, restored))).build();
    }

    @GET
    @Path("/rtcp")
    public Response rtcp() {
        byte[] sr = new byte[] { (byte) 0x80, (byte) 200, 0, 6, 0x11, 0x22, 0x33, 0x44 };
        RtcpPacket parsed = RtcpPacket.parse(sr);
        return Response.ok(Map.of(
                "version", parsed.version(),
                "packetType", parsed.packetType(),
                "ssrc", parsed.ssrc())).build();
    }

    @GET
    @Path("/volte")
    public Response volte() {
        VolteCall call = new VolteCall("alice", "bob");
        call.invite();
        call.ringing();
        call.answer();
        String active = call.state().name();
        call.terminate();
        return Response.ok(Map.of(
                "from", call.from(),
                "to", call.to(),
                "activeState", active,
                "finalState", call.state().name(),
                "inviteIsSipInvite", call.lastSip().startsWith("BYE"))).build();
    }

    @GET
    @Path("/slices")
    public Response slices() {
        return Response.ok(Map.of("count", slices.count(), "slices", slices.list())).build();
    }
}
