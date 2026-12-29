/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An empty picture in place of an RPG Maker MV/MZ encrypted one (.rpgmvp, .png_) that is missing or too short to be a
 * picture, as {@link AgvnHtmlFiles} does for a missing .png. The engine checks the 16-byte header and decrypts the next
 * 16 bytes before it draws: an empty file stopped Yarisutemesubuta with "RangeError: Invalid typed array length: 16"
 * at Decrypter.decryptArrayBuffer (OPPO CPH2127, 10/10/2026), and a missing one stops the game at "Failed to load".
 * The empty picture is encrypted with the game's own key (data/System.json), so the engine takes it as one of its own.
 */
final class AgvnHtmlStandIn {
    /** What every encrypted picture starts with ("RPGMV", version 0.3.1); MV and MZ check it byte by byte. */
    static final byte[] HEADER = {0x52, 0x50, 0x47, 0x4D, 0x56, 0, 0, 0, 0, 0x03, 0x01, 0, 0, 0, 0, 0};
    /** The header and the 16 bytes the key hides: a shorter file cannot be a picture. */
    static final int SHORTEST = 32;
    /** Encrypted extensions and the plain ones they stand for: MV's own, then MZ's (the plain one and "_"). */
    private static final String[][] PLAIN = {{".rpgmvp", ".png"}, {".rpgmvo", ".ogg"}, {".rpgmvm", ".m4a"},
            {".png_", ".png"}, {".ogg_", ".ogg"}, {".m4a_", ".m4a"}};
    /** On a request that a plugin of the game makes itself for a picture, not the engine (html-pictures.js). */
    static final String TRIED = "X-Agvn-Tried";
    private static final Pattern KEY = Pattern.compile("\"encryptionKey\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    /** The last game folder asked about and its key (a missing picture is asked for again and again). */
    private static String keyRoot;
    private static byte[] keyBytes;

    private AgvnHtmlStandIn() {}

    /** True for the URL path of an encrypted picture (MV: .rpgmvp, MZ: .png_). */
    static boolean encryptedPicture(String urlPath) {
        String lower = urlPath == null ? "" : urlPath.toLowerCase(Locale.ROOT);
        return lower.endsWith(".rpgmvp") || lower.endsWith(".png_");
    }

    /** True for the URL path of an encrypted sound (MV: .rpgmvo, .rpgmvm; MZ: .ogg_, .m4a_). */
    static boolean encryptedSound(String urlPath) {
        String lower = urlPath == null ? "" : urlPath.toLowerCase(Locale.ROOT);
        return lower.endsWith(".rpgmvo") || lower.endsWith(".rpgmvm") || lower.endsWith(".ogg_") || lower.endsWith(".m4a_");
    }

    /**
     * True when encrypted sound {@code urlPath} has a {@code file} shorter than {@link #SHORTEST}: the engine decrypts the
     * 16 bytes after the header and stopped the game with "Invalid typed array length: 16" (RPG Maker MV, 0.1.82,
     * 07/11/2026). It is served as missing instead, which html-compat.js skips as a missing sound.
     */
    static boolean shortSound(String urlPath, File file) {
        return file != null && file.length() < SHORTEST && encryptedSound(urlPath);
    }

    /**
     * The bytes to serve for encrypted picture {@code urlPath} whose file is {@code file} (null: missing): {@code png}
     * encrypted with the game's key when the file is missing or shorter than {@link #SHORTEST}; null to serve the file
     * as it is (a whole file, another kind of file, or a game without a key).
     */
    static byte[] bytesFor(File root, String urlPath, File file, byte[] png) {
        if (!encryptedPicture(urlPath) || file != null && file.length() >= SHORTEST) return null;
        byte[] key = key(root);
        return key != null ? encrypt(png, key) : null;
    }

    /**
     * The game's plain file for encrypted {@code urlPath} whose own file {@code file} is missing or shorter than
     * {@link #SHORTEST}, encrypted with the game's key as the engine reads it; null without such a file or a key. A
     * game may leave a file plain while it encrypts the others: Cultivator's img/system/Window.png (MV leaves
     * Window.png plain), asked for as Window.rpgmvp, was shown empty, and MV takes its text colours from that
     * picture, so every text was black on black (22/10/2026).
     */
    static byte[] plainFor(File root, String urlPath, File file) {
        if (urlPath == null || file != null && file.length() >= SHORTEST) return null;
        String lower = urlPath.toLowerCase(Locale.ROOT);
        for (String[] pair : PLAIN) {
            if (!lower.endsWith(pair[0])) continue;
            String name = urlPath.substring(0, urlPath.length() - pair[0].length()) + pair[1];
            File plain = AgvnHtmlFiles.fileFor(root, name);
            byte[] key = plain != null && plain.length() > 0 ? key(root) : null;
            try {
                return key != null ? encrypt(Files.readAllBytes(plain.toPath()), key) : null;
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * The plain bytes of the game's encrypted file for plain {@code urlPath} that the game does not have: X.png asked
     * for where only X.rpgmvp (MZ: X.png_) is; null without such a file or a key. A plugin that loads a picture as its
     * own file runs, before System.json is read, asks for the plain name; on a PC the load fails and MV asks again,
     * by then for the encrypted one. Here it got an empty picture with 200, never asked again, and the player was told
     * the game lacks img/system/IconSet.png (RPG Maker MV 1.6.1, POCO, 05/12/2026). Sounds the same way.
     */
    static byte[] decryptedFor(File root, String urlPath) {
        if (urlPath == null) return null;
        String lower = urlPath.toLowerCase(Locale.ROOT);
        for (String[] pair : PLAIN) {
            if (!lower.endsWith(pair[1])) continue;
            File packed = AgvnHtmlFiles.fileFor(root, urlPath.substring(0, urlPath.length() - pair[1].length()) + pair[0]);
            byte[] key = packed != null && packed.length() >= SHORTEST ? key(root) : null;
            if (key == null) continue;
            try {
                byte[] all = Files.readAllBytes(packed.toPath());
                return decrypt(all, key);
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * Why {@code urlPath} was not served as a picture, for "Gửi nhật ký": "short: 0 bytes" for a {@code file} too short,
     * else where the search under {@code root} stopped, upper/lower case ignored: "not-found in img/system", or
     * "no-access to img/system" when that folder cannot be listed (no storage permission). A tester's ButtonSet was
     * shown empty while the phone had it whole, and "missing" could not tell why (19/10/2026).
     */
    static String why(File root, String urlPath, File file) {
        if (file != null) return "short: " + file.length() + " bytes";
        File dir = root;
        String at = "";
        for (String part : AgvnHtmlFiles.decode(urlPath == null ? "" : urlPath).split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) return "not-found (outside the game folder)";
            String where = at.isEmpty() ? "the game folder" : at;
            if (!dir.isDirectory()) return "not-found (" + where + " is a file)";
            File[] children = dir.listFiles();
            if (children == null) return "no-access to " + where;
            File next = null;
            for (File c : children) if (c.getName().equalsIgnoreCase(part) && (next == null || c.getName().equals(part))) next = c;
            if (next == null) return "not-found in " + where;
            dir = next;
            at = at.isEmpty() ? next.getName() : at + "/" + next.getName();
        }
        return "not-found (a folder)";
    }

    /** True for a request whose {@code headers} say that a plugin may only be trying the picture's name ({@link #TRIED}). */
    static boolean tried(Map<String, String> headers) {
        if (headers != null) for (String name : headers.keySet()) if (TRIED.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** True for a told item ({@link #why}) of a system picture: windows, buttons, icons; one missing breaks the screens. */
    static boolean systemPicture(String item) {
        return item != null && item.toLowerCase(Locale.ROOT).startsWith("/img/system/");
    }

    /** The game's key: data/System.json's "encryptionKey" (32 hex digits) as 16 bytes, or null without one. */
    static synchronized byte[] key(File root) {
        String at = root.getAbsolutePath();
        if (at.equals(keyRoot)) return keyBytes;
        File system = AgvnHtmlFiles.resolve(root, "/data/System.json");
        String json = system != null ? FileUtils.readString(system) : null;
        keyRoot = at;
        keyBytes = json != null ? keyIn(json) : null;
        return keyBytes;
    }

    /** The key that {@code json}, a System.json, names; null for none. */
    static byte[] keyIn(String json) {
        Matcher m = KEY.matcher(json);
        return m.find() ? hex(m.group(1)) : null;
    }

    /** {@code urlPath} with the other ending of its pairs ({@link #PLAIN}): of an encrypted name (0) or of a plain one (1). */
    static java.util.List<String> swapped(String urlPath, int from) {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (String[] pair : PLAIN) if (urlPath.toLowerCase(Locale.ROOT).endsWith(pair[from]))
            names.add(urlPath.substring(0, urlPath.length() - pair[from].length()) + pair[1 - from]);
        return names;
    }

    /** {@code png} as RPG Maker MV/MZ stores it: the header, then the picture, its first 16 bytes XOR-ed by the key. */
    static byte[] encrypt(byte[] png, byte[] key) {
        byte[] out = new byte[HEADER.length + png.length];
        System.arraycopy(HEADER, 0, out, 0, HEADER.length);
        System.arraycopy(png, 0, out, HEADER.length, png.length);
        for (int i = 0; i < key.length && i < png.length; i++) out[HEADER.length + i] ^= key[i];
        return out;
    }

    /** The plain bytes of encrypted {@code file}, also when it was made with another key ({@link AgvnHtmlTrueHead}). */
    static byte[] decrypt(byte[] file, byte[] key) {
        byte[] out = java.util.Arrays.copyOfRange(file, HEADER.length, file.length);
        for (int i = 0; i < key.length && i < out.length; i++) out[i] ^= key[i];
        byte[] head = AgvnHtmlWrongKey.known(out) ? null : AgvnHtmlTrueHead.of(out, 0, out.length);
        if (head != null) System.arraycopy(head, 0, out, 0, head.length);
        return out;
    }

    private static byte[] hex(String digits) {
        byte[] out = new byte[digits.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(digits.substring(2 * i, 2 * i + 2), 16);
        return out;
    }
}
