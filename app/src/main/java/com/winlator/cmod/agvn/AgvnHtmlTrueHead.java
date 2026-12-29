/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * The first 16 bytes of a picture or a sound whose own are hidden by a key nobody has ({@link AgvnHtmlWrongKey}), told
 * from the bytes after them. Only where those prove what the file is: a PNG by its first chunk's checksum, an Ogg sound by
 * its first page's, a WebP by its chunk's size and the mark inside it, a JPEG that begins with JFIF by the chain of its
 * parts. Any other file (an M4A, a JPEG of a camera) is not guessed at. Pure Java.
 */
final class AgvnHtmlTrueHead {
    /** How much of a file it is told from. */
    static final int LOOK = 4096;

    private AgvnHtmlTrueHead() {}

    /** Those of the file that starts at {@code at} of {@code b} and is {@code size} bytes long; null when it is not sure. */
    static byte[] of(byte[] b, int at, long size) {
        byte[] file = at < b.length ? Arrays.copyOfRange(b, at, (int) Math.min(b.length, at + size)) : new byte[0];
        if (AgvnHtmlWrongKey.isPng(file, 0)) return AgvnArt.PNG_HEAD.clone();
        byte[] head = webp(file, size);
        if (head == null) head = jpeg(file);
        return head != null ? head : ogg(file);
    }

    /** "RIFF", the size, "WEBP", the first chunk's name; after them that chunk's size and what it holds. */
    private static byte[] webp(byte[] b, long size) {
        if (b.length < 30 || size > Integer.MAX_VALUE) return null;
        ByteBuffer in = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        long chunk = in.getInt(16) & 0xffffffffL, end = 20 + chunk + (chunk & 1); // chunks are padded to an even size
        String name = chunk == 10 && end < size ? "VP8X" : end != size && end - 1 != size ? null
                : b[20] == 0x2f ? "VP8L" : (b[23] & 0xff) == 0x9d && b[24] == 1 && b[25] == 0x2a ? "VP8 " : null;
        if (name == null || name.equals("VP8X") && !alphaOrPicture(b)) return null;
        return ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).put(ascii("RIFF")).putInt((int) size - 8)
                .put(ascii("WEBP")).put(ascii(name)).array();
    }

    /** True when one of WebP's own chunks follows the "VP8X" one. */
    private static boolean alphaOrPicture(byte[] b) {
        String next = b.length < 34 ? "" : new String(b, 30, 4, StandardCharsets.ISO_8859_1);
        return next.equals("VP8 ") || next.equals("VP8L") || next.equals("ALPH") || next.equals("ANIM") || next.equals("ICCP");
    }

    /** A JFIF start, whose last hidden bytes are the first of two densities: the same as the other. */
    private static byte[] jpeg(byte[] b) {
        if (b.length < 24 || b[18] != 0 || b[19] != 0) return null;
        int parts = 0, at = 20;
        for (; at + 4 <= b.length; parts++) {
            int mark = b[at + 1] & 0xff;
            if ((b[at] & 0xff) != 0xff || mark < 0xc0 || mark == 0xff || mark >= 0xd0 && mark <= 0xd9) return null;
            if (mark == 0xda) break; // the picture itself
            at += 2 + ((b[at + 2] & 0xff) << 8 | b[at + 3] & 0xff);
        }
        if (parts < 2) return null;
        return new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, b[16], b[17]};
    }

    /** The first page's; the two hidden bytes of the stream's number are the second page's, which has the same one. */
    private static byte[] ogg(byte[] b) {
        int parts = b.length > 27 ? b[26] & 0xff : 0, length = 27 + parts;
        if (parts == 0 || b.length < length) return null;
        for (int i = 27; i < 27 + parts; i++) length += b[i] & 0xff;
        if (b.length < length + 18 || b[length] != 'O' || b[length + 1] != 'g' || b[length + 2] != 'g' || b[length + 3] != 'S') return null;
        byte[] page = Arrays.copyOf(b, length);
        Arrays.fill(page, 0, 14, (byte) 0);
        System.arraycopy(ascii("OggS\0\2"), 0, page, 0, 6);
        page[14] = b[length + 14];
        page[15] = b[length + 15];
        int told = ByteBuffer.wrap(page).order(ByteOrder.LITTLE_ENDIAN).getInt(22), crc = 0;
        Arrays.fill(page, 22, 26, (byte) 0);
        for (byte x : page) {
            crc ^= x << 24;
            for (int i = 0; i < 8; i++) crc = crc < 0 ? crc << 1 ^ 0x04c11db7 : crc << 1;
        }
        return crc == told ? Arrays.copyOf(page, 16) : null;
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }
}
