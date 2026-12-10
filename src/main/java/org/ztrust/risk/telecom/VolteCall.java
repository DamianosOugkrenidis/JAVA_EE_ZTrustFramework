package org.ztrust.risk.telecom;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Minimal VoLTE call state machine that emits SIP messages. */
public final class VolteCall {

    public enum State { INIT, INVITED, RINGING, ACTIVE, TERMINATED }

    private final String from;
    private final String to;
    private final String callId = "call-" + Long.toHexString(System.nanoTime());
    private State state = State.INIT;
    private String lastSip = "";

    public VolteCall(String from, String to) {
        this.from = from;
        this.to = to;
    }

    public synchronized String invite() {
        Map<String, List<String>> h = new LinkedHashMap<>();
        h.put("Via", List.of("SIP/2.0/UDP 10.0.0.1:5060;branch=z9hG4bK-" + callId));
        h.put("From", List.of("<sip:" + from + "@ztrust>;tag=" + callId));
        h.put("To", List.of("<sip:" + to + "@ztrust>"));
        h.put("Call-ID", List.of(callId));
        h.put("CSeq", List.of("1 INVITE"));
        h.put("Contact", List.of("<sip:" + from + "@10.0.0.1:5060>"));
        h.put("Content-Type", List.of("application/sdp"));
        lastSip = new SipMessage("INVITE sip:" + to + "@ztrust SIP/2.0", h, sdp()).toWire();
        state = State.INVITED;
        return lastSip;
    }

    public synchronized void ringing() {
        state = State.RINGING;
    }

    public synchronized void answer() {
        state = State.ACTIVE;
    }

    public synchronized String terminate() {
        Map<String, List<String>> h = new LinkedHashMap<>();
        h.put("Via", List.of("SIP/2.0/UDP 10.0.0.1:5060;branch=z9hG4bK-" + callId));
        h.put("From", List.of("<sip:" + from + "@ztrust>;tag=" + callId));
        h.put("To", List.of("<sip:" + to + "@ztrust>"));
        h.put("Call-ID", List.of(callId));
        h.put("CSeq", List.of("2 BYE"));
        lastSip = new SipMessage("BYE sip:" + to + "@ztrust SIP/2.0", h, "").toWire();
        state = State.TERMINATED;
        return lastSip;
    }

    private String sdp() {
        return "v=0\r\no=- 0 0 IN IP4 10.0.0.1\r\ns=VoLTE\r\n"
                + "c=IN IP4 10.0.0.1\r\nt=0 0\r\n"
                + "m=audio 49170 RTP/AVP 97 98\r\n"
                + "a=rtpmap:97 AMR-WB/16000\r\na=rtpmap:98 opus/48000\r\n";
    }

    public State state() { return state; }
    public String from() { return from; }
    public String to() { return to; }
    public String callId() { return callId; }
    public String lastSip() { return lastSip; }
}
