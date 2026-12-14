/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.ProcessHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * A Wine that wrote nothing at all. On an OPPO CPH2699 (SM6450, Adreno 710, Android 16, app 0.1.135, 14/12/2026) no
 * game came up: three and a half minutes of a spinning wait with every Wine channel on, and not one line, not even
 * the wineserver's first ("esync: up and running"). No Wine was left from before, and the log could not tell which
 * process stood where. Now, when Wine has written nothing half a minute and again a minute after the session's
 * first check, su-kien.txt lists Wine's processes: name, state, and what the kernel says each waits in
 * (/proc/&lt;pid&gt;/wchan, and the system call from /proc/&lt;pid&gt;/syscall when the phone lets the app read it).
 * Read only, of the app's own processes. The parsing is pure Java (JVM-testable).
 */
final class AgvnSilentStart {
    static final long FIRST_MS = 15_000, SECOND_MS = 60_000;
    static final int MOST = 8;
    private static long firstCheckMs = -1;
    private static int told;

    private AgvnSilentStart() {}

    static synchronized void reset() {
        firstCheckMs = -1;
        told = 0;
    }

    /** From the slow watch ({@link AgvnSessionLog#keepWineTail}); {@code linesSeen}: Wine's lines so far. */
    static synchronized void check(long nowMs, long linesSeen) {
        if (nowMs < 0 || linesSeen > 0 || told >= 2) return;
        if (firstCheckMs < 0) {
            firstCheckMs = nowMs;
            return;
        }
        if (!due(nowMs - firstCheckMs, told)) return;
        told++;
        List<String> all = new ArrayList<>();
        for (String pid : ProcessHelper.listRunningWineProcesses()) {
            if (all.size() == MOST) break;
            String dir = "/proc/" + pid + "/";
            all.add(describe(pid, read(dir + "stat"), read(dir + "wchan"), read(dir + "syscall"), threads(dir)));
        }
        AgvnSessionLog.event(line((nowMs - firstCheckMs) / 1000, all));
    }

    static boolean due(long sinceFirstMs, int told) {
        return sinceFirstMs >= (told == 0 ? FIRST_MS : SECOND_MS);
    }

    static String line(long seconds, List<String> processes) {
        String head = "Wine chưa ghi dòng nào sau hơn " + seconds + " giây kể từ lần kiểm đầu. ";
        return processes.isEmpty() ? head + "Không có tiến trình Wine nào đang chạy."
                : head + "Tiến trình Wine: " + String.join("; ", processes);
    }

    /** "wineserver (1234) S, 3 luồng, chờ ở do_epoll_wait, syscall 22" from the files of /proc/&lt;pid&gt;. */
    static String describe(String pid, String stat, String wchan, String syscall, int threads) {
        String name = "?", state = "?";
        int open = stat.indexOf('('), close = stat.lastIndexOf(')');
        if (open >= 0 && close > open) {
            name = stat.substring(open + 1, close);
            String rest = stat.substring(close + 1).trim();
            if (!rest.isEmpty()) state = rest.substring(0, 1);
        }
        StringBuilder s = new StringBuilder(name).append(" (").append(pid).append(") ").append(state(state));
        if (threads > 0) s.append(", ").append(threads).append(" luồng");
        String where = wchan.trim();
        if (!where.isEmpty() && !where.equals("0")) s.append(", chờ ở ").append(where);
        String call = syscall.trim();
        if (!call.isEmpty()) s.append(", syscall ").append(call.split("\\s+")[0]);
        return s.toString();
    }

    static String state(String letter) {
        switch (letter) {
            case "R": return "đang chạy (R)";
            case "S": return "đang chờ (S)";
            case "D": return "chờ đĩa (D)";
            case "T": return "bị dừng (T)";
            case "t": return "bị dừng để dò lỗi (t)";
            case "Z": return "đã chết, chưa dọn (Z)";
            default: return "trạng thái " + letter;
        }
    }

    private static int threads(String dir) {
        String[] tasks = new File(dir + "task").list();
        return tasks == null ? 0 : tasks.length;
    }

    private static String read(String path) {
        try {
            byte[] b = new byte[512];
            try (java.io.FileInputStream in = new java.io.FileInputStream(path)) {
                int n = in.read(b);
                return n <= 0 ? "" : new String(b, 0, n, java.nio.charset.StandardCharsets.UTF_8);
            }
        } catch (java.io.IOException | RuntimeException e) {
            return "";
        }
    }
}
