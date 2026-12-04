/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import org.tukaani.xz.LZMAInputStream;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reads the files of an NSIS installer that is not "solid", by the app's recipe for it ({@link AgvnRtpRecipe#blocks}):
 * the RTPs of RPG Maker 2000 and 2003. The installer is read as data, front to back, and never run. Pure Java.
 */
final class AgvnRtpBlocks {
    private AgvnRtpBlocks() {}

    /** Every file of the recipe out of {@code in}, the installer from its first byte, into {@code fresh}. */
    static void read(InputStream in, AgvnRtpRecipe r, File fresh, byte[] buffer, AgvnRtpUnpack.Progress progress,
            AtomicBoolean cancel) throws IOException {
        long at = 0, done = 0;
        for (AgvnRtpRecipe.Item item : r.items) {
            at = block(in, r, item, at, fresh, buffer, cancel);
            progress.at(done += item.size, r.bytes);
        }
    }

    /**
     * One file of an NSIS installer: at {@code item.offset} a 4-byte length (top bit: packed with LZMA, each block a
     * stream of its own), then the data. {@code at}: how far the installer has been read; returns the new place.
     */
    private static long block(InputStream in, AgvnRtpRecipe r, AgvnRtpRecipe.Item item, long at, File fresh,
            byte[] buffer, AtomicBoolean cancel) throws IOException {
        byte[] head = new byte[5];
        AgvnRtpUnpack.skip(in, item.offset - at);
        AgvnRtpUnpack.readFully(in, head, 4);
        int word = AgvnRtpUnpack.int32(head, 0);
        Block block = new Block(in, word & 0x7fffffffL);
        long end = item.offset + 4 + block.left;
        if (word < 0) {
            AgvnRtpUnpack.readFully(block, head, 5);
            int dict = AgvnRtpUnpack.int32(head, 1);
            if ((head[0] & 0xff) != r.props || dict != r.dict) throw new IOException("not the recipe's installer");
            // room for the file and no more: nothing in it points further back than its own start
            int room = (int) Math.max(4096, Math.min(dict, item.size));
            AgvnRtpUnpack.write(new LZMAInputStream(block, -1, head[0], room), item, fresh, buffer, cancel);
        } else {
            if (block.left != item.size) throw new IOException("not the recipe's installer: " + item.path);
            AgvnRtpUnpack.write(block, item, fresh, buffer, cancel);
        }
        AgvnRtpUnpack.skip(block, block.left); // the end mark of a packed block
        return end;
    }

    /** At most {@code left} bytes of the installer: one block. */
    private static final class Block extends java.io.FilterInputStream {
        long left;

        Block(InputStream in, long left) {
            super(in);
            this.left = left;
        }

        @Override
        public int read() throws IOException {
            int b = left > 0 ? in.read() : -1;
            if (b >= 0) left--;
            return b;
        }

        @Override
        public int read(byte[] into, int from, int count) throws IOException {
            int n = left > 0 ? in.read(into, from, (int) Math.min(count, left)) : -1;
            if (n > 0) left -= n;
            return n;
        }
    }
}
