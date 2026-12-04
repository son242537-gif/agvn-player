/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import com.winlator.cmod.R;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * "Game đang nạp…": a Windows game that draws through Vulkan or OpenGL, has shown no frame for some seconds, and
 * keeps a thread busy is loading. A Unity game drew one frame, then loaded its scene for 46 s on a black screen
 * (Wizard School Exchange Student, 01/12/2026), and the player took it for a freeze; MTool and GVNVH18 Player both
 * say when a game loads. The status line at the top right says so and counts the seconds, and is gone with the next
 * frame. It stays quiet for a game that draws only when its picture changes (it never "presents": a visual novel
 * waiting for a tap), for one whose threads rest (frozen, or waiting: "Tự sửa lỗi" knows those), while the game is
 * paused, and while the app's own start line still shows ({@link AgvnStartupProgress}). {@link #loading} is pure.
 */
public final class AgvnLoadingHint {
    private static final String TAG = "AGVN";
    /** No frame for this long before the line shows; the threads are looked at from {@link #LOOK_MS} on. */
    static final long QUIET_MS = 3000, LOOK_MS = 2000, TICK_MS = 1000;
    /** A game that presented this many frames draws through Vulkan or OpenGL. */
    static final int PRESENTS = 20;
    /** The busiest thread's share of a core that counts as working. */
    static final double BUSY = 0.5;

    private final Activity activity;
    private final AgvnStatusLine status;
    private final BooleanSupplier starting;
    private final AgvnLoadProbe probe = new AgvnLoadProbe(AgvnLoadProbe.Threads.WINE);
    private ScheduledExecutorService timer;
    private boolean looking, shown;

    public AgvnLoadingHint(Activity activity, AgvnStatusLine status, BooleanSupplier starting) {
        this.activity = activity;
        this.status = status;
        this.starting = starting;
    }

    /** Back on the game (onResume). */
    public synchronized void start() {
        if (timer != null || status == null) return;
        timer = Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "AgvnLoadingHint"));
        timer.scheduleWithFixedDelay(this::tick, TICK_MS, TICK_MS, TimeUnit.MILLISECONDS);
    }

    /** The player left the game, or it ended (onPause). */
    public synchronized void stop() {
        if (timer != null) timer.shutdownNow();
        timer = null;
        looking = false;
        show(null);
    }

    private void tick() {
        try {
            long now = System.currentTimeMillis(), quiet = AgvnSessionTrack.msSinceFrame(now);
            if (quiet < LOOK_MS || quiet == Long.MAX_VALUE) {
                looking = false;
                show(null);
                return;
            }
            double busiest = probe.busiestThread(now);
            if (!looking) { // the first look only sets what the next one is measured from
                looking = true;
                return;
            }
            boolean loading = loading(AgvnInputHold.framesShown(), quiet, busiest, AgvnGamePause.isPaused(),
                    starting.getAsBoolean());
            show(loading ? activity.getString(R.string.agvn_loading_hint, clock(quiet)) : null);
        } catch (RuntimeException e) {
            Log.w(TAG, "loading hint not updated", e);
        }
    }

    private synchronized void show(String text) {
        if (text == null && !shown) return;
        shown = text != null;
        activity.runOnUiThread(() -> status.setLoading(text));
    }

    /**
     * True when the line should show: the game draws by presenting ({@code presents} frames so far), has shown
     * nothing for {@code quietMs}, and its busiest thread used {@code busiestThread} of a core since the last look
     * (-1 when unknown).
     */
    static boolean loading(long presents, long quietMs, double busiestThread, boolean paused, boolean starting) {
        return !paused && !starting && presents >= PRESENTS && quietMs >= QUIET_MS && busiestThread >= BUSY;
    }

    /** "0:07", "1:23". */
    static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }
}
