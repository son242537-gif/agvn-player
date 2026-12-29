/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;

/**
 * A WOLF RPG game's own size, from its Data/BasicData/Game.dat, for the screen it gets ({@link AgvnGameFrame}). The
 * file, little-endian, as seven of WOLF RPG 3 games show: a mark of ten bytes, the settings (their count, then a byte
 * each), the texts (their count, then each one's length and bytes), the file's length less one, a number not needed
 * here, and 16-bit numbers (their count first), of which the 17th and 18th are the picture's width and height. WOLF RPG
 * 2 writes the same file, by two open readers of it (WolfTL, wolf-web); an older editor's has fewer numbers: that
 * picture is 20 x 15 tiles, and the first setting is a tile's side. A protected file (its first byte is not 0) and one
 * packed into a .wolf archive cannot be read.
 */
final class AgvnWolfSize {
    private static final String TAG = "AGVN";
    private static final byte[] MARK = {0, 'W', 0, 0, 'O', 'L', 0, 'F', 'M'};
    /** The mark's tenth byte when the texts are UTF-8, as WOLF RPG 3 writes them; 0 for Shift-JIS, as before it. */
    private static final byte UTF8 = 'U';
    private static final int MAX_FILE = 1 << 20, WIDTH = 16, HEIGHT = 17;

    private AgvnWolfSize() {}

    /** "1280x960" from the game folder's Game.dat, or null. Never throws. */
    static String read(File gameDir) {
        return read(gameDir, false);
    }

    /** {@link #read}, but null for a game that makes its picture smaller to fit a smaller screen: WOLF RPG 3's. */
    static String readFixed(File gameDir) {
        return read(gameDir, true);
    }

    private static String read(File gameDir, boolean fixed) {
        File f = AgvnRgssGame.child(AgvnRgssGame.child(AgvnRgssGame.child(gameDir, "Data"), "BasicData"), "Game.dat");
        if (f == null || !f.isFile() || f.length() > MAX_FILE) return null;
        try {
            byte[] data = Files.readAllBytes(f.toPath());
            String size = parse(data);
            if (fixed && size != null && data[MARK.length] == UTF8) return null;
            Log.i(TAG, "WOLF RPG game size " + size + " (" + f + ")");
            return size;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Game.dat not read: " + f + ": " + e);
            return null;
        }
    }

    /** "1280x960" from the bytes of a Game.dat, or null for one that is protected, cut short or another file. */
    static String parse(byte[] data) {
        for (int i = 0; i < MARK.length; i++) if (data.length <= i || data[i] != MARK[i]) return null;
        ByteBuffer in = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        try {
            int settings = MARK.length + 1, at = after(in, settings);
            int texts = in.getInt(at);
            at += 4;
            for (int i = 0; i < texts; i++) at = after(in, at);
            if (in.getInt(at) != data.length - 1) return null;
            int numbers = in.getInt(at + 8), first = at + 12;
            String size = numbers <= HEIGHT ? null
                    : AgvnScreenSize.normalize(number(in, first, WIDTH) + "x" + number(in, first, HEIGHT));
            int tile = in.getInt(settings) > 0 ? in.get(settings + 4) & 0xff : 0;
            return size != null ? size : AgvnScreenSize.normalize(tile * 20 + "x" + tile * 15);
        } catch (IndexOutOfBoundsException e) {
            return null;
        }
    }

    /** Where what follows the counted bytes at {@code at} begins. */
    private static int after(ByteBuffer in, int at) {
        int count = in.getInt(at);
        if (count < 0) throw new IndexOutOfBoundsException("count " + count);
        return at + 4 + count;
    }

    private static int number(ByteBuffer in, int first, int index) {
        return in.getShort(first + index * 2) & 0xffff;
    }
}
