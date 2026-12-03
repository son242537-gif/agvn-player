/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Where the files of an official RPG Maker run-time package (RTP) lie in the installer its maker publishes
 * (assets/agvn/rtp/&lt;id&gt;.txt, made and checked by scripts/agvn/rtp/make-recipe.py). The installers of XP, VX and
 * VX Ace are Inno Setup programs that keep all their files in one LZMA stream; a recipe names the installer (its size
 * and SHA-256, so the app only ever unpacks that very file), where the stream starts, and each file's place in it
 * with its CRC-32. Those of 2000 and 2003 are NSIS programs ({@link #blocks}, make-nsis-recipe.py): every file is a
 * block of its own in the installer, and the recipe names where each block starts.
 * {@link AgvnRtpUnpack} unpacks by it without running the installer. Pure Java.
 */
final class AgvnRtpRecipe {
    /** The maker's download host; the app downloads an RTP from nowhere else (CLAUDE.md, rule 3). */
    static final String HOST = "https://assets.rpgmakerweb.com/";

    static final class Item {
        final long offset, size, crc;
        final String path;

        Item(long offset, long size, long crc, String path) {
            this.offset = offset;
            this.size = size;
            this.crc = crc;
            this.path = path;
        }
    }

    /** "xp", "vx", "ace"; the RTP's folder name ("Standard", "RPGVX", "RPGVXAce"); the download's file name. */
    String id = "", name = "", file = "", sha256 = "";
    /** "": one LZMA stream (Inno Setup); "nsis": a block for each file, an item's offset being its block's. */
    String kind = "";
    /** In a .zip download, the entry that holds the stream; empty when the download itself does. */
    String entry = "";
    /** The download's size; where the stream's "zlb" mark is; the stream's length; the bytes of all files. */
    long size, chunk, stream, bytes;
    int props, dict;
    final List<Item> items = new ArrayList<>();

    String url() {
        return HOST + file;
    }

    boolean blocks() {
        return "nsis".equals(kind);
    }

    /** Reads a recipe; throws when a line is not one, or a file's path would leave the RTP's folder. */
    static AgvnRtpRecipe parse(String text) throws IOException {
        AgvnRtpRecipe r = new AgvnRtpRecipe();
        long end = 0;
        for (String line : (text == null ? "" : text).split("\r?\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] cells = line.split("\t");
            int eq = line.indexOf('=');
            try {
                if (cells.length == 4) {
                    Item item = new Item(Long.parseLong(cells[0]), Long.parseLong(cells[1]),
                            Long.parseLong(cells[2], 16), cells[3]);
                    boolean fits = item.offset >= end && item.size >= 0 && safe(item.path);
                    if (!fits) throw new IOException("bad file: " + line);
                    end = r.blocks() ? item.offset + 4 : item.offset + item.size;
                    r.items.add(item);
                } else if (eq > 0) {
                    r.set(line.substring(0, eq), line.substring(eq + 1));
                } else {
                    throw new IOException("bad line: " + line);
                }
            } catch (NumberFormatException e) {
                throw new IOException("bad number: " + line);
            }
        }
        boolean whole = !r.id.isEmpty() && !r.name.isEmpty() && safe(r.name) && !r.name.contains("/")
                && r.file.matches("[A-Za-z0-9_.-]+") && r.sha256.matches("[0-9a-f]{64}") && r.size > 0
                && r.stream >= end && !r.items.isEmpty();
        if (!whole) throw new IOException("not an RTP recipe");
        return r;
    }

    private void set(String key, String value) {
        switch (key) {
            case "id": id = value; break;
            case "name": name = value; break;
            case "file": file = value; break;
            case "sha256": sha256 = value.toLowerCase(Locale.ROOT); break;
            case "entry": entry = value; break;
            case "kind": kind = value; break;
            case "size": size = Long.parseLong(value); break;
            case "chunk": chunk = Long.parseLong(value); break;
            case "stream": stream = Long.parseLong(value); break;
            case "bytes": bytes = Long.parseLong(value); break;
            case "props": props = Integer.parseInt(value); break;
            case "dict": dict = Integer.parseInt(value); break;
            default: break; // a count for the reader, or a key of a later version
        }
    }

    /** A relative path that stays in its folder: no "..", no drive, no backslash, nothing empty. */
    static boolean safe(String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains("\\") || path.contains(":")) {
            return false;
        }
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return true;
    }
}
