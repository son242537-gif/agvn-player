/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Build;

import java.io.File;

/**
 * The most RAM Android 17 lets one app hold, however much the phone has free. The game's Wine processes count as the
 * app's. Google's own numbers for a phone of 8 GB: 5 GB while the app is on screen, 3 GB behind another one. Over it
 * Android slows the app down, then ends it ({@link AgvnExitReason.Exit#cause}), or ends the game's process alone
 * ({@link #endedAProcess}). An app can ask for its limit from Android 17 QPR2 (API 37.2) on, and can never raise it.
 * https://source.android.com/docs/core/perf/memory-limiter
 */
final class AgvnRamLimit {
    /** Processes of the app the kernel had ended for want of RAM when the game started; -1 where it does not tell. */
    private static volatile long endedBefore = -1;

    private AgvnRamLimit() {}

    /** The limit (MB) on the whole app as it is now, or -1: there is none, or this Android does not say. */
    static long limitMb(Context ctx) {
        try {
            Class<?> type = Class.forName("android.app.MemoryBudgetManager"); // not in compileSdk 35
            Object manager = ctx.getSystemService(type);
            long bytes = manager != null ? (Long) type.getMethod("getPackageBudgetBytes").invoke(manager) : -1;
            return bytes > 0 ? bytes >> 20 : -1; // LIMIT_IS_DISABLED is -1
        } catch (ReflectiveOperationException | RuntimeException e) {
            return -1;
        }
    }

    /**
     * What the app may still take (MB) under {@code limitMb}: less what this process holds for itself ({@code status}:
     * its /proc/self/status). Android's count of the app's use would not do: the files read lately are in it, gigabytes
     * of them after a game was unpacked, and those go first when the room is needed.
     */
    static long leftMb(long limitMb, String status) {
        return Math.max(0, limitMb - Math.max(0, AgvnMemoryProbe.kb(status, "RssAnon:")) / 1024);
    }

    /** A game starts: what the kernel ended before is not this game's. Before Android 17 no app has a limit. */
    static void gameStarts() {
        endedBefore = Build.VERSION.SDK_INT < 37 ? -1 : ended();
    }

    /** The kernel ended a process of the app for want of RAM since the game started; false where it does not tell. */
    static boolean endedAProcess() {
        long before = endedBefore;
        return before >= 0 && more(before, ended());
    }

    static boolean more(long before, long now) {
        return before >= 0 && now > before;
    }

    /** Wine's processes are in the cgroup of the app process that started them, and an app may read its own. */
    private static long ended() {
        String group = group(AgvnMemoryProbe.read(new File("/proc/self/cgroup")));
        return group.isEmpty() ? -1 : ended(AgvnMemoryProbe.read(new File("/sys/fs/cgroup" + group, "memory.events")));
    }

    /** The cgroup v2 path in /proc/self/cgroup ("0::/apps/uid_10123/pid_3919"), or "". */
    static String group(String cgroups) {
        for (String line : cgroups.split("\n")) if (line.startsWith("0::")) return line.substring(3).trim();
        return "";
    }

    /** The processes a cgroup's memory.events counts as ended for want of RAM; -1 without that line. */
    static long ended(String events) {
        return AgvnMemoryProbe.kb(events, "oom_kill ");
    }
}
