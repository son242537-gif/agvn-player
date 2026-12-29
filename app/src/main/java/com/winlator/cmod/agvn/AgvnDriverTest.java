/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;

/**
 * "Thử driver bằng ảnh mẫu": what {@link AgvnDriverTestService} wrote about a graphics driver's test pictures
 * (cpp/agvn/drivertest/draw-test.h), as "key=value" lines in files/{@value #FILE}. The last one is kept for the log.
 */
final class AgvnDriverTest {
    static final String FILE = "agvn-driver-test.txt";

    /**
     * RIGHT: every picture as it must be. ENDED: the driver took the test's process down, or never finished a picture.
     * UNKNOWN: it could not begin, or no picture was interrupted, so the fault it looks for had no chance to show.
     */
    enum Answer { RIGHT, WRONG, ENDED, UNKNOWN }

    private AgvnDriverTest() {}

    static File file(Context ctx) {
        return new File(ctx.getFilesDir(), FILE);
    }

    /** The last test's lines, "" without one. */
    static String read(File file) {
        try {
            return file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
        } catch (IOException e) {
            return "";
        }
    }

    static Answer answer(String report) {
        Properties p = parse(report);
        if (report.isEmpty() || p.containsKey("error")) return Answer.UNKNOWN;
        if (p.containsKey("hung") || !p.containsKey("wrong-interrupted")) return Answer.ENDED; // it wrote its last line last
        if (number(p, "wrong-plain") + number(p, "wrong-cut") + number(p, "wrong-interrupted") > 0) return Answer.WRONG;
        return number(p, "interrupted") > 0 ? Answer.RIGHT : Answer.UNKNOWN;
    }

    /** Pictures compared: one plain, one in two passes, and those drawn while the GPU was taken away. */
    static int pictures(String report) {
        return 2 + number(parse(report), "rounds");
    }

    /** One line for thiet-bi.txt, null without a test. */
    static String line(String report) {
        if (report.isEmpty()) return null;
        Properties p = parse(report);
        String head = p.getProperty("driver", "?") + (p.containsKey("gpu") ? " · " + p.getProperty("gpu") : "") + " · ";
        if (p.containsKey("error")) return head + "không thử được (" + p.getProperty("error") + ")";
        switch (answer(report)) {
            case ENDED:
                return head + (p.containsKey("hung") ? "treo (" + p.getProperty("hung") + ")" : "tắt luôn app thử");
            default:
                return head + "sai " + number(p, "wrong-plain") + " / " + number(p, "wrong-cut") + " / "
                        + number(p, "wrong-interrupted") + " điểm (vẽ liền / vẽ hai lượt / bị ngắt) · "
                        + number(p, "interrupted") + " trên " + number(p, "rounds") + " ảnh bị ngắt thật · "
                        + number(p, "ms") + " ms một ảnh";
        }
    }

    private static Properties parse(String report) {
        Properties p = new Properties();
        try {
            p.load(new StringReader(report));
        } catch (IOException | IllegalArgumentException e) {
            // not a test's lines
        }
        return p;
    }

    private static int number(Properties p, String key) {
        try {
            return Integer.parseInt(p.getProperty(key, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
