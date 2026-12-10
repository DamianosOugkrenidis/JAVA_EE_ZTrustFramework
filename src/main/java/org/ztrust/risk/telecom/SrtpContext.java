package org.ztrust.risk.telecom;

import java.util.Arrays;

/**
 * Demo SRTP-like protection: applies a deterministic XOR keystream + a 10-byte
 * authentication tag. This models the SRTP transform for the prototype; it is
 * NOT a production SRTP implementation (which uses AES-CTR + HMAC-SHA1).
 */
public final class SrtpContext {

    private final byte[] key;
    private final byte[] salt;

    public SrtpContext(byte[] key, byte[] salt) {
        this.key = key.clone();
        this.salt = salt.clone();
    }

    public byte[] protect(byte[] rtp) {
        byte[] out = keystreamXor(rtp);
        byte[] tag = tag(out);
        byte[] result = Arrays.copyOf(out, out.length + tag.length);
        System.arraycopy(tag, 0, result, out.length, tag.length);
        return result;
    }

    public byte[] unprotect(byte[] srtp) {
        if (srtp.length < 10) {
            throw new IllegalArgumentException("SRTP packet too short");
        }
        byte[] body = Arrays.copyOfRange(srtp, 0, srtp.length - 10);
        byte[] tag = Arrays.copyOfRange(srtp, srtp.length - 10, srtp.length);
        if (!Arrays.equals(tag, tag(body))) {
            throw new SecurityException("SRTP authentication failed");
        }
        return keystreamXor(body);
    }

    private byte[] keystreamXor(byte[] input) {
        byte[] out = new byte[input.length];
        for (int i = 0; i < input.length; i++) {
            out[i] = (byte) (input[i] ^ key[i % key.length] ^ salt[i % salt.length]);
        }
        return out;
    }

    private byte[] tag(byte[] body) {
        int h = 1;
        for (byte b : body) {
            h = 31 * h + b;
        }
        byte[] tag = new byte[10];
        for (int i = 0; i < 10; i++) {
            tag[i] = (byte) ((h >> (i * 3)) & 0xff);
        }
        return tag;
    }
}
