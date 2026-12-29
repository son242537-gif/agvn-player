/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The bytes of one file in an exe of Enigma Virtual Box ({@link AgvnWebPackEnigma}): as they lie there, or block by block unpacked. */
final class AgvnWebPackEnigmaFile extends InputStream {
    /** No block is bigger: the packer cuts files into small ones. */
    private static final int MAX_BLOCK = 16 << 20;
    private final RandomAccessFile file;
    private final long end;
    /** For each block its length and two numbers more; null for a file that is not packed. */
    private final ByteBuffer blocks;
    private long at, left;
    private byte[] piece = new byte[0];
    private int read;

    AgvnWebPackEnigmaFile(RandomAccessFile file, long from, long stored, long size) throws IOException {
        this.file = file;
        left = size;
        end = from + stored;
        long list = 0; // how long the list of the blocks is, with these 4 bytes and 4 more
        if (stored != size) list = ByteBuffer.wrap(bytes(from, 4)).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xFFFFFFFFL;
        if (stored != size && (list < 12 || list > Math.min(stored, MAX_BLOCK))) throw new IOException("a bad list of blocks");
        blocks = list == 0 ? null : ByteBuffer.wrap(bytes(from + 8, (int) list - 8)).order(ByteOrder.LITTLE_ENDIAN);
        at = from + list;
    }

    private boolean next() throws IOException {
        if (left == 0) return false;
        if (blocks == null) {
            piece = bytes(at, (int) Math.min(left, 1 << 16));
            at += piece.length;
        } else {
            int length = blocks.remaining() < 4 ? 0 : blocks.getInt();
            blocks.position(Math.min(blocks.limit(), blocks.position() + 8)); // the last may be cut short
            if (length <= 0 || length > MAX_BLOCK || at + length > end) throw new IOException("a bad block");
            piece = AgvnAplib.unpack(bytes(at, length), left);
            at += length;
        }
        left -= piece.length;
        read = 0;
        return true;
    }

    @Override
    public int read(byte[] to, int from, int length) throws IOException {
        if (length == 0) return 0;
        if (read == piece.length && !next()) return -1;
        int n = Math.min(length, piece.length - read);
        System.arraycopy(piece, read, to, from, n);
        read += n;
        return n;
    }

    @Override
    public int read() throws IOException {
        byte[] one = new byte[1];
        return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
    }

    private byte[] bytes(long at, int length) throws IOException {
        if (length < 0 || at + length > file.length()) throw new IOException("past the end of the file");
        byte[] out = new byte[length];
        file.seek(at);
        file.readFully(out);
        return out;
    }
}
