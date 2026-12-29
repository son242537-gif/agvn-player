/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.util.Arrays;

/**
 * Unpacks a block packed with aPLib, the format Joergen Ibsen's library writes and programs packed by Enigma Virtual
 * Box use ({@link AgvnWebPackEnigma}); the code is AGVN's own. Bits come from tag bytes, the highest first; whole bytes
 * lie between them where they are needed. Pure Java.
 */
final class AgvnAplib {
    private final byte[] in;
    private final long limit;
    private byte[] out;
    private int at, length, tag, bits;

    private AgvnAplib(byte[] in, long limit) {
        this.in = in;
        this.limit = limit;
        this.out = new byte[(int) Math.min(limit, Math.max(64, in.length * 4L))];
    }

    /** {@code limit}: more than this never comes out of it. An IOException when the block is damaged. */
    static byte[] unpack(byte[] block, long limit) throws IOException {
        try {
            return new AgvnAplib(block, limit).run();
        } catch (IndexOutOfBoundsException e) {
            throw new IOException("the block ends too early", e);
        }
    }

    private byte[] run() throws IOException {
        int last = 0; // the distance of the copy before
        boolean copied = false; // the step before was one
        put(in[at++]);
        while (true) {
            if (bit() == 0) { // a byte as it is
                put(in[at++]);
                copied = false;
            } else if (bit() == 0) { // a copy of any length
                int high = number();
                if (!copied && high == 2) { // from as far back as the last one
                    copy(last, number());
                } else {
                    long distance = ((long) high - (copied ? 2 : 3) << 8) + (in[at++] & 0xFF);
                    if (distance <= 0 || distance > length) throw new IOException("a copy from before the start");
                    last = (int) distance;
                    int count = number();
                    copy(last, last >= 32000 ? count + 2 : last >= 1280 ? count + 1 : last < 128 ? count + 2 : count);
                }
                copied = true;
            } else if (bit() == 0) { // two or three bytes from near, or the end
                int b = in[at++] & 0xFF;
                if (b >> 1 == 0) return Arrays.copyOf(out, length);
                last = b >> 1;
                copy(last, 2 + (b & 1));
                copied = true;
            } else { // one byte from very near, or a zero
                int distance = bit() << 3 | bit() << 2 | bit() << 1 | bit();
                if (distance == 0) put((byte) 0);
                else copy(distance, 1);
                copied = false;
            }
        }
    }

    private int bit() {
        if (bits == 0) {
            tag = in[at++];
            bits = 8;
        }
        return tag >> --bits & 1;
    }

    /** From 2 up: after each bit of it, one that says whether another follows. */
    private int number() throws IOException {
        int n = 1;
        do {
            if (n >= 1 << 29) throw new IOException("a number too big");
            n = n << 1 | bit();
        } while (bit() == 1);
        return n;
    }

    private void copy(int distance, int count) throws IOException {
        if (distance <= 0 || distance > length) throw new IOException("a copy from before the start");
        for (int i = 0; i < count; i++) put(out[length - distance]);
    }

    private void put(byte b) throws IOException {
        if (length >= limit) throw new IOException("more than the file has");
        if (length == out.length) out = Arrays.copyOf(out, (int) Math.min(limit, Math.min(Integer.MAX_VALUE - 8L, length * 2L)));
        out[length++] = b;
    }
}
