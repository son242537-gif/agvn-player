/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/**
 * localStorage of a game's page in a Chromium profile ("Local Storage/leveldb"), where NW.js and Electron keep it on
 * Windows. An entry is "_&lt;origin&gt;", a 0, and the key; keys and values start with a byte: 1 for one byte a
 * character, 0 for two (components/services/storage/dom_storage in Chromium).
 */
final class AgvnChromeStore {
    private final AgvnLevelDb db;
    /** The game's origin, as its entries begin. */
    private final String start;

    private AgvnChromeStore(AgvnLevelDb db, String start) {
        this.db = db;
        this.start = start;
    }

    /**
     * The game's part of {@code dir}: of the origin with the most in it, not a web site's (an advertisement, the news).
     * Null when no page of the game has kept anything yet.
     */
    static AgvnChromeStore open(File dir) throws IOException {
        if (!AgvnLevelDb.is(dir)) return null;
        AgvnLevelDb db = AgvnLevelDb.open(dir);
        Map<String, Long> sizes = new TreeMap<>();
        for (Map.Entry<String, byte[]> e : db.values().entrySet()) {
            int end = e.getKey().indexOf('\0');
            if (end < 0 || e.getKey().charAt(0) != '_') continue;
            String origin = e.getKey().substring(1, end);
            if (origin.matches("https?://.*") && !origin.matches("https?://(localhost|127\\.0\\.0\\.1)(:\\d+)?") || origin.contains("^")) continue;
            sizes.merge(origin, (long) e.getValue().length, Long::sum);
        }
        String best = null;
        for (Map.Entry<String, Long> e : sizes.entrySet()) if (best == null || e.getValue() > sizes.get(best)) best = e.getKey();
        return best != null ? new AgvnChromeStore(db, "_" + best + "\0") : null;
    }

    Map<String, String> values() {
        Map<String, String> out = new TreeMap<>();
        for (Map.Entry<String, byte[]> e : db.values().entrySet()) if (e.getKey().startsWith(start))
            out.put(text(e.getKey().substring(start.length()).getBytes(StandardCharsets.ISO_8859_1)), text(e.getValue()));
        return out;
    }

    /**
     * The page has {@code values} too, from the game's next start on Windows. What else is there stays: games made with one
     * tool can share this storage, and it may be another one's saves ({@link AgvnPageNames}).
     */
    void put(Map<String, String> values) throws IOException {
        Map<String, byte[]> changes = new TreeMap<>();
        Map<String, String> had = values();
        for (Map.Entry<String, String> e : values.entrySet())
            if (!e.getValue().equals(had.get(e.getKey()))) changes.put(start + AgvnLevelBytes.text(bytes(e.getKey())), bytes(e.getValue()));
        db.add(changes);
    }

    static String text(byte[] bytes) {
        if (bytes.length == 0) return "";
        if (bytes[0] == 1) return new String(bytes, 1, bytes.length - 1, StandardCharsets.ISO_8859_1);
        StringBuilder out = new StringBuilder(bytes.length / 2); // not UTF_16LE: a packed save has halves of letters
        for (int i = 1; i + 1 < bytes.length; i += 2) out.append((char) (bytes[i] & 0xff | (bytes[i + 1] & 0xff) << 8));
        return out.toString();
    }

    static byte[] bytes(String text) {
        boolean wide = text.chars().anyMatch(c -> c > 0xff);
        byte[] out = new byte[1 + text.length() * (wide ? 2 : 1)];
        out[0] = (byte) (wide ? 0 : 1);
        for (int i = 0, at = 1; i < text.length(); i++) {
            out[at++] = (byte) text.charAt(i);
            if (wide) out[at++] = (byte) (text.charAt(i) >> 8);
        }
        return out;
    }
}
