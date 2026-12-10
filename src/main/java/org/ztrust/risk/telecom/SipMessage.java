package org.ztrust.risk.telecom;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Minimal SIP message parser/builder (request line or status line + headers + body). */
public final class SipMessage {

    private final String startLine;
    private final Map<String, List<String>> headers;
    private final String body;

    public SipMessage(String startLine, Map<String, List<String>> headers, String body) {
        this.startLine = startLine;
        this.headers = headers;
        this.body = body;
    }

    public static SipMessage parse(String raw) {
        String[] lines = raw.replace("\r\n", "\n").split("\n", -1);
        String start = lines.length > 0 ? lines[0].trim() : "";
        Map<String, List<String>> h = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        int i = 1;
        for (; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) {
                i++;
                break;
            }
            int c = line.indexOf(':');
            if (c > 0) {
                String name = line.substring(0, c).trim();
                String value = line.substring(c + 1).trim();
                h.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            }
        }

        StringBuilder b = new StringBuilder();
        for (; i < lines.length; i++) {
            if (b.length() > 0) {
                b.append('\n');
            }
            b.append(lines[i]);
        }
        return new SipMessage(start, h, b.toString());
    }

    public boolean isRequest() {
        return !startLine.startsWith("SIP/2.0");
    }

    public String method() {
        return isRequest() ? startLine.split(" ")[0] : "";
    }

    public int statusCode() {
        try {
            return isRequest() ? -1 : Integer.parseInt(startLine.split(" ")[1]);
        } catch (Exception e) {
            return -1;
        }
    }

    public String header(String name) {
        List<String> values = headers.get(name);
        return values == null || values.isEmpty() ? null : values.get(0);
    }

    public Map<String, List<String>> headers() { return headers; }
    public String body() { return body; }
    public String startLine() { return startLine; }

    public String toWire() {
        StringBuilder sb = new StringBuilder(startLine).append("\r\n");
        for (var e : headers.entrySet()) {
            for (var v : e.getValue()) {
                sb.append(e.getKey()).append(": ").append(v).append("\r\n");
            }
        }
        sb.append("\r\n").append(body);
        return sb.toString();
    }

    public static Map<String, List<String>> newHeaders() {
        return new LinkedHashMap<>();
    }
}
