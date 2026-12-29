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
import java.util.function.Consumer;
import java.util.zip.CRC32;

/**
 * An RPG Maker MV/MZ picture encrypted with another key than the game's own (data/System.json): a copy put together from
 * two releases, or a picture encrypted again by a translator's tool. The engine makes rubbish of it, on a PC too, and
 * stops at "Failed to load" though the file is there and whole (two games, 08/10 and 12/10/2026: 1192 of the 2676
 * pictures of one). The key hides only the first 16 bytes of the picture, the same in every PNG, so the page gets those
 * hidden with the game's key in their place; the file on the phone stays as it is. That there is a PNG inside is told by
 * the checksum over its size and colours, which come after those 16: any other file goes out as it is.
 */
final class AgvnHtmlWrongKey {
    /** What is read of a picture: RPG Maker's header, the 16 bytes the key hides, the rest of the PNG's first chunk. */
    private static final int START = 49;
    /** Pictures of one folder looked at, at most, for one that the game's key opens. */
    private static final int LOOKED_AT = 20;
    /** The last game folder asked about, and whether its key opens one of its pictures. */
    private static String opensRoot;
    private static boolean opens;

    private AgvnHtmlWrongKey() {}

    /**
     * {@code file} of game {@code root} for the page, from its first byte: as it is, or with the right 16 bytes when it is
     * a picture made with another key. The first such picture of a folder is told to {@code standIn} ("Gửi nhật ký").
     */
    static InputStream open(File root, String urlPath, File file, Consumer<String> standIn) throws IOException {
        FileInputStream in = new FileInputStream(file);
        byte[] key = AgvnHtmlStandIn.encryptedPicture(urlPath) ? AgvnHtmlStandIn.key(root) : null;
        if (key == null) return in;
        if (!wrong(start(in), key) || !opensAny(root, key)) {
            in.getChannel().position(0);
            return in;
        }
        Log.w("AGVN", "HTML game picture wrong key, served repaired: " + urlPath);
        String path = AgvnHtmlFiles.decode(urlPath);
        // its folder: the names of a thousand of them would leave the list no room for the pictures shown empty
        if (standIn != null) standIn.accept(path.substring(0, path.lastIndexOf('/')) + " (wrong key, repaired)");
        byte[] right = AgvnHtmlStandIn.encrypt(AgvnArt.PNG_HEAD, key);
        in.getChannel().position(right.length);
        PushbackInputStream repaired = new PushbackInputStream(in, right.length); // available(): all of it, for WebView
        repaired.unread(right);
        return repaired;
    }

    /** True when {@code start}, of an encrypted picture, is a PNG's that {@code key} does not open. */
    private static boolean wrong(byte[] start, byte[] key) {
        return Arrays.equals(Arrays.copyOf(start, 16), AgvnHtmlStandIn.HEADER) && !opened(start, key) && isPng(start, 16);
    }

    /** True when {@code key} makes the first bytes of a PNG, a WebP or a JPEG of {@code start}, an encrypted picture's. */
    private static boolean opened(byte[] start, byte[] key) {
        byte[] clear = Arrays.copyOfRange(start, 16, 32);
        for (int i = 0; i < clear.length; i++) clear[i] ^= key[i];
        String head = new String(clear, StandardCharsets.ISO_8859_1);
        return Arrays.equals(clear, AgvnArt.PNG_HEAD) || head.startsWith("RIFF") && head.startsWith("WEBP", 8)
                || head.startsWith("\u00ff\u00d8\u00ff");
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
     * True when {@code key} opens at least one picture of the game. Where it opens none, the real key may be in a plugin
     * (against those who take the pictures out): that game runs, and nothing is changed for it.
     */
    private static synchronized boolean opensAny(File root, byte[] key) {
        String at = root.getAbsolutePath();
        if (at.equals(opensRoot)) return opens;
        opensRoot = at;
        opens = false;
        File[] folders = new File(root, "img").listFiles(File::isDirectory);
        for (File folder : folders != null ? folders : new File[0]) {
            File[] found = folder.listFiles((dir, name) -> AgvnHtmlStandIn.encryptedPicture(name));
            for (int i = 0; found != null && i < Math.min(found.length, LOOKED_AT); i++) {
                try (InputStream in = new FileInputStream(found[i])) {
                    if (opened(start(in), key)) return opens = true;
                } catch (IOException e) { /* the next one */ }
            }
        }
        return false;
    }

    /** The first {@link #START} bytes of {@code in}; 0 for those a shorter file has not. */
    private static byte[] start(InputStream in) throws IOException {
        byte[] start = new byte[START];
        in.read(start);
        return start;
    }
}
