/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.system.Os;
import android.system.OsConstants;

import java.io.File;

/**
 * What the game did in a pause between its frames ({@link AgvnFrameStalls}): worked (loads, computes) or waited. The
 * FPS limit can only make a game wait, so a pause its main thread worked through is not the limit's. On 01/10/2026 the
 * vsync limit was blamed for freezes of 5 and 9 s; a look at the same game's threads later that day found its main
 * thread at about 95% of a core in all five freezes, under upstream's timer as well.
 *
 * <p>{@link AgvnSlowWatch} names the game's process. The CPU time is read from /proc at most twice a second, as frames
 * come, so a pause is measured from half a second before it at the most. Used on the X server's thread only.
 */
final class AgvnStallCause {
    private static final long EVERY_NS = 500_000_000L;
    /** Shares of one core: from here on the game was working, or did next to nothing. */
    private static final double WORKS = 0.5, RESTS = 0.1;
    /** The running game's process, whose number its main thread has too; null = not known (yet). */
    static volatile String game;

    private String pid;
    private long atNs, stoppedAtNs, main, all;

    /** A game frame without a pause before it. {@code stoppedNs}: as in {@link AgvnFrameStalls#onFrame}. */
    void onFrame(long nowNs, long stoppedNs) {
        String now = game;
        if (now != null && (!now.equals(pid) || nowNs - atNs >= EVERY_NS)) look(now, nowNs, stoppedNs);
    }

    /** The end of the pause's line for the session's events; "" when the game's process was not known before it. */
    String after(long nowNs, long stoppedNs) {
        String now = game;
        boolean known = pid != null && pid.equals(now);
        long ns = nowNs - atNs - (stoppedNs - stoppedAtNs), mainBefore = main, allBefore = all;
        if (now != null) look(now, nowNs, stoppedNs);
        double ticks = Os.sysconf(OsConstants._SC_CLK_TCK) * (ns / 1e9);
        return !known || pid == null || ticks <= 0 ? "" : words((main - mainBefore) / ticks, (all - allBefore) / ticks);
    }

    private void look(String game, long nowNs, long stoppedNs) {
        try {
            main = ticks("/proc/" + game + "/task/" + game + "/stat");
            all = ticks("/proc/" + game + "/stat");
            pid = game;
            atNs = nowNs;
            stoppedAtNs = stoppedNs;
        } catch (RuntimeException e) {
            pid = null; // the process ended
        }
    }

    private static long ticks(String stat) {
        return AgvnStartupProgress.cpuTicks(AgvnMemoryProbe.read(new File(stat)));
    }

    /** {@code main} and {@code all}: the CPU of the game's main thread and of the whole game, in cores. */
    static String words(double main, double all) {
        String did = main >= WORKS ? "game đang bận tính hoặc nạp"
                : all >= WORKS ? "luồng chính chờ một luồng khác của game làm việc"
                : all < RESTS ? "game đứng chờ, gần như không chạy" : "game chạy rất ít";
        return "; lúc đó luồng chính của game dùng " + percent(main) + ", cả game " + percent(all) + " một nhân CPU: " + did;
    }

    private static String percent(double cores) {
        return Math.round(Math.max(0, cores) * 100) + "%";
    }
}
