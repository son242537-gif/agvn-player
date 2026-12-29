/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The name and version a Windows file carries inside it: an installer's cabinet stores mfc100.dll as
 * "F_CENTRAL_mfc100_x86" or as a row of digits, but its export table still says "mfc100.dll". Pure Java.
 */
final class AgvnPeName {
    private static final int DLL = 0x2000, MAX_RESOURCES = 8 << 20;

    private AgvnPeName() {}

    /** The name of {@code file} in its export table, lower case; "" when it is no whole DLL for {@code machine}. */
    static String dll(File file, int machine) {
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            if (h == null || h.machine != machine || (h.flags & DLL) == 0 || h.entries < 1) return "";
            for (int i = 0; i + 40 <= h.table.length; i += 40) // cut short: a cabinet with a damaged end
                if (u32(h.table, i + 16) + u32(h.table, i + 20) > f.length()) return "";
            byte[] exports = read(f, AgvnPeFacts.offset(h.table, u32(h.opt, h.dirs)), 16);
            byte[] name = exports == null ? null : read(f, AgvnPeFacts.offset(h.table, u32(exports, 12)), 64);
            if (name == null) return "";
            int len = 0;
            while (len < name.length && name[len] > 0x20 && name[len] < 0x7f) len++;
            return new String(name, 0, len, StandardCharsets.US_ASCII).toLowerCase(Locale.ROOT);
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    /** True for a Windows program: a PE file that is no DLL. */
    static boolean program(File file) {
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            return h != null && (h.flags & DLL) == 0;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** The version of {@code file}, 16 bits for each of its four numbers; 0 when it has none. */
    static long version(File file) {
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            if (h == null || h.entries < 3) return 0;
            byte[] b = read(f, AgvnPeFacts.offset(h.table, u32(h.opt, h.dirs + 16)),
                    (int) Math.min(MAX_RESOURCES, u32(h.opt, h.dirs + 20)));
            for (int i = 0; b != null && i + 16 <= b.length; i += 4) // VS_FIXEDFILEINFO begins with 0xFEEF04BD
                if (b[i] == (byte) 0xbd && u32(b, i) == 0xfeef04bdL) return u32(b, i + 8) << 32 | u32(b, i + 12);
            return 0;
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** The first number of {@link #version}: 10 for "10.0.40219.1". */
    static int major(File file) {
        return (int) (version(file) >>> 48);
    }

    /** {@code length} bytes at {@code at}, fewer at the file's end; null when there are none. */
    private static byte[] read(RandomAccessFile f, long at, int length) throws IOException {
        if (at < 0 || at >= f.length()) return null;
        byte[] b = new byte[(int) Math.min(length, f.length() - at)];
        f.seek(at);
        f.readFully(b);
        return b;
    }

    private static long u32(byte[] b, int at) {
        return (b[at] & 0xffL) | (b[at + 1] & 0xffL) << 8 | (b[at + 2] & 0xffL) << 16 | (b[at + 3] & 0xffL) << 24;
    }
}
