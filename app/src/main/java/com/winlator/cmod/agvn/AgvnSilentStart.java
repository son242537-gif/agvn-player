/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.ProcessHelper;
import com.winlator.cmod.xserver.XLock;
import com.winlator.cmod.xserver.XServer;

import java.io.File;
import java.nio.charset.StandardCharsets;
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
 *
 * <p>Such a start does not come up any more, and without libagvnfastdir.so ({@link AgvnFastDir}) those phones' games
 * did. So after {@link #HANGS_MS} the app ends it and starts the game again without the library
 * ({@link AgvnSafeStart#hung}, {@link AgvnAutoStart}): the player had to give up two starts by hand before.
 */
public final class AgvnSilentStart {
    static final long FIRST_MS = 15_000, SECOND_MS = 60_000;
    static final int MOST = 8;
    /** A Wine that starts writes its first line within a second or so: none for this long, and it hangs. */
    static final long HANGS_MS = 30_000;
    /** What the wineserver writes first with esync on, whatever WINEDEBUG says. */
    static final String FIRST_LINE = "esync: up and running";
    private static long firstCheckMs = -1;
    private static int told;
    /** This start's wineserver while its first line is waited for; null when there is nothing to tell or to do. */
    private static volatile File server;
    private static long quietMs;
    private static volatile boolean again;

    private AgvnSilentStart() {}

    static synchronized void reset() {
        firstCheckMs = -1;
        told = 0;
        server = null;
        again = false;
    }

    /**
     * Wine starts now from {@code winePath} (GuestProgramLauncherComponent). Its silence is a hang only with esync on, and
     * the app can do something about it only when the library is in {@code preload}.
     */
    public static synchronized void starts(String preload, EnvVars env, String winePath) {
        boolean known = preload.contains(AgvnFastDir.LIB) && env != null && "1".equals(env.get("WINEESYNC"));
        server = known ? new File(winePath, "bin/wineserver") : null;
        quietMs = 0;
    }

    /**
     * A look at the start, {@code ms} after the one before: true, once, when Wine hangs. {@code lives}: a line or a
     * window came, which settles it. Only time in which it {@code runs} counts, not the game stopped or the player away.
     * A Wine whose server has no {@link #FIRST_LINE} to write (not one of Proton's) may be silent and well.
     */
    static synchronized boolean hangs(long ms, boolean runs, boolean lives) {
        if (server == null) return false;
        if (runs) quietMs += ms;
        if (!lives && quietMs < HANGS_MS) return false;
        File wineserver = server;
        server = null;
        return !lives && AgvnUnityInput.contains(wineserver, FIRST_LINE.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * From the start watch ({@link AgvnStartupProgress}), every {@code ms}, off the UI thread: true when Wine hangs and the
     * app ends this start and makes it again, now without the library.
     */
    static boolean startsAgain(XServerDisplayActivity activity, long ms) {
        if (server == null) return false;
        boolean runs = !AgvnGamePause.isPaused() && !AgvnLoadAway.away();
        if (!hangs(ms, runs, AgvnWineTail.get().seen() > 0 || anyWindow(activity.getXServer()))) return false;
        Shortcut s = activity.agvnShortcut();
        List<String> processes = processes();
        if (s == null || processes.isEmpty() || activity.isFinishing() || AgvnSessionTrack.endMs() != 0) return false;
        if (!AgvnSafeStart.hung(activity, s)) return false; // else the next start is without it, whoever makes it
        again = AgvnAutoStart.again(activity, s);
        AgvnSessionLog.event("Wine bị treo lúc mở: " + HANGS_MS / 1000 + " giây không ghi dòng nào. "
                + (again ? "App tự mở lại game," : "Lần sau app mở game") + " không có \"Tra tệp nhanh\""
                + " (libagvnfastdir.so). Tiến trình Wine: " + String.join("; ", processes));
        if (!again) { // the wait goes on for good: the player has to leave it
            AgvnStartupProgress.problem(R.string.agvn_nc_silent_start_leave);
            return false;
        }
        activity.runOnUiThread(() -> {
            Toast.makeText(activity, R.string.agvn_nc_silent_start_again, Toast.LENGTH_LONG).show();
            activity.agvnExit(); // at once: there is no game window to ask
        });
        return true;
    }

    /** True once the app ends this start to make it again: nothing in it was the game's or the player's doing. */
    static boolean again() {
        return again;
    }

    /** True when Wine has any window, its desktop included: it got past its own start. */
    private static boolean anyWindow(XServer xServer) {
        if (xServer == null) return false;
        try (XLock lock = xServer.lock(XServer.Lockable.WINDOW_MANAGER)) {
            return !xServer.windowManager.rootWindow.getChildren().isEmpty();
        }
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
        AgvnSessionLog.event(line((nowMs - firstCheckMs) / 1000, processes()));
    }

    private static List<String> processes() {
        List<String> all = new ArrayList<>();
        for (String pid : ProcessHelper.listRunningWineProcesses()) {
            if (all.size() == MOST) break;
            String dir = "/proc/" + pid + "/";
            all.add(describe(pid, read(dir + "stat"), read(dir + "wchan"), read(dir + "syscall"), threads(dir)));
        }
        return all;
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
