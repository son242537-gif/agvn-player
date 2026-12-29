/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which process of Wine's went while the game still ran, for su-kien.txt. Android 12 and later end an app's child
 * processes when all apps together have more than 32, or when one uses the CPU in the background, and the kernel ends one
 * when RAM runs out: the game then stands still or loses its sound, and no log said why. Android keeps a reason only for
 * the app's own process ({@link AgvnExitReason}), none for these, so the line holds what can be known: the name, when,
 * how many there were, the free RAM, and what the kernel counts ({@link AgvnRamLimit}). A game's own programs may end by
 * themselves (a launcher); {@link #OWN} do not before the game does. {@link #describe} is pure Java.
 */
final class AgvnWineGone {
    /** Wine's own processes, which stay as long as a program runs. */
    private static final List<String> OWN = Arrays.asList("services.exe", "winedevice.exe", "plugplay.exe", "svchost.exe",
            "rpcss.exe", "explorer.exe");
    /** What starts a game and may outlive it for a moment. */
    private static final List<String> STARTERS = Arrays.asList("winhandler.exe", AgvnRawMouse.EXE, "start.exe", "conhost.exe",
            "cmd.exe");
    private static final int MAX_LINES = 20;

    /** Process number → name, at the last look. */
    private static Map<String, String> last = new LinkedHashMap<>();
    private static long lastMs;
    private static int lines;

    private AgvnWineGone() {}

    /** A new game starts (AgvnSessionTrack.start). */
    static synchronized void reset() {
        last = new LinkedHashMap<>();
        lines = 0;
    }

    /** {@code pids}: Wine's processes now. Every poll of {@link AgvnSlowWatch}, off the UI thread. */
    static synchronized void seen(List<String> pids, long nowMs) {
        if (AgvnSessionTrack.endMs() != 0) return; // the game is over: they all go
        Map<String, String> now = new LinkedHashMap<>();
        for (String pid : pids) {
            String was = last.get(pid);
            now.put(pid, was != null && was.endsWith(".exe") ? was
                    : name(AgvnMemoryProbe.read(new File("/proc/" + pid + "/cmdline"))));
        }
        String gone = lines < MAX_LINES ? describe(last, now, (nowMs - lastMs) / 1000) : null;
        last = now;
        lastMs = nowMs;
        if (gone == null) return;
        lines++;
        AgvnSessionLog.event(gone + "; RAM trống " + AgvnMemoryProbe.freeMb() + " MB"
                + (AgvnRamLimit.endedAProcess() ? "; kernel đã tắt tiến trình của app vì hết RAM" : ""));
    }

    /** The line for what {@code before} had and {@code now} has not, {@code seconds} later; null when nothing went. */
    static String describe(Map<String, String> before, Map<String, String> now, long seconds) {
        StringBuilder names = new StringBuilder();
        boolean own = false;
        for (Map.Entry<String, String> e : before.entrySet()) {
            if (now.containsKey(e.getKey())) continue;
            names.append(names.length() > 0 ? ", " : "").append(e.getValue()).append(" (").append(e.getKey()).append(')');
            own |= own(e.getValue());
        }
        if (names.length() == 0) return null;
        boolean playing = false; // else Wine is closing, as the game's program is gone
        for (String name : now.values()) playing |= name.endsWith(".exe") && !own(name) && !STARTERS.contains(name);
        return "Tiến trình Wine đã mất khi game còn chạy: " + names + "; trước đó " + before.size() + " tiến trình, còn "
                + now.size() + "; trong " + seconds + " giây"
                + (seconds > 3 * AgvnSlowWatch.POLL_S ? " (người chơi ở ngoài app)" : "")
                + (own && playing ? "; có tiến trình của chính Wine, thứ chỉ tắt khi game đóng: có thể Android đã tắt nó" : "");
    }

    static boolean own(String name) {
        return OWN.contains(name) || name.startsWith("wineserver");
    }

    /** The program of a /proc/PID/cmdline: "services.exe", "wineserver"; "?" when it could not be read. */
    static String name(String cmdline) {
        int end = cmdline == null ? -1 : cmdline.indexOf('\0');
        String program = cmdline == null ? "" : end >= 0 ? cmdline.substring(0, end) : cmdline;
        String name = AgvnGracefulExit.exeName(program.trim());
        return name.isEmpty() ? "?" : name;
    }
}
