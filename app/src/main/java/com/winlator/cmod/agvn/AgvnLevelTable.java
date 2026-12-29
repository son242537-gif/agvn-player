/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.util.Arrays;
import java.util.function.BiConsumer;

/** A LevelDB table file (.ldb), and Snappy, which its blocks are packed with ({@link AgvnLevelDb}). */
final class AgvnLevelTable {
    private static final long MAGIC = 0xdb4775248b80fb57L;
    private static final int FOOTER = 48, MAX_BLOCK = 64 << 20;

    private AgvnLevelTable() {}

    /** Each entry of the table to {@code out}: its key, and its value with its place in time. */
    static void read(byte[] file, BiConsumer<String, AgvnLevelDb.Value> out) throws IOException {
        AgvnLevelBytes footer = new AgvnLevelBytes(file, file.length - FOOTER, FOOTER);
        if (new AgvnLevelBytes(file, file.length - 8, 8).fixed(8) != MAGIC) throw new IOException("no table");
        footer.varint(); // the filters'
        footer.varint();
        byte[] index = block(file, footer.varint(), footer.varint());
        IOException[] wrong = {null};
        entries(index, (key, handle) -> {
            AgvnLevelBytes at = new AgvnLevelBytes(handle);
            try {
                entries(block(file, at.varint(), at.varint()), (internal, value) -> {
                    int size = internal.length - 8; // then a kind and a number in time
                    long tag = new AgvnLevelBytes(internal, size, 8).fixed(8);
                    out.accept(AgvnLevelBytes.text(Arrays.copyOf(internal, size)),
                            new AgvnLevelDb.Value(tag >>> 8, (tag & 0xff) == 1 ? value : null));
                });
            } catch (IOException e) {
                wrong[0] = e;
            }
        });
        if (wrong[0] != null) throw wrong[0];
    }

    private static byte[] block(byte[] file, long from, long size) throws IOException {
        AgvnLevelBytes in = new AgvnLevelBytes(file, (int) from, (int) size + 5);
        byte[] data = in.bytes(size);
        int kind = in.next();
        if (in.fixed(4) != AgvnLevelBytes.checksum(file, (int) from, (int) size + 1)) throw new IOException("a damaged block");
        if (kind > 1) throw new IOException("a block packed in a way of its own: " + kind);
        return kind == 1 ? unpack(data) : data;
    }

    /** The entries of a block, each key without what it shares with the one before. */
    private static void entries(byte[] block, BiConsumer<byte[], byte[]> out) {
        int restarts = (int) new AgvnLevelBytes(block, block.length - 4, 4).fixed(4);
        AgvnLevelBytes in = new AgvnLevelBytes(block, 0, block.length - 4 - 4 * restarts);
        byte[] key = new byte[0];
        while (in.left() > 0) {
            int shared = (int) in.varint(), rest = (int) in.varint();
            long size = in.varint();
            byte[] end = in.bytes(rest);
            if (shared < 0 || shared > key.length) throw new IllegalArgumentException("a key of " + shared);
            key = Arrays.copyOf(key, shared + rest);
            System.arraycopy(end, 0, key, shared, rest);
            out.accept(key, in.bytes(size));
        }
    }

    /** Snappy's block format (format_description.txt of google/snappy). */
    static byte[] unpack(byte[] packed) throws IOException {
        AgvnLevelBytes in = new AgvnLevelBytes(packed);
        long whole = in.varint();
        if (whole > MAX_BLOCK) throw new IOException(whole + " bytes in a block");
        byte[] out = new byte[(int) whole];
        int at = 0;
        while (in.left() > 0) {
            int tag = in.next(), size, back;
            if ((tag & 3) == 0) {
                size = tag >> 2;
                if (size >= 60) size = (int) in.fixed(size - 59);
                byte[] own = in.bytes(size + 1);
                System.arraycopy(own, 0, out, at, own.length);
                at += own.length;
                continue;
            }
            if ((tag & 3) == 1) {
                size = (tag >> 2 & 7) + 4;
                back = (tag >> 5) << 8 | in.next();
            } else {
                size = (tag >> 2) + 1;
                back = (int) in.fixed((tag & 3) == 2 ? 2 : 4);
            }
            if (back <= 0 || back > at) throw new IOException("a damaged block");
            for (int i = 0; i < size; i++, at++) out[at] = out[at - back]; // the two may overlap
        }
        if (at != out.length) throw new IOException("a damaged block");
        return out;
    }
}
