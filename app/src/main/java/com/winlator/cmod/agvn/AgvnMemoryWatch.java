/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.R;

import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Watches memory every 5 s while a game is on screen ({@link AgvnMemoryRules} decides). On a warning it shows a bar
 * over the game with "Thoát game an toàn", so the player can save and leave before Android kills the whole app.
 * Warnings and the session's peaks go to the session log. Under twice the bar's level, free RAM is also read every
 * second for "Tự sửa lỗi" ({@link AgvnSessionTrack#memory}): a game that loads fast can use up its last gigabyte
 * between two polls (Legend Cleaner closed while loading; its lowest poll had 947 MB free).
 */
public final class AgvnMemoryWatch {
    private static final String TAG = "AGVN";
    private static final long POLL_S = 5, QUICK_MS = 1000, PEAKS_EVERY_MS = 60_000, GPU_EVERY_MS = 30_000;
    private static volatile long lastInputMs = SystemClock.uptimeMillis();
    private static volatile long playerInputMs;

    private final Activity activity;
    private final Runnable exitGame;
    /** False for a game in a process the app cannot read: the bar then says what is free alone. */
    private final boolean counted;
    private final long totalMb = AgvnMemoryProbe.totalMb();
    private final AgvnMemoryRules rules = new AgvnMemoryRules(totalMb);
    private final long startedMs = SystemClock.uptimeMillis();
    private ScheduledExecutorService poller;
    private long minFreeMb = Long.MAX_VALUE, maxRssMb, maxDmabufMb, maxGpuMb, maxSwapMb, peaksWrittenMs;
    /** GPU driver memory at its last reading ({@link AgvnMemoryRules#gpuMb}), and when that was. */
    private long gpuMb, gpuAtMs = Long.MIN_VALUE / 2;
    /** The last poll found free RAM under twice the bar's level. */
    private volatile boolean nearLow;

    public AgvnMemoryWatch(Activity activity, Runnable exitGame) {
        this(activity, exitGame, true);
    }

    AgvnMemoryWatch(Activity activity, Runnable exitGame, boolean counted) {
        this.activity = activity;
        this.exitGame = exitGame;
        this.counted = counted;
    }

    /** Called on every touch, key or controller input. */
    public static void touched() {
        lastInputMs = SystemClock.uptimeMillis();
        playerInputMs = lastInputMs;
    }

    /** SystemClock.uptimeMillis() of the player's last touch, key or controller input; 0 before the first one. */
    static long playerInputMs() {
        return playerInputMs;
    }

    /** Milliseconds from the player's last input to {@code endMs} (wall clock); Long.MAX_VALUE without one. */
    static long sincePlayerInput(long endMs) {
        return sinceInput(playerInputMs, SystemClock.uptimeMillis(), System.currentTimeMillis() - endMs);
    }

    /** {@link #sincePlayerInput}: an input at {@code inputMs}, an end {@code sinceEndMs} before {@code nowMs}. Pure Java. */
    static long sinceInput(long inputMs, long nowMs, long sinceEndMs) {
        return inputMs == 0 ? Long.MAX_VALUE : nowMs - sinceEndMs - inputMs;
    }

    public synchronized void start() {
        if (poller != null) return;
        AgvnSessionTrack.ramFloor(AgvnMemoryRules.floorMb(rules.lowFreeMb, androidKillMb()));
        poller = Executors.newSingleThreadScheduledExecutor();
        poller.scheduleWithFixedDelay(this::poll, POLL_S, POLL_S, TimeUnit.SECONDS);
        poller.scheduleWithFixedDelay(this::quick, QUICK_MS, QUICK_MS, TimeUnit.MILLISECONDS);
    }

    /** The free RAM (MB) at which Android starts ending apps on this phone; 0 when it does not say. */
    private long androidKillMb() {
        try {
            android.app.ActivityManager.MemoryInfo info = new android.app.ActivityManager.MemoryInfo();
            activity.getSystemService(android.app.ActivityManager.class).getMemoryInfo(info);
            return info.threshold >> 20;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public synchronized void stop() {
        if (poller != null) poller.shutdownNow();
        poller = null;
    }

    /** The game ended: stop and write the peaks. */
    public void finish() {
        stop();
        writePeaks();
        activity.runOnUiThread(() -> AgvnWarningBar.hide(activity));
    }

    private void poll() {
        try {
            long now = SystemClock.uptimeMillis(), free = AgvnMemoryProbe.freeMb();
            AgvnMemoryProbe.Usage use = AgvnMemoryProbe.appUsage(now - gpuAtMs >= GPU_EVERY_MS);
            if (use.gpuMb >= 0) {
                gpuMb = AgvnMemoryRules.gpuMb(use.gpuMb, totalMb, free, use.rssMb, use.dmabufMb);
                gpuAtMs = now;
            }
            long gpu = gpuMb;
            synchronized (this) {
                if (free >= 0) minFreeMb = Math.min(minFreeMb, free);
                maxRssMb = Math.max(maxRssMb, use.rssMb);
                maxDmabufMb = Math.max(maxDmabufMb, use.dmabufMb);
                maxGpuMb = Math.max(maxGpuMb, gpu);
                maxSwapMb = Math.max(maxSwapMb, use.swapMb);
            }
            AgvnSessionTrack.memory(System.currentTimeMillis(), free, rules.lowFreeMb); // for AgvnDoctor at the end
            AgvnSessionTrack.used(System.currentTimeMillis(), use.rssMb + use.dmabufMb); // for AgvnBlackScreen
            nearLow = free >= 0 && free < 2 * rules.lowFreeMb;
            if (now - peaksWrittenMs >= PEAKS_EVERY_MS) writePeaks();
            AgvnMemoryRules.Reason reason = rules.feed(now, startedMs, free, use.rssMb + use.dmabufMb, lastInputMs);
            if (reason == AgvnMemoryRules.Reason.NONE) return;
            AgvnSessionLog.event("Cảnh báo RAM (" + reason + "): còn trống " + free + " MB, app và game RSS "
                    + use.rssMb + " MB, DMA-BUF " + use.dmabufMb + " MB, GPU (ước lượng) " + gpu
                    + " MB, đã nén sang swap " + use.swapMb + " MB");
            activity.runOnUiThread(() -> showBar(reason, free, use, gpu));
        } catch (RuntimeException e) {
            Log.w(TAG, "memory watch sample failed", e);
        }
    }

    /** Free RAM between polls while it is near the bar's level: the session's lowest, and the doctor's sample. */
    private void quick() {
        if (!nearLow) return;
        try {
            long free = AgvnMemoryProbe.freeMb();
            if (free < 0) return;
            synchronized (this) {
                minFreeMb = Math.min(minFreeMb, free);
            }
            AgvnSessionTrack.memory(System.currentTimeMillis(), free, rules.lowFreeMb);
        } catch (RuntimeException e) {
            Log.w(TAG, "memory watch quick sample failed", e);
        }
    }

    private synchronized void writePeaks() {
        peaksWrittenMs = SystemClock.uptimeMillis();
        if (minFreeMb == Long.MAX_VALUE) return;
        AgvnSessionLog.note(AgvnSessionLog.RAM, "RAM trống thấp nhất " + minFreeMb + " MB; app và game cao nhất: RSS "
                + maxRssMb + " MB, DMA-BUF " + maxDmabufMb + " MB, GPU (ước lượng) " + maxGpuMb
                + " MB, đã nén sang swap " + maxSwapMb + " MB\n");
    }

    /** {@code gpuMb}: the GPU driver's memory, counted as the game's and as graphics memory. */
    private void showBar(AgvnMemoryRules.Reason reason, long freeMb, AgvnMemoryProbe.Usage use, long gpuMb) {
        String detail = !counted ? activity.getString(R.string.agvn_nc_ram_free, gb(freeMb))
                : activity.getString(R.string.agvn_ram_detail, gb(freeMb), gb(use.rssMb + use.dmabufMb + gpuMb), gb(use.dmabufMb + gpuMb));
        if (reason == AgvnMemoryRules.Reason.GROWING) detail += "\n" + activity.getString(R.string.agvn_ram_growing);
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_ram_title), detail,
                new AgvnWarningBar.Choice(R.string.agvn_ram_later, rules::later), // asked again only if RAM halves
                new AgvnWarningBar.Choice(R.string.agvn_ram_exit, exitGame));
    }

    /** "1,2 GB" (Vietnamese decimal comma). */
    static String gb(long mb) {
        return String.format(new Locale("vi", "VN"), "%.1f GB", Math.max(0, mb) / 1024.0);
    }
}
