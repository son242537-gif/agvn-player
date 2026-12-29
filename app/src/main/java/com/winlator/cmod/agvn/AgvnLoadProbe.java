/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Process;
import android.system.Os;
import android.system.OsConstants;

import com.winlator.cmod.core.ProcessHelper;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How busy the GPU ({@link AgvnGpuLoad}) and the game's busiest thread are, for the slow-game checks. The threads are
 * Wine's processes (the game's main thread, DXVK's, the emulator's) for a Windows game, or this process for a "Chạy
 * nhẹ" runner (Ren'Py, mkxp-z). An HTML game runs in WebView's own process, which the app cannot read: no threads.
 * Also how much those processes have read ({@link AgvnStillLoading}). {@link #busiest}, {@link #mainThread(Map, Map,
 * long, long)} and {@link #fileBytes} are pure Java (JVM-testable).
 */
final class AgvnLoadProbe {
    enum Threads { WINE, SELF, NONE }

    /** {@link #readMb} on a phone that does not tell. */
    static final long UNKNOWN = Long.MIN_VALUE;
    /** What Wine's server answers a call with, bytes: a game that spins on such calls reads no data. */
    private static final int REPLY = 64;

    private final AgvnGpuLoad gpu = new AgvnGpuLoad();
    private final Threads threads;
    private final Map<String, Long> lastTicks = new HashMap<>();
    private List<String> pids = Collections.emptyList();
    private long lastMs;
    private double main = -1;
    private String game;

    AgvnLoadProbe(Threads threads) {
        this.threads = threads;
    }

    /** GPU busy percent now, or -1 when this phone does not tell apps. */
    int gpuPercent(long nowMs) {
        return gpu.percent(nowMs);
    }

    /** The share of one core the busiest thread used since the last call (1.0 = a whole core); -1 when unknown. */
    double busiestThread(long nowMs) {
        if (threads == Threads.NONE) return -1;
        pids = threads == Threads.WINE
                ? ProcessHelper.listRunningWineProcesses() : Collections.singletonList(String.valueOf(Process.myPid()));
        Map<String, Long> ticks = threadTicks(pids);
        long ticksPerSecond = Os.sysconf(OsConstants._SC_CLK_TCK);
        double busiest = busiest(lastTicks, ticks, nowMs - lastMs, ticksPerSecond);
        main = mainThread(lastTicks, ticks, nowMs - lastMs, ticksPerSecond);
        game = game(ticks);
        lastTicks.clear();
        lastTicks.putAll(ticks);
        lastMs = nowMs;
        return busiest;
    }

    /** The processes {@link #busiestThread} last looked at. */
    List<String> processes() {
        return pids;
    }

    /** The game's process at the last {@link #busiestThread}, or null. */
    String game() {
        return game;
    }

    /** The share of one core the game's main thread used up to the last {@link #busiestThread}; -1 when unknown. */
    double mainThread() {
        return main;
    }

    /** MB the processes {@link #busiestThread} last looked at have read from files so far, or {@link #UNKNOWN}. */
    long readMb() {
        long sum = UNKNOWN;
        for (String pid : pids) {
            long bytes = fileBytes(AgvnMemoryProbe.read(new File("/proc/" + pid + "/io")));
            if (bytes != UNKNOWN) sum = sum == UNKNOWN ? bytes : sum + bytes;
        }
        return sum == UNKNOWN ? UNKNOWN : sum >> 20;
    }

    /** The bytes read() gave a process, from its /proc/PID/io, less a {@link #REPLY} for each call; else UNKNOWN. */
    static long fileBytes(String io) {
        long bytes = AgvnMemoryProbe.kb(io, "rchar:"), calls = AgvnMemoryProbe.kb(io, "syscr:");
        return bytes < 0 || calls < 0 ? UNKNOWN : bytes - REPLY * calls;
    }

    static double busiest(Map<String, Long> before, Map<String, Long> after, long ms, long ticksPerSecond) {
        if (before.isEmpty() || ms <= 0 || ticksPerSecond <= 0) return -1;
        long most = 0;
        for (Map.Entry<String, Long> e : after.entrySet()) {
            Long was = before.get(e.getKey());
            if (was != null) most = Math.max(most, e.getValue() - was);
        }
        return most * 1000.0 / ticksPerSecond / ms;
    }

    /** The process whose threads have worked the most so far, or null without any. */
    static String game(Map<String, Long> ticks) {
        Map<String, Long> worked = new HashMap<>();
        for (Map.Entry<String, Long> e : ticks.entrySet())
            worked.merge(e.getKey().substring(0, e.getKey().indexOf('/')), e.getValue(), Long::sum);
        String game = null;
        for (String pid : worked.keySet()) if (game == null || worked.get(pid) > worked.get(game)) game = pid;
        return game;
    }

    /** Of {@link #game}. Wine runs a program's main thread in the thread with its process's own number. */
    static double mainThread(Map<String, Long> before, Map<String, Long> after, long ms, long ticksPerSecond) {
        String game = game(after);
        Long was = before.get(game + "/" + game), now = after.get(game + "/" + game);
        return was == null || now == null || ms <= 0 || ticksPerSecond <= 0 ? -1 : (now - was) * 1000.0 / ticksPerSecond / ms;
    }

    /** utime + stime of each thread of {@code pids}, by "pid/tid". */
    private static Map<String, Long> threadTicks(List<String> pids) {
        Map<String, Long> ticks = new HashMap<>();
        for (String pid : pids) {
            File[] tasks = new File("/proc/" + pid + "/task").listFiles();
            if (tasks == null) continue;
            for (File task : tasks) {
                try {
                    String stat = new String(Files.readAllBytes(new File(task, "stat").toPath()), StandardCharsets.UTF_8);
                    ticks.put(pid + "/" + task.getName(), AgvnStartupProgress.cpuTicks(stat));
                } catch (IOException | RuntimeException ignored) {
                    // the thread just ended
                }
            }
        }
        return ticks;
    }
}
