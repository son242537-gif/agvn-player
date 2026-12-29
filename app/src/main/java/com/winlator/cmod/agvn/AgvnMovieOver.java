/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.core.ProcessHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * A movie that is over while the game still waits for it. An Artemis game (64-bit, Proton 9, 26/12/2026) played its 4 s
 * WMV3 logo through DirectShow, then drew the same picture 30 times a second for as long as the player tapped. Wine
 * tells a game that its movie is over once every stream of it has ended: of this one's two, one had in one start and
 * none in the other. The decoder had refused nothing, so {@link AgvnMovieRules} saw nothing.
 *
 * <p>Wine does not print how long a movie is. That one is over shows in its threads, which do nothing any more while the
 * game keeps it open; that the game waits for it, in a picture that stays exactly the same while the player goes on
 * pressing, for {@link #WAITS_MS}. A movie that plays or loops keeps its threads busy, a game that has gone on answers a
 * press with another picture, and one that loads is left alone: none of them is asked about. The looks begin with
 * Wine's first line on a movie, end once the game has closed it, and are made only after a press.
 */
final class AgvnMovieOver {
    static final long POLL_MS = 2000, WAITS_MS = 10_000;
    static final int PRESSES = 5;

    private final XServerDisplayActivity activity;
    private final Runnable found;
    private final Looks looks = new Looks();
    private ScheduledExecutorService poller;
    /** The picture the game was found waiting with ({@link AgvnBlackScreen#picture}). */
    private volatile long waitsWith;

    /** {@code found}: run off the UI thread, once for each movie the game waits for. */
    AgvnMovieOver(XServerDisplayActivity activity, Runnable found) {
        this.activity = activity;
        this.found = found;
    }

    /** Wine wrote of a movie: the game may have one open. Any thread, every such line: kept cheap. */
    synchronized void opened() {
        if (poller != null) return;
        looks.restart();
        poller = Executors.newSingleThreadScheduledExecutor();
        poller.scheduleWithFixedDelay(this::poll, POLL_MS, POLL_MS, TimeUnit.MILLISECONDS);
    }

    private synchronized void closed() {
        if (poller != null) poller.shutdown();
        poller = null;
    }

    /** The game still shows the picture it was found waiting with. */
    boolean stillWaits() {
        return AgvnBlackScreen.picture() == waitsWith;
    }

    private void poll() {
        try {
            long now = SystemClock.uptimeMillis();
            int presses = AgvnSessionTrack.presses();
            if (activity.isFinishing() || activity.isDestroyed()) closed();
            else if (AgvnGamePause.isPaused()) looks.restart(); // the app stopped the game: nothing in it moves
            else if (!looks.quiet(now, presses)) look(now, presses);
        } catch (RuntimeException e) {
            Log.w("AGVN", "movie end check failed", e); // never in the game's way
        }
    }

    private void look(long now, int presses) {
        long work = work(threads());
        if (work < 0) { // the game has closed it
            closed();
            return;
        }
        // a game whose frames do not come through the app (DisplayX+) seems to stand still
        boolean busy = !looks.rests(work) || !AgvnSessionTrack.showedFrames()
                || AgvnStillLoading.now(System.currentTimeMillis())
                || AgvnFileLoad.loadingNow(now, AgvnBlackScreenRules.LOADING_SAMPLE_MS);
        long picture = busy ? 0 : AgvnBlackScreen.picture();
        if (!looks.next(now, presses, work, picture)) return;
        waitsWith = picture;
        closed();
        found.run();
    }

    /** The /proc/PID/task/TID/stat line of every thread of the game. */
    private static List<String> threads() {
        List<String> stats = new ArrayList<>();
        for (String pid : ProcessHelper.listRunningWineProcesses()) {
            File[] tasks = new File("/proc/" + pid + "/task").listFiles();
            if (tasks != null) for (File task : tasks) stats.add(AgvnMemoryProbe.read(new File(task, "stat")));
        }
        return stats;
    }

    /**
     * The CPU time, in clock ticks, of the threads that play a movie; -1 when none is open. GStreamer names a thread
     * after its pad ("multiqueue0:src", one for each stream until the movie is closed), FFmpeg after its codec
     * ("av:wmv3:df0").
     */
    static long work(Iterable<String> stats) {
        long ticks = 0;
        boolean open = false;
        for (String stat : stats) {
            int name = stat.indexOf('(') + 1;
            boolean queue = stat.startsWith("multiqueue", name);
            if (!queue && !stat.startsWith("av:", name)) continue;
            open |= queue;
            ticks += AgvnStartupProgress.cpuTicks(stat);
        }
        return open ? ticks : -1;
    }

    /** What the looks so far tell. Pure Java (JVM-testable). */
    static final class Looks {
        private long sinceMs, work = -1, picture;
        private int before;

        /** True while the player has pressed nothing since the last change: the game was asked for nothing. */
        boolean quiet(long nowMs, int presses) {
            if (presses != before) return false;
            sinceMs = nowMs;
            return true;
        }

        /** The movie's threads have done nothing since the last look. */
        boolean rests(long workNow) {
            return workNow == work;
        }

        /** Whatever was seen so far no longer counts. */
        void restart() {
            work = -1;
        }

        /** One look; true when the game waits for a movie that is over. {@code pictureNow} 0: it cannot be told. */
        boolean next(long nowMs, int presses, long workNow, long pictureNow) {
            boolean same = workNow == work && pictureNow != 0 && pictureNow == picture;
            work = workNow;
            picture = pictureNow;
            if (!same) {
                sinceMs = nowMs;
                before = presses;
            }
            return same && nowMs - sinceMs >= WAITS_MS && presses - before >= PRESSES;
        }
    }
}
