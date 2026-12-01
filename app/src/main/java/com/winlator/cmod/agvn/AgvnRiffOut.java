/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;

/** A piece of a RIFF file built in memory: chunks and lists, little-endian, each size filled in when it ends. */
final class AgvnRiffOut {
    private byte[] buf = new byte[1 << 14];
    private int size;
    private final ArrayDeque<Integer> open = new ArrayDeque<>();

    /** Starts a chunk; {@link #end} closes it. */
    AgvnRiffOut chunk(String id) {
        tag(id);
        open.push(size);
        return i32(0);
    }

    /** Starts a LIST of {@code type}. */
    AgvnRiffOut list(String type) {
        return chunk("LIST").tag(type);
    }

    /** Ends the chunk started last: its size, and the pad byte an odd size needs. */
    AgvnRiffOut end() {
        int at = open.pop(), length = size - at - 4;
        for (int i = 0; i < 4; i++) buf[at + i] = (byte) (length >> (8 * i));
        return (length & 1) != 0 ? i8(0) : this;
    }

    AgvnRiffOut tag(String id) {
        byte[] b = id.getBytes(StandardCharsets.ISO_8859_1);
        if (b.length != 4) throw new IllegalArgumentException(id);
        for (byte x : b) i8(x);
        return this;
    }

    /** A whole text chunk, zero-terminated (the INFO list's). */
    AgvnRiffOut text(String id, String text) {
        chunk(id);
        for (byte x : text.getBytes(StandardCharsets.US_ASCII)) i8(x);
        return i8(0).end();
    }

    AgvnRiffOut i8(int v) {
        if (size == buf.length) buf = Arrays.copyOf(buf, size * 2);
        buf[size++] = (byte) v;
        return this;
    }

    AgvnRiffOut i16(int v) {
        return i8(v).i8(v >> 8);
    }

    AgvnRiffOut i32(int v) {
        return i16(v).i16(v >> 16);
    }

    /** All of {@code other}, as it is. */
    AgvnRiffOut add(AgvnRiffOut other) {
        for (int i = 0; i < other.size(); i++) i8(other.buf[i]);
        return this;
    }

    int size() {
        if (!open.isEmpty()) throw new IllegalStateException("a chunk is still open");
        return size;
    }

    void writeTo(OutputStream out) throws IOException {
        out.write(buf, 0, size());
    }
}
