/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What Wine makes of a game's movie, one line for su-kien.txt: its decoder, the picture that gives, the one the game
 * gets, and how long a row of it is in memory. Wine names them only as a movie opens, and a long detailed log is cut in
 * the middle: of a striped Unreal movie 52 MB were left out, its opening with them (13/12/2026). Each kind of movie is
 * said once, as its first picture reaches the game. Read from Wine's output of a play session with "Ghi log Wine chi
 * tiết" on ({@link AgvnElectra#DECODER_LOG}, or a GST_DEBUG of the player's); with it off Wine names no format, and
 * nothing is said. Gets one line at a time (ProcessHelper). Pure Java (JVM-testable).
 */
final class AgvnMovieFacts {
    /** "&lt;avdec_h264-1&gt; setting caps video/x-raw, format=(string)I420, ...": the decoder and its picture. */
    private static final Pattern DECODED = Pattern.compile("<(\\w+?)(?:-?\\d+)?> setting caps video/x-raw, (.*)");
    /** wg_transform.c: what the game is told it gets, before the first picture and whenever it changes. */
    private static final Pattern GIVEN = Pattern.compile("output caps video/x-raw, (.*)");
    private static final Pattern PICTURE = Pattern.compile("read_transform_output_video: \\w+ (\\d+) bytes");
    private static final Pattern FORMAT = Pattern.compile("format=\\(string\\)(\\w+)");
    private static final Pattern WIDTH = Pattern.compile("width=\\(int\\)(\\d+)"),
            HEIGHT = Pattern.compile("height=\\(int\\)(\\d+)");

    private final Set<String> said = new HashSet<>();
    private String decoded, given;

    /** Reads one line of Wine's output; the line to keep when a movie of a new kind hands over a picture, else null. */
    String line(String line) {
        if (line == null || !line.contains("video")) return null;
        Matcher m = DECODED.matcher(line);
        if (m.find()) {
            decoded = m.group(1) + " giải mã ra " + picture(m.group(2));
            return null;
        }
        m = GIVEN.matcher(line);
        if (m.find()) {
            given = m.group(1);
            return null;
        }
        if (given == null) return null;
        m = PICTURE.matcher(line);
        if (!m.find()) return null;
        String fact = "Phim trong game: " + (decoded != null ? decoded + ", " : "") + "game nhận " + picture(given)
                + ", " + m.group(1) + " byte mỗi khung" + rows(given, Long.parseLong(m.group(1)));
        return said.add(fact) ? fact : null;
    }

    /** "NV12 1280x720" of the caps {@code caps}. */
    private static String picture(String caps) {
        return value(FORMAT, caps) + " " + value(WIDTH, caps) + "x" + value(HEIGHT, caps);
    }

    /** How long a row of the picture is, from the size of a whole one; "" for a format not known here. */
    static String rows(String caps, long bytes) {
        String format = value(FORMAT, caps), width = value(WIDTH, caps), height = value(HEIGHT, caps);
        boolean planes = format.matches("NV12|I420|YV12"); // light, then colour at half its height
        if (!planes && !format.matches("BGR[Ax]") || width.equals("?") || height.equals("?")) return "";
        long wide = Long.parseLong(width) * (planes ? 1 : 4), halves = Long.parseLong(height) * (planes ? 3 : 2);
        if (bytes * 2 % halves != 0) return " (không khớp cỡ hình)";
        long row = bytes * 2 / halves;
        return " (dòng " + row + " byte, " + (row == wide ? "không đệm)" : "bề ngang chỉ " + wide + ")");
    }

    private static String value(Pattern p, String caps) {
        Matcher m = p.matcher(caps);
        return m.find() ? m.group(1) : "?";
    }
}
