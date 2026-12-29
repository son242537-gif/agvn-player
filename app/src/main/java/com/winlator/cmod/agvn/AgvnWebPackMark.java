/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Which file the unpacked pages of a web game came from ({@link AgvnWebPack}), noted beside them: once a new version of
 * the game or a translation has put another in its place, "Chạy nhẹ" would go on with the old pages. Told by its size
 * and by its first and last bytes, where a ZIP has the check of each file; not by its time, which a move of the game to
 * the memory card does not keep. Pure Java (JVM-testable); reads up to 8 MB, never on the main thread.
 */
final class AgvnWebPackMark {
    /** What NW.js runs before an exe's own pack. */
    static final String NW = "package.nw";
    private static final String FILE = ".agvn-nguon";
    private static final int ENDS = 4 << 20;

    private AgvnWebPackMark() {}

    /** The pages in {@code gameDir} are what its files hold now. {@code exe}: the game's, or null. */
    static void note(File gameDir, File exe) {
        String name = exe != null ? gameDir.toPath().relativize(exe.toPath()).toString() : "";
        String text = name + "\n" + mark(packed(gameDir, exe));
        try (FileOutputStream out = new FileOutputStream(new File(AgvnWebPack.folder(gameDir), FILE))) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // the pages are good all the same: a new version is not told then
        }
    }

    /** The exe {@link #note} was told of, or null. */
    static File exe(File gameDir) {
        String[] noted = read(gameDir);
        return noted == null || noted[0].isEmpty() ? null : new File(gameDir, noted[0]);
    }

    /** The file that holds other pages than the unpacked ones; null when they are of now, or there are none. */
    static File changed(File gameDir) {
        String[] noted = read(gameDir);
        File packed = noted != null ? packed(gameDir, exe(gameDir)) : null;
        String mark = mark(packed);
        return mark == null || mark.equals(noted[1]) ? null : packed;
    }

    private static File packed(File gameDir, File exe) {
        File nw = new File(gameDir, NW);
        return nw.isFile() ? nw : exe;
    }

    private static String[] read(File gameDir) {
        File pages = AgvnWebPack.folder(gameDir), file = pages != null ? new File(pages, FILE) : null;
        String text = file != null && file.isFile() ? FileUtils.readString(file) : null;
        String[] noted = text != null ? text.split("\n") : new String[0];
        return noted.length == 2 ? noted : null;
    }

    private static String mark(File file) {
        if (file == null || !file.isFile()) return null;
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            long size = in.length();
            byte[] end = new byte[(int) Math.min(size, ENDS)];
            CRC32 crc = new CRC32();
            for (long at : new long[]{0, size - end.length}) {
                in.seek(at);
                in.readFully(end);
                crc.update(end);
            }
            return size + "-" + Long.toHexString(crc.getValue());
        } catch (IOException e) {
            return null;
        }
    }
}
