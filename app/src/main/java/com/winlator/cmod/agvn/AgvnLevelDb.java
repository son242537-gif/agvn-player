/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * A LevelDB folder, in which Chromium keeps localStorage: what NW.js and Electron games on Windows save. Written from
 * LevelDB's description of its files (doc/log_format.md, doc/table_format.md, doc/impl.md). It reads all that is in it,
 * and adds changes as LevelDB does, in a log file of their own that its next start takes in; no file there is changed.
 * Only while nothing has the folder open. Keys are given as ISO-8859-1 text, a character for a byte.
 */
final class AgvnLevelDb {
    /** Larger than this is no game's saves, and too much for the app's memory. */
    private static final long MAX_BYTES = 96L << 20;
    private static final int BLOCK = 32768, HEADER = 7;

    /** A value, null for a key that was deleted, and which of two is the later. */
    static final class Value {
        final long sequence;
        final byte[] bytes;

        Value(long sequence, byte[] bytes) {
            this.sequence = sequence;
            this.bytes = bytes;
        }
    }

    private final File dir;
    private final Map<String, Value> all = new HashMap<>();
    private final Set<Long> tables = new HashSet<>();
    /** The first log that is not in a table yet, and the one before it, 0 for none. */
    private long log, previous;
    private long sequence, highest;

    private AgvnLevelDb(File dir) {
        this.dir = dir;
    }

    /** True for a folder that holds one. */
    static boolean is(File dir) {
        return new File(dir, "CURRENT").isFile();
    }

    /** What is in {@code dir}. */
    static AgvnLevelDb open(File dir) throws IOException {
        try {
            AgvnLevelDb db = new AgvnLevelDb(dir);
            db.read();
            return db;
        } catch (IndexOutOfBoundsException | NegativeArraySizeException | IllegalArgumentException e) {
            throw new IOException("damaged: " + dir, e);
        }
    }

    /** The keys that are there, with their values. */
    Map<String, byte[]> values() {
        Map<String, byte[]> live = new TreeMap<>();
        for (Map.Entry<String, Value> e : all.entrySet()) if (e.getValue().bytes != null) live.put(e.getKey(), e.getValue().bytes);
        return live;
    }

    private void read() throws IOException {
        String current = new String(Files.readAllBytes(new File(dir, "CURRENT").toPath()), StandardCharsets.UTF_8).trim();
        if (!current.matches("MANIFEST-\\d+")) throw new IOException("no database: " + dir);
        for (byte[] edit : records(new File(dir, current))) edit(new AgvnLevelBytes(edit));
        long size = 0;
        List<Long> logs = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) {
            size += f.length();
            String number = f.getName().replaceFirst("\\.(log|ldb|sst)$", "");
            if (number.matches("\\d{1,18}")) highest = Math.max(highest, Long.parseLong(number));
            boolean live = f.getName().matches("\\d{1,18}\\.log");
            if (live && (Long.parseLong(number) >= log || Long.parseLong(number) == previous)) logs.add(Long.parseLong(number));
        }
        if (size > MAX_BYTES) throw new IOException(size + " bytes in " + dir);
        for (long table : tables) {
            File ldb = file(table, "ldb");
            AgvnLevelTable.read(Files.readAllBytes((ldb.isFile() ? ldb : file(table, "sst")).toPath()), this::put);
        }
        Collections.sort(logs);
        for (long number : logs) for (byte[] batch : records(file(number, "log"))) batch(new AgvnLevelBytes(batch));
    }

    private File file(long number, String kind) {
        return new File(dir, String.format(java.util.Locale.ROOT, "%06d.%s", number, kind));
    }

    private void put(String key, Value value) {
        sequence = Math.max(sequence, value.sequence);
        Value had = all.get(key);
        if (had == null || had.sequence <= value.sequence) all.put(key, value);
    }

    /** One change of the list of files ({@code db/version_edit.cc}). */
    private void edit(AgvnLevelBytes in) throws IOException {
        while (in.left() > 0) {
            int tag = (int) in.varint();
            switch (tag) {
                case 1: in.bytes(); break; // the comparator's name
                case 2: log = in.varint(); break;
                case 3: highest = Math.max(highest, in.varint() - 1); break;
                case 4: sequence = Math.max(sequence, in.varint()); break;
                case 5: in.varint(); in.bytes(); break;
                case 6: in.varint(); tables.remove(in.varint()); break;
                case 7:
                    in.varint();
                    tables.add(in.varint());
                    in.varint();
                    in.bytes();
                    in.bytes();
                    break;
                case 9: previous = in.varint(); break;
                default: throw new IOException("an unknown entry " + tag);
            }
        }
    }

    private void batch(AgvnLevelBytes in) {
        long at = in.fixed(8), count = in.fixed(4);
        for (long i = 0; i < count; i++) {
            boolean set = in.next() == 1;
            put(AgvnLevelBytes.text(in.bytes()), new Value(at + i, set ? in.bytes() : null));
        }
    }

    /** The records of a log file, up to the first that was cut short. */
    private static List<byte[]> records(File file) throws IOException {
        byte[] data = Files.readAllBytes(file.toPath());
        List<byte[]> out = new ArrayList<>();
        ByteArrayOutputStream record = new ByteArrayOutputStream();
        for (int at = 0; at + HEADER <= data.length; ) {
            int size = data[at + 4] & 0xff | (data[at + 5] & 0xff) << 8, kind = data[at + 6];
            if (BLOCK - at % BLOCK < HEADER || kind == 0 && size == 0) { // the rest of the block holds none
                at += BLOCK - at % BLOCK;
                continue;
            }
            if (at + HEADER + size > data.length) break;
            long sum = new AgvnLevelBytes(data, at, 4).fixed(4);
            if (kind < 1 || kind > 4 || sum != AgvnLevelBytes.checksum(data, at + 6, size + 1)) break;
            if (kind == 1 || kind == 2) record.reset();
            record.write(data, at + HEADER, size);
            if (kind == 1 || kind == 4) out.add(record.toByteArray());
            at += HEADER + size;
        }
        return out;
    }

    /** Adds {@code changes}, a null value for a key to delete, in a log of their own. */
    void add(Map<String, byte[]> changes) throws IOException {
        if (changes.isEmpty()) return;
        ByteArrayOutputStream batch = new ByteArrayOutputStream();
        AgvnLevelBytes.fixed(batch, sequence + 1, 8);
        AgvnLevelBytes.fixed(batch, changes.size(), 4);
        for (Map.Entry<String, byte[]> e : changes.entrySet()) {
            batch.write(e.getValue() != null ? 1 : 0);
            AgvnLevelBytes.bytes(batch, e.getKey().getBytes(StandardCharsets.ISO_8859_1));
            if (e.getValue() != null) AgvnLevelBytes.bytes(batch, e.getValue());
        }
        byte[] data = batch.toByteArray();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int at = 0; at < data.length; ) {
            int size = Math.min(data.length - at, BLOCK - HEADER);
            byte[] part = new byte[size + 1];
            part[0] = (byte) (at == 0 ? size == data.length ? 1 : 2 : at + size == data.length ? 4 : 3);
            System.arraycopy(data, at, part, 1, size);
            AgvnLevelBytes.fixed(out, AgvnLevelBytes.checksum(part, 0, part.length), 4);
            AgvnLevelBytes.fixed(out, size, 2);
            out.write(part);
            at += size;
        }
        File to = file(highest + 1, "log"), part = new File(dir, to.getName() + AgvnSaveCopy.PART);
        try {
            try (FileOutputStream file = new FileOutputStream(part)) {
                out.writeTo(file);
                file.getFD().sync();
            }
            if (to.exists() || !part.renameTo(to)) throw new IOException("cannot write " + to);
        } finally {
            part.delete();
        }
        sequence += changes.size();
        highest++;
        for (Map.Entry<String, byte[]> e : changes.entrySet()) all.put(e.getKey(), new Value(sequence, e.getValue()));
    }
}
