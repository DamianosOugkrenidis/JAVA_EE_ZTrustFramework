package org.ztrust.risk.telecom;

import java.util.Arrays;

/** Minimal Diameter message header parser/builder (base protocol). */
public final class DiameterMessage {

    public static final int HEADER_LENGTH = 20;

    private final int version;
    private final int length;
    private final int flags;
    private final int commandCode;
    private final long applicationId;
    private final long hopByHop;
    private final long endToEnd;
    private final byte[] payload;

    public DiameterMessage(int flags, int commandCode, long applicationId,
                           long hopByHop, long endToEnd, byte[] payload) {
        this.version = 1;
        this.length = HEADER_LENGTH + payload.length;
        this.flags = flags;
        this.commandCode = commandCode;
        this.applicationId = applicationId;
        this.hopByHop = hopByHop;
        this.endToEnd = endToEnd;
        this.payload = payload;
    }

    private DiameterMessage(int version, int length, int flags, int commandCode,
                            long applicationId, long hopByHop, long endToEnd, byte[] payload) {
        this.version = version;
        this.length = length;
        this.flags = flags;
        this.commandCode = commandCode;
        this.applicationId = applicationId;
        this.hopByHop = hopByHop;
        this.endToEnd = endToEnd;
        this.payload = payload;
    }

    public static DiameterMessage parse(byte[] data) {
        if (data.length < HEADER_LENGTH) {
            throw new IllegalArgumentException("Diameter message too short");
        }
        int version = data[0] & 0xff;
        int length = ((data[1] & 0xff) << 16) | ((data[2] & 0xff) << 8) | (data[3] & 0xff);
        int flags = data[4] & 0xff;
        int commandCode = ((data[5] & 0xff) << 16) | ((data[6] & 0xff) << 8) | (data[7] & 0xff);
        long app = uint32(data, 8);
        long hop = uint32(data, 12);
        long end = uint32(data, 16);
        int endIdx = Math.min(Math.max(length, HEADER_LENGTH), data.length);
        byte[] payload = Arrays.copyOfRange(data, HEADER_LENGTH, endIdx);
        return new DiameterMessage(version, length, flags, commandCode, app, hop, end, payload);
    }

    public byte[] encode() {
        byte[] out = new byte[HEADER_LENGTH + payload.length];
        out[0] = (byte) version;
        int len = HEADER_LENGTH + payload.length;
        out[1] = (byte) ((len >> 16) & 0xff);
        out[2] = (byte) ((len >> 8) & 0xff);
        out[3] = (byte) (len & 0xff);
        out[4] = (byte) flags;
        out[5] = (byte) ((commandCode >> 16) & 0xff);
        out[6] = (byte) ((commandCode >> 8) & 0xff);
        out[7] = (byte) (commandCode & 0xff);
        putUint32(out, 8, applicationId);
        putUint32(out, 12, hopByHop);
        putUint32(out, 16, endToEnd);
        System.arraycopy(payload, 0, out, HEADER_LENGTH, payload.length);
        return out;
    }

    public boolean isRequest() {
        return (flags & 0x80) != 0;
    }

    public int version() { return version; }
    public int length() { return length; }
    public int flags() { return flags; }
    public int commandCode() { return commandCode; }
    public long applicationId() { return applicationId; }
    public long hopByHop() { return hopByHop; }
    public long endToEnd() { return endToEnd; }
    public byte[] payload() { return payload; }

    private static long uint32(byte[] d, int off) {
        return ((long) (d[off] & 0xff) << 24) | ((d[off + 1] & 0xff) << 16)
                | ((d[off + 2] & 0xff) << 8) | (d[off + 3] & 0xff);
    }

    private static void putUint32(byte[] d, int off, long v) {
        d[off] = (byte) ((v >> 24) & 0xff);
        d[off + 1] = (byte) ((v >> 16) & 0xff);
        d[off + 2] = (byte) ((v >> 8) & 0xff);
        d[off + 3] = (byte) (v & 0xff);
    }
}
