package org.ztrust.risk.telecom;

import java.util.Arrays;

/** Minimal RTP header parser/builder. */
public final class RtpPacket {

    public static final int HEADER_LENGTH = 12;

    private final int version;
    private final boolean padding;
    private final boolean extension;
    private final int csrcCount;
    private final boolean marker;
    private final int payloadType;
    private final int sequence;
    private final long timestamp;
    private final long ssrc;
    private final byte[] payload;

    public RtpPacket(int payloadType, boolean marker, int sequence, long timestamp, long ssrc, byte[] payload) {
        this.version = 2;
        this.padding = false;
        this.extension = false;
        this.csrcCount = 0;
        this.marker = marker;
        this.payloadType = payloadType;
        this.sequence = sequence;
        this.timestamp = timestamp;
        this.ssrc = ssrc;
        this.payload = payload;
    }

    private RtpPacket(int version, boolean padding, boolean extension, int csrcCount, boolean marker,
                      int payloadType, int sequence, long timestamp, long ssrc, byte[] payload) {
        this.version = version;
        this.padding = padding;
        this.extension = extension;
        this.csrcCount = csrcCount;
        this.marker = marker;
        this.payloadType = payloadType;
        this.sequence = sequence;
        this.timestamp = timestamp;
        this.ssrc = ssrc;
        this.payload = payload;
    }

    public static RtpPacket parse(byte[] data) {
        if (data.length < HEADER_LENGTH) {
            throw new IllegalArgumentException("RTP packet too short");
        }
        int b0 = data[0] & 0xff;
        int version = b0 >> 6;
        boolean padding = (b0 & 0x20) != 0;
        boolean extension = (b0 & 0x10) != 0;
        int csrcCount = b0 & 0x0f;
        int b1 = data[1] & 0xff;
        boolean marker = (b1 & 0x80) != 0;
        int payloadType = b1 & 0x7f;
        int seq = ((data[2] & 0xff) << 8) | (data[3] & 0xff);
        long ts = ((long) (data[4] & 0xff) << 24) | ((data[5] & 0xff) << 16)
                | ((data[6] & 0xff) << 8) | (data[7] & 0xff);
        long ssrc = ((long) (data[8] & 0xff) << 24) | ((data[9] & 0xff) << 16)
                | ((data[10] & 0xff) << 8) | (data[11] & 0xff);
        int offset = HEADER_LENGTH + csrcCount * 4;
        if (extension && offset + 4 <= data.length) {
            int extLen = ((data[offset + 2] & 0xff) << 8) | (data[offset + 3] & 0xff);
            offset += 4 + extLen * 4;
        }
        int end = data.length;
        if (padding && end > offset) {
            int pad = data[end - 1] & 0xff;
            end = Math.max(offset, end - pad);
        }
        byte[] payload = offset <= end ? Arrays.copyOfRange(data, offset, end) : new byte[0];
        return new RtpPacket(version, padding, extension, csrcCount, marker, payloadType, seq, ts, ssrc, payload);
    }

    public byte[] encode() {
        byte[] out = new byte[HEADER_LENGTH + payload.length];
        out[0] = (byte) ((version << 6) | (padding ? 0x20 : 0) | (extension ? 0x10 : 0) | csrcCount);
        out[1] = (byte) ((marker ? 0x80 : 0) | (payloadType & 0x7f));
        out[2] = (byte) ((sequence >> 8) & 0xff);
        out[3] = (byte) (sequence & 0xff);
        out[4] = (byte) ((timestamp >> 24) & 0xff);
        out[5] = (byte) ((timestamp >> 16) & 0xff);
        out[6] = (byte) ((timestamp >> 8) & 0xff);
        out[7] = (byte) (timestamp & 0xff);
        out[8] = (byte) ((ssrc >> 24) & 0xff);
        out[9] = (byte) ((ssrc >> 16) & 0xff);
        out[10] = (byte) ((ssrc >> 8) & 0xff);
        out[11] = (byte) (ssrc & 0xff);
        System.arraycopy(payload, 0, out, HEADER_LENGTH, payload.length);
        return out;
    }

    public int version() { return version; }
    public boolean marker() { return marker; }
    public int payloadType() { return payloadType; }
    public int sequence() { return sequence; }
    public long timestamp() { return timestamp; }
    public long ssrc() { return ssrc; }
    public byte[] payload() { return payload; }
}
