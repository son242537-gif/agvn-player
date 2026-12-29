/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Set;
import java.util.TreeSet;

/**
 * The language a Windows program is written in, as its own menus, dialogs, texts and version say: a game made in Japan
 * for Japanese Windows asks for the Japanese locale also when nothing else tells. Its icons and manifest are left out,
 * they are in the language of the tool that made them. Pure Java.
 */
final class AgvnExeLanguage {
    /** On a card added when the app read this: the language, for "Đặt lại" to give the game its locale again. */
    static final String EXTRA = "agvnExeLanguage";
    static final String JAPANESE = "ja", CHINESE = "zh", KOREAN = "ko";
    private static final int MENU = 4, DIALOG = 5, STRING = 6, VERSION = 16, MAX_ENTRIES = 512;

    private AgvnExeLanguage() {}

    /**
     * {@link #JAPANESE}, {@link #CHINESE} or {@link #KOREAN} when {@code exe} is in that language and no other but English,
     * which much is left in; the Chinese or Korean of a Japanese program in part translated. Empty for all else.
     */
    static String of(File exe) {
        Set<Integer> found = new TreeSet<>();
        try (RandomAccessFile f = new RandomAccessFile(exe, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            if (h == null || h.entries <= 2) return "";
            long root = AgvnPeFacts.offset(h.table, AgvnPeCheck.u32(h.opt, h.dirs + 16));
            if (root <= 0) return "";
            for (long[] type : entries(f, root, root))
                if (type[0] == MENU || type[0] == DIALOG || type[0] == STRING || type[0] == VERSION)
                    for (long[] one : entries(f, root, type[1]))
                        for (long[] language : entries(f, root, one[1])) found.add((int) language[0] & 0x3ff);
        } catch (IOException | RuntimeException e) {
            return "";
        }
        found.remove(0); // of no language
        found.remove(0x09); // English
        boolean japanese = found.remove(0x11);
        if (found.isEmpty()) return japanese ? JAPANESE : "";
        return found.size() > 1 ? "" : found.contains(0x04) ? CHINESE : found.contains(0x12) ? KOREAN : "";
    }

    /** The {number, place in the file} of each entry of the resource directory at {@code at}; none with a name. */
    private static java.util.List<long[]> entries(RandomAccessFile f, long root, long at) throws IOException {
        java.util.List<long[]> out = new java.util.ArrayList<>();
        byte[] head = AgvnPeCheck.read(f, at, 16);
        int count = head != null ? Math.min(MAX_ENTRIES, AgvnPeCheck.u16(head, 12) + AgvnPeCheck.u16(head, 14)) : 0;
        byte[] list = AgvnPeCheck.read(f, at + 16, count * 8);
        for (int i = 0; list != null && i < count; i++) // the highest bit: a name, and a directory
            out.add(new long[]{AgvnPeCheck.u32(list, i * 8), root + (AgvnPeCheck.u32(list, i * 8 + 4) & 0x7fffffff)});
        return out;
    }
}
