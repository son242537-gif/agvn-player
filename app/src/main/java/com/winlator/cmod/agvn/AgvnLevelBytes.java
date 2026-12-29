/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Bytes of a LevelDB file, read one after the other, and its numbers and checksums ({@link AgvnLevelDb}). */
final class AgvnLevelBytes {
    private static final int[] CRC = new int[256];

    static {
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int bit = 0; bit < 8; bit++) c = (c & 1) != 0 ? c >>> 1 ^ 0x82f63b78 : c >>> 1;
            CRC[i] = c;
        }
    }

    private final byte[] data;
    private final int end;
    int at;

    AgvnLevelBytes(byte[] data) {
        this(data, 0, data.length);
    }

    AgvnLevelBytes(byte[] data, int from, int size) {
        this.data = data;
        at = from;
        end = from + size;
        if (from < 0 || size < 0 || end > data.length || end < from) throw new IndexOutOfBoundsException(from + "+" + size);
    }

    int left() {
        return end - at;
    }

    int next() {
        if (at >= end) throw new IndexOutOfBoundsException("" + at);
        return data[at++] & 0xff;
    }

    long varint() {
        long value = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            int b = next();
            value |= (long) (b & 0x7f) << shift;
            if (b < 0x80) return value;
        }
        throw new IllegalArgumentException("a number without an end");
    }

    long fixed(int size) {
        long value = 0;
        for (int i = 0; i < size; i++) value |= (long) next() << 8 * i;
        return value;
    }

    byte[] bytes(long size) {
        if (size < 0 || size > left()) throw new IndexOutOfBoundsException(size + " of " + left());
        at += (int) size;
        return Arrays.copyOfRange(data, at - (int) size, at);
    }

    /** As many as the number before them says. */
    byte[] bytes() {
        return bytes(varint());
    }

    static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.ISO_8859_1);
    }

    /** CRC-32C, as LevelDB stores it ({@code util/crc32c.h}, Mask). */
    static long checksum(byte[] data, int from, int size) {
        int c = -1;
        for (int i = from; i < from + size; i++) c = CRC[(c ^ data[i]) & 0xff] ^ c >>> 8;
        c = ~c;
        return (c >>> 15 | c << 17) + 0xa282ead8L & 0xffffffffL;
    }

    static void fixed(ByteArrayOutputStream out, long value, int size) {
        for (int i = 0; i < size; i++) out.write((int) (value >>> 8 * i));
    }

    static void bytes(ByteArrayOutputStream out, byte[] data) {
        int size = data.length;
        for (; size >= 0x80; size >>>= 7) out.write(size | 0x80);
        out.write(size);
        out.write(data, 0, data.length);
    }
}
