package org.ztrust.risk.telecom;

/** Minimal RTCP packet parser (SR/RR): version, type, length, sender SSRC. */
public final class RtcpPacket {

    private final int version;
    private final int packetType;
    private final int lengthWords;
    private final long ssrc;

    private RtcpPacket(int version, int packetType, int lengthWords, long ssrc) {
        this.version = version;
        this.packetType = packetType;
        this.lengthWords = lengthWords;
        this.ssrc = ssrc;
    }

    public static RtcpPacket parse(byte[] data) {
        if (data.length < 8) {
            throw new IllegalArgumentException("RTCP packet too short");
        }
        int b0 = data[0] & 0xff;
        int version = b0 >> 6;
        int packetType = data[1] & 0xff;
        int lengthWords = ((data[2] & 0xff) << 8) | (data[3] & 0xff);
        long ssrc = ((long) (data[4] & 0xff) << 24) | ((data[5] & 0xff) << 16)
                | ((data[6] & 0xff) << 8) | (data[7] & 0xff);
        return new RtcpPacket(version, packetType, lengthWords, ssrc);
    }

    public int version() { return version; }
    public int packetType() { return packetType; }
    public int lengthWords() { return lengthWords; }
    public long ssrc() { return ssrc; }
}
