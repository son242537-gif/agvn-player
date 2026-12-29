/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A log package in a few lines of text that go beside the zip ({@link AgvnLogSend}), into the relay's message:
 * support's bot, and a person on a phone, read them without opening the file. The phone's chip, GPU and RAM, how the
 * game's last run ended and what the app saw go wrong in it, or how far the app's own set-up came. Every line is from
 * the package itself. Pure Java.
 */
final class AgvnLogSummary {
    /** Characters: about what the relay's message has room for. The last lines are the ones left out. */
    static final int MAX = 1500;
    private static final int LINE = 240, EVENT = 160, EVENTS = 5, ERROR_LINES = 3, SETUP_LINES = 3, READ = 1 << 20;
    /** Lines of a run's summary that say nothing new: the relay has them from the other headers, or they name files. */
    private static final String[] KNOWN = {"AGVN Player:", "Game:", "Bắt đầu:", "Kết thúc (ghi lúc):", "App:", "Máy:",
            "Nhật ký engine", "Nhiệt:", "Sự kiện:", "game=", "process=", "rtp=", "tombstone="};
    /** The lines of the phone's facts that tell most. */
    private static final String[] PHONE = {"Chip:", "GPU:", "RAM:", "Quyền bộ nhớ: chưa"};
    /** Events of a run that tell of trouble, among the many about how it was started. */
    private static final Pattern TROUBLE = Pattern.compile("\\[[\\d:]+] (?:Tự sửa lỗi:|Game (?:văng|đứng hình|chậm"
            + "|không vẽ|tắt|và mọi)|Wine (?:kết thúc|bị treo)|Màn hình đen|Driver |Phim trong game|Cảnh báo|Căn cứ"
            + "|Android không cấp|Hộp lỗi|Không chạy được|App đóng game).*");

    private AgvnLogSummary() {}

    /** The lines for {@code zip}, at most {@link #MAX} characters; "" when it says nothing or cannot be read. */
    static String of(File zip) {
        List<String> lines = new ArrayList<>();
        try (ZipFile z = new ZipFile(zip)) {
            for (String line : lines(z, AgvnLiveLogs.APP + "/" + AgvnLiveLogs.DEVICE, AgvnLiveLogs.DEVICE))
                if (starts(line, PHONE)) lines.add(cut(line, LINE));
            tail(lines, lines(z, new File(AgvnSystemSetup.LOG).getName()), SETUP_LINES);
            String now = String.join("\n", lines(z, AgvnLiveLogs.APP + "/" + AgvnLiveLogs.LIGHT));
            if (!now.isEmpty()) { // a "Chạy nhẹ" game still open: its run has no folder yet
                Properties p = new Properties();
                p.load(new StringReader(now));
                lines.add("Đang chơi bằng Chạy nhẹ");
                facts(lines, Arrays.asList(AgvnLightLog.text(p, null).split("\n")));
            }
            run(lines, z);
        } catch (IOException | RuntimeException e) {
            // what was read so far stands
        }
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            if (out.length() + line.length() + 1 > MAX) break;
            out.append(out.length() > 0 ? "\n" : "").append(line);
        }
        return out.toString();
    }

    /** The newest run that has a folder in {@code z}. */
    private static void run(List<String> lines, ZipFile z) throws IOException {
        String stamp = "", dir = "";
        for (ZipEntry e : Collections.list(z.entries())) {
            String name = e.getName(), of = AgvnLogFit.session(name);
            if (of.compareTo(stamp) <= 0) continue;
            stamp = of;
            dir = name.substring(0, name.lastIndexOf('/') + 1);
        }
        if (dir.isEmpty()) return;
        String[] path = dir.split("/"); // "phien/<game>/<session>/" where a package holds several games' runs
        lines.add("Lần chơi " + stamp + (path.length > 2 ? " (" + path[path.length - 2] + ")" : ""));
        facts(lines, lines(z, dir + AgvnSessionLog.SUMMARY));
        List<String> error = lines(z, dir + AgvnLightLog.RUNNER_ERROR, dir + AgvnLightDoctor.CRASH_FILE);
        for (String line : error.subList(0, Math.min(ERROR_LINES, error.size()))) lines.add("Lỗi: " + cut(line, LINE));
        List<String> trouble = new ArrayList<>();
        for (String line : lines(z, dir + AgvnSessionLog.EVENTS)) if (TROUBLE.matcher(line).matches()) trouble.add(cut(line, EVENT));
        tail(lines, trouble, EVENTS);
    }

    private static void facts(List<String> lines, List<String> summary) {
        for (String line : summary) if (!starts(line, KNOWN)) lines.add(cut(line, LINE));
    }

    private static void tail(List<String> lines, List<String> from, int count) {
        for (String line : from.subList(Math.max(0, from.size() - count), from.size())) lines.add(cut(line, LINE));
    }

    private static boolean starts(String line, String[] with) {
        for (String s : with) if (line.startsWith(s)) return true;
        return false;
    }

    private static String cut(String line, int max) {
        return line.length() > max ? line.substring(0, max) + "…" : line;
    }

    /** The lines with text of the first of {@code names} that {@code z} has; none when it has none. */
    private static List<String> lines(ZipFile z, String... names) throws IOException {
        List<String> out = new ArrayList<>();
        for (String name : names) {
            ZipEntry e = z.getEntry(name);
            if (e == null) continue;
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] buf = new byte[16 * 1024];
            try (InputStream in = z.getInputStream(e)) {
                for (int n; all.size() < READ && (n = in.read(buf)) > 0; ) all.write(buf, 0, n);
            }
            for (String line : new String(all.toByteArray(), StandardCharsets.UTF_8).split("\\R"))
                if (!line.trim().isEmpty()) out.add(line.trim());
            return out;
        }
        return out;
    }
}
