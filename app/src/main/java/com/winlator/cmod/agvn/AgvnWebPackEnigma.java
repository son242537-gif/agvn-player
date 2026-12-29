/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The files packed in an exe by Enigma Virtual Box ({@link AgvnWebPack}). The layout is the one evbunpack
 * (github.com/mos9527/evbunpack, Apache-2.0) documents; the code is AGVN's own. After "EVB\0" and 60 bytes comes a
 * table: its size, then each file and folder in the order of the tree, a folder with how many things are right in it.
 * The files' bytes follow the table in the same order, as they are or in blocks packed with aPLib ({@link AgvnAplib}).
 * An older kind of Enigma Virtual Box lays them out differently: its table does not add up here, and is left alone.
 */
final class AgvnWebPackEnigma implements AgvnArchiveReader {
    /** Where the packed program finds its own folder. */
    private static final String GAME_FOLDER = "%DEFAULT FOLDER%";
    private static final int FILE = 2, DIR = 3;
    /** The mark is looked for this far into the packer's section; a table is no bigger than this either. */
    private static final int LOOK = 64 << 20;
    private static final int MAX_DEPTH = 64;

    private static final class Packed {
        long at, stored, size;
    }

    private final RandomAccessFile file;
    private final List<Item> items = new ArrayList<>();
    private final List<Packed> places = new ArrayList<>();
    /** The table while it is read, and where the bytes of the next file are. */
    private ByteBuffer table;
    private long next;

    private AgvnWebPackEnigma(RandomAccessFile file) {
        this.file = file;
    }

    /** Null for an exe this was not packed with, or whose files cannot be told. */
    static AgvnWebPackEnigma open(File exe) throws IOException {
        RandomAccessFile in = new RandomAccessFile(exe, "r");
        AgvnWebPackEnigma found = null;
        try {
            for (long at = section(in), end = at + LOOK; at >= 0 && found == null; ) {
                at = mark(in, at, Math.min(end, in.length()));
                if (at < 0) break;
                AgvnWebPackEnigma pack = new AgvnWebPackEnigma(in);
                if (pack.read(at)) found = pack;
                at += 4;
            }
        } finally {
            if (found == null) in.close();
        }
        return found;
    }

    /** Where the packer's section begins, or -1. */
    private static long section(RandomAccessFile in) throws IOException {
        AgvnPeFacts.Header h = AgvnPeFacts.Header.read(in);
        for (int i = 0; h != null && i < h.count; i++) {
            if (new String(h.table, i * 40, 8, StandardCharsets.US_ASCII).equals(".enigma1"))
                return ByteBuffer.wrap(h.table).order(ByteOrder.LITTLE_ENDIAN).getInt(i * 40 + 20) & 0xFFFFFFFFL;
        }
        return -1;
    }

    private static long mark(RandomAccessFile in, long from, long to) throws IOException {
        byte[] buf = new byte[1 << 20];
        for (long at = from; at < to; at += buf.length - 3) {
            in.seek(at);
            int n = 0, r;
            while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
            for (int i = 0; i + 4 <= n; i++) if (buf[i] == 'E' && buf[i + 1] == 'V' && buf[i + 2] == 'B' && buf[i + 3] == 0) return at + i;
            if (n < buf.length) break;
        }
        return -1;
    }

    /** Reads the table of the mark at {@code mark}; false when it does not add up. */
    private boolean read(long mark) throws IOException {
        if (mark + 80 > file.length()) return false;
        byte[] main = new byte[16];
        file.seek(mark + 64);
        file.readFully(main);
        ByteBuffer head = ByteBuffer.wrap(main).order(ByteOrder.LITTLE_ENDIAN);
        long size = head.getInt(0) & 0xFFFFFFFFL;
        int count = head.getInt(12);
        next = mark + 68 + size;
        if (size < 12 || size > LOOK || next > file.length() || count <= 0) return false;
        byte[] rest = new byte[(int) (next - mark - 79)]; // the first entry begins with the last byte of what was read
        file.seek(mark + 79);
        file.readFully(rest);
        table = ByteBuffer.wrap(rest).order(ByteOrder.LITTLE_ENDIAN);
        try {
            for (int i = 0; i < count; i++) if (!entry(null, 0)) return false;
            return !items.isEmpty() && next <= file.length();
        } catch (java.nio.BufferUnderflowException | IllegalArgumentException e) {
            return false;
        } finally {
            table = null;
        }
    }

    /** One file, or a folder with all in it. {@code parent}: "" for the program's own folder, null above it. */
    private boolean entry(String parent, int depth) {
        if (depth > MAX_DEPTH) return false;
        skip(12);
        int count = table.getInt();
        StringBuilder name = new StringBuilder();
        for (char c; (c = table.getChar()) != 0; ) name.append(c);
        int type = table.get();
        if (name.length() == 0 || name.indexOf("/") >= 0 || name.indexOf("\\") >= 0 || name.indexOf(":") >= 0) return false;
        // what is beside the program's folder goes into Windows' own folders: no part of the game
        String path = parent != null ? parent + name : name.toString().equalsIgnoreCase(GAME_FOLDER) ? "" : null;
        if (type == FILE) {
            Packed p = new Packed();
            skip(2);
            p.size = table.getInt() & 0xFFFFFFFFL;
            skip(4 + 3 * 8 + 15);
            p.stored = table.getInt() & 0xFFFFFFFFL;
            p.at = next;
            next += p.stored;
            if (parent == null) return true;
            items.add(new Item(path, p.size, false, false));
            places.add(p);
            return true;
        }
        if (type != DIR || count < 0) return false;
        skip(25);
        String inside = path == null || path.isEmpty() ? path : path + "/";
        for (int i = 0; i < count; i++) if (!entry(inside, depth + 1)) return false;
        return true;
    }

    private void skip(int bytes) {
        table.position(table.position() + bytes);
    }

    @Override
    public List<Item> items() {
        return items;
    }

    @Override
    public InputStream open(int index) throws IOException {
        Packed p = places.get(index);
        return new AgvnWebPackEnigmaFile(file, p.at, p.stored, p.size);
    }

    @Override
    public AgvnUnpackException failure(Exception e, Item item, boolean verified) {
        return new AgvnUnpackException(Reason.DAMAGED, item != null ? item.path : null, 0, e);
    }

    @Override
    public void close() {
        try {
            file.close();
        } catch (IOException ignored) {
            // nothing was written through it
        }
    }
}
