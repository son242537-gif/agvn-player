/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.CRC32;

/**
 * An RPG Maker MV/MZ picture or sound encrypted with another key than the game's own (data/System.json): a copy put
 * together from two releases, or a file encrypted again by a translator's tool. The engine makes rubbish of it, on a PC
 * too, and stops at "Failed to load" though the file is there and whole (two games, 08/10 and 12/10/2026: 1192 of the 2676
 * pictures of one), or plays nothing. The key hides only the first 16 bytes, so the page gets those hidden with the game's
 * key in their place; the file on the phone stays as it is. What they were is told by the rest of the file
 * ({@link AgvnHtmlTrueHead}); a file it is not sure of goes out as it is.
 */
final class AgvnHtmlWrongKey {
    /** RPG Maker's header, before the 16 bytes the key hides. */
    private static final int HEADER = 16;
    /** Files of one folder looked at, at most, for one that the game's key opens. */
    private static final int LOOKED_AT = 20;
    /** Whether a game's key opens one of its pictures ("/…/www/img"), or of its sounds ("/…/www/audio"). */
    private static final Map<String, Boolean> OPENS = new HashMap<>();

    /** The game's files: of a folder, or packed ({@link AgvnHtmlAsar}). */
    interface Files {
        /** The names in folder {@code dir} ("img/system"), or null when there is none. */
        List<String> names(String dir);

        InputStream open(String path) throws IOException;
    }

    private AgvnHtmlWrongKey() {}

    /**
     * {@code file} of game {@code root} for the page, from its first byte: as it is, or with the right 16 bytes when it was
     * made with another key. The first such file of a folder is told to {@code standIn} ("Gửi nhật ký").
     */
    static InputStream open(File root, String urlPath, File file, Consumer<String> standIn) throws IOException {
        InputStream in = new FileInputStream(file);
        byte[] key = AgvnHtmlStandIn.encryptedPicture(urlPath) || AgvnHtmlStandIn.encryptedSound(urlPath)
                ? AgvnHtmlStandIn.key(root) : null;
        return key == null ? in : open(in, file.length(), key, urlPath, root.getAbsolutePath(), new Files() {
            @Override
            public List<String> names(String dir) {
                String[] names = new File(root, dir).list();
                return names != null ? Arrays.asList(names) : null;
            }

            @Override
            public InputStream open(String path) throws IOException {
                return new FileInputStream(new File(root, path));
            }
        }, standIn);
    }

    /** As above for an encrypted file {@code in}, {@code length} bytes long, of the {@code game} with {@code files}. */
    static InputStream open(InputStream in, long length, byte[] key, String urlPath, String game, Files files,
                            Consumer<String> standIn) throws IOException {
        byte[] start = start(in);
        byte[] head = start.length < AgvnHtmlStandIn.SHORTEST || !Arrays.equals(Arrays.copyOf(start, HEADER), AgvnHtmlStandIn.HEADER)
                || opened(start, key) ? null : AgvnHtmlTrueHead.of(start, HEADER, length - HEADER);
        if (head != null && opensAny(game, files, key, AgvnHtmlStandIn.encryptedSound(urlPath) ? "audio" : "img")) {
            Log.w("AGVN", "HTML game file wrong key, served repaired: " + urlPath);
            String path = AgvnHtmlFiles.decode(urlPath);
            // its folder: the names of a thousand of them would leave the list no room for the pictures shown empty
            if (standIn != null) standIn.accept(path.substring(0, path.lastIndexOf('/')) + " (wrong key, repaired)");
            System.arraycopy(AgvnHtmlStandIn.encrypt(head, key), HEADER, start, HEADER, head.length);
        }
        PushbackInputStream whole = new PushbackInputStream(in, Math.max(1, start.length)); // available(): all of it, for WebView
        whole.unread(start);
        return whole;
    }

    /** True when {@code key} makes the first bytes of a picture or a sound of {@code start}, an encrypted file's. */
    private static boolean opened(byte[] start, byte[] key) {
        byte[] clear = Arrays.copyOfRange(start, HEADER, 2 * HEADER);
        for (int i = 0; i < clear.length; i++) clear[i] ^= key[i];
        return known(clear);
    }

    /** True for the first 16 bytes of a PNG, a WebP, a JPEG, or of an Ogg or M4A sound. */
    static boolean known(byte[] clear) {
        String head = new String(clear, StandardCharsets.ISO_8859_1);
        return Arrays.equals(Arrays.copyOf(clear, HEADER), AgvnArt.PNG_HEAD) || head.startsWith("RIFF") && head.startsWith("WEBP", 8)
                || head.startsWith("\u00ff\u00d8\u00ff") || head.startsWith("OggS") || head.startsWith("ftyp", 4);
    }

    /** True when a PNG starts at {@code at} of {@code b}, whatever its first 16 bytes: its first chunk's checksum fits. */
    static boolean isPng(byte[] b, int at) {
        if (b.length < at + 33) return false;
        CRC32 crc = new CRC32();
        crc.update(AgvnArt.PNG_HEAD, 12, 4); // the chunk's name, the last of the 16
        crc.update(b, at + 16, 13);
        return (int) crc.getValue() == ByteBuffer.wrap(b).getInt(at + 29);
    }

    /**
     * True when {@code key} opens at least one of the game's pictures ({@code kind} "img") or sounds ("audio"). Where it
     * opens none, the real key may be in a plugin (against those who take the pictures out): that game runs, and nothing is
     * changed for it.
     */
    private static boolean opensAny(String game, Files files, byte[] key, String kind) {
        synchronized (OPENS) {
            return OPENS.computeIfAbsent(game + "/" + kind, k -> looked(files, key, kind));
        }
    }

    private static boolean looked(Files files, byte[] key, String kind) {
        List<String> folders = files.names(kind);
        for (String folder : folders != null ? folders : Collections.<String>emptyList()) {
            List<String> names = files.names(kind + "/" + folder);
            int left = LOOKED_AT;
            for (String name : names != null ? names : Collections.<String>emptyList()) {
                if (!(AgvnHtmlStandIn.encryptedPicture(name) || AgvnHtmlStandIn.encryptedSound(name))) continue;
                if (left-- == 0) break;
                try (InputStream in = files.open(kind + "/" + folder + "/" + name)) {
                    byte[] start = start(in);
                    if (start.length >= AgvnHtmlStandIn.SHORTEST && opened(start, key)) return true;
                } catch (IOException e) { /* the next one */ }
            }
        }
        return false;
    }

    /** The first bytes of {@code in}, as many as {@link AgvnHtmlTrueHead} looks at; fewer of a shorter file. */
    private static byte[] start(InputStream in) throws IOException {
        byte[] start = new byte[HEADER + AgvnHtmlTrueHead.LOOK];
        int n = 0;
        for (int r; n < start.length && (r = in.read(start, n, start.length - n)) > 0; ) n += r;
        return Arrays.copyOf(start, n);
    }
}
