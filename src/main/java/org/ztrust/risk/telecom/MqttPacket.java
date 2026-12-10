package org.ztrust.risk.telecom;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Minimal MQTT 3.1.1 packet encode/decode (CONNECT, PUBLISH, DISCONNECT). */
public final class MqttPacket {

    public static final int CONNECT = 1;
    public static final int PUBLISH = 3;
    public static final int DISCONNECT = 14;

    private final int type;
    private final int flags;
    private final byte[] payload;

    public MqttPacket(int type, int flags, byte[] payload) {
        this.type = type;
        this.flags = flags;
        this.payload = payload;
    }

    public static MqttPacket parse(byte[] data) {
        if (data.length < 2) {
            throw new IllegalArgumentException("MQTT packet too short");
        }
        int type = (data[0] & 0xff) >> 4;
        int flags = data[0] & 0x0f;
        int[] rl = decodeLength(data, 1);
        int len = rl[0];
        int idx = rl[1];
        int end = Math.min(idx + len, data.length);
        return new MqttPacket(type, flags, Arrays.copyOfRange(data, idx, end));
    }

    public byte[] encode() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write((type << 4) | (flags & 0x0f));
        int len = payload.length;
        do {
            int digit = len % 128;
            len /= 128;
            if (len > 0) {
                digit |= 0x80;
            }
            out.write(digit);
        } while (len > 0);
        out.writeBytes(payload);
        return out.toByteArray();
    }

    /** For a PUBLISH packet: parses topic (2-byte length + UTF-8) and returns the body. */
    public String topic() {
        if (type != PUBLISH || payload.length < 2) {
            return null;
        }
        int tl = ((payload[0] & 0xff) << 8) | (payload[1] & 0xff);
        if (2 + tl > payload.length) {
            return null;
        }
        return new String(payload, 2, tl, StandardCharsets.UTF_8);
    }

    public String message() {
        if (type != PUBLISH) {
            return null;
        }
        int tl = payload.length >= 2 ? ((payload[0] & 0xff) << 8) | (payload[1] & 0xff) : 0;
        int from = 2 + tl;
        return from <= payload.length ? new String(payload, from, payload.length - from, StandardCharsets.UTF_8) : null;
    }

    public int type() { return type; }
    public int flags() { return flags; }
    public byte[] payload() { return payload; }

    public static byte[] publish(String topic, String message) {
        byte[] t = topic.getBytes(StandardCharsets.UTF_8);
        byte[] m = message.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((t.length >> 8) & 0xff);
        body.write(t.length & 0xff);
        body.writeBytes(t);
        body.writeBytes(m);
        return new MqttPacket(PUBLISH, 0, body.toByteArray()).encode();
    }

    private static int[] decodeLength(byte[] data, int idx) {
        int multiplier = 1;
        int value = 0;
        int i = idx;
        int digit;
        do {
            if (i >= data.length) {
                throw new IllegalArgumentException("bad remaining length");
            }
            digit = data[i++] & 0xff;
            value += (digit & 0x7f) * multiplier;
            multiplier *= 128;
        } while ((digit & 0x80) != 0);
        return new int[] { value, i };
    }
}
