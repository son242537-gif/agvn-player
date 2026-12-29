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

    /** All of {@code pages} is there, and is what {@code gameDir}'s package.nw, or else its {@code exe}, holds now. */
    static void note(File pages, File gameDir, File exe) {
        File nw = new File(gameDir, NW), packed = nw.isFile() ? nw : exe;
        String text = gameDir.toPath().relativize(packed.toPath()) + "\n" + mark(packed);
        try (FileOutputStream out = new FileOutputStream(new File(pages, FILE))) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // the pages are good all the same: a new version is not told then
        }
    }

    /** True when {@link #note} was the last thing done to {@code pages}: none of them is missing. */
    static boolean on(File pages) {
        return new File(pages, FILE).isFile();
    }

    static void remove(File pages) {
        new File(pages, FILE).delete();
    }

    /** Tells the pages {@code gameDir} has now from other ones; "" when nothing is known of them. */
    static String of(File gameDir) {
        String[] noted = read(gameDir);
        return noted != null ? noted[1] : "";
    }

    /**
     * The file that may hold other pages than the unpacked ones; null when they are of now, or there are none. The one they came
     * from, once it was replaced, else package.nw or the game's {@code exe} of now (or null): a new version may have another name.
     */
    static File changed(File gameDir, File exe) {
        if (AgvnWebPack.folder(gameDir) == null) return null;
        File from = from(gameDir), nw = new File(gameDir, NW);
        if (other(from, gameDir)) return from;
        File now = nw.isFile() ? nw : exe;
        return other(now, gameDir) ? now : null;
    }

    private static boolean other(File packed, File gameDir) {
        String mark = mark(packed);
        return mark != null && !mark.equals(of(gameDir));
    }

    /** True when {@code file} surely had pages: with none in it now, something is wrong with it. An exe may be one that never had. */
    static boolean had(File gameDir, File file) {
        return file.equals(from(gameDir)) || file.getName().equals(NW);
    }

    /** The file the pages came from, or null. */
    private static File from(File gameDir) {
        String[] noted = read(gameDir);
        return noted != null ? new File(gameDir, noted[0]) : null;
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
