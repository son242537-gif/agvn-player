/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.widget.XServerRendererView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * While a Windows game plays: every 5 s its FPS, the GPU's load and its busiest thread. When it stays slow for a minute
 * (steadily under 20 FPS, not a still screen, not the player's own FPS cap), a bar over the game says what is busy and
 * offers that problem's fixes ({@link AgvnSlowBar}; game-problems.json: slow-gpu, slow-cpu, slow, slow-unknown). Once
 * per game session; "Để vậy" stops asking for this game. {@link #verdict} also serves the "Chạy nhẹ" games
 * ({@link AgvnLightSlow}). The polls go on after that: when the game ends, the session events get its last minute
 * ({@link #lastMinute}).
 */
public final class AgvnSlowWatch {
    private static final String TAG = "AGVN";
    static final long POLL_S = 5, WARMUP_S = 90;
    static final int WINDOW = 12, SLOW_FPS = 20, STILL_FPS = 5, GPU_BUSY = 85;
    static final double CPU_BUSY = 0.9, CPU_BUSY_ALONE = 0.95, CPU_FREE = 0.5;
    /** Frame rates under {@link #SLOW_FPS} a game may keep by its own clock, and how near them it then stays. */
    private static final double[] OWN_FPS = {10, 12, 15, 20};
    private static final double OWN_FPS_SPREAD = 0.5;
    /** game-problems.json: Mali's tiler heap ran out again and again ({@link AgvnEvidence#TILER_OOM_MANY}). */
    static final String TILER_PROBLEM = "gpu-tiler", TILER_EVENT = "GPU hết bộ nhớ dựng hình (Mali, TILER_HEAP_OOM) ";

    /** One poll: frames per second (-1 unknown), GPU percent (-1), the busiest thread and the main one in cores (-1). */
    static final class Sample {
        final float fps;
        final int gpu;
        final double cpu, main;

        Sample(float fps, int gpu, double cpu) {
            this(fps, gpu, cpu, -1);
        }

        Sample(float fps, int gpu, double cpu, double main) {
            this.fps = fps;
            this.gpu = gpu;
            this.cpu = cpu;
            this.main = main;
        }
    }

    private final XServerDisplayActivity activity;
    private final Shortcut shortcut;
    private final Runnable exitGame;
    private final AgvnLoadProbe probe = new AgvnLoadProbe(AgvnLoadProbe.Threads.WINE);
    private final AgvnMainFirst mainFirst;
    private final ArrayDeque<Sample> samples = new ArrayDeque<>();
    private final AgvnTune tune;
    private ScheduledExecutorService poller;
    private volatile long lastMs;
    private volatile boolean asked;
    private static volatile double minuteFps = -1;

    /** {@code exitGame}: closes the game, for "Mở lại game ngay" after a fix. */
    public AgvnSlowWatch(XServerDisplayActivity activity, Shortcut shortcut, Runnable exitGame) {
        this.activity = activity;
        this.shortcut = shortcut;
        this.exitGame = exitGame;
        mainFirst = new AgvnMainFirst(shortcut);
        tune = new AgvnTune(activity, shortcut, exitGame);
    }

    public synchronized void start() {
        if (poller != null || shortcut == null) return;
        AgvnSessionTrack.takeFrames(); // frames drawn while paused are not this minute's
        samples.clear();
        minuteFps = -1;
        lastMs = SystemClock.uptimeMillis();
        poller = Executors.newSingleThreadScheduledExecutor();
        poller.scheduleWithFixedDelay(this::poll, POLL_S, POLL_S, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        if (poller != null) {
            poller.shutdownNow();
            AgvnSessionLog.keepWineTailNow(); // the player leaves the app (and may swipe it away): Wine's lines kept
        }
        poller = null;
    }

    /** The game ends: no more polls, and its last minute goes to the session events, unless it was paused since. */
    public synchronized void finish() {
        boolean polling = poller != null;
        stop();
        if (!polling || SystemClock.uptimeMillis() - lastMs > 3 * POLL_S * 1000) return;
        AgvnFrozenRest.ended(new ArrayList<>(samples)); // for "Tự sửa lỗi": did a game that froze wait or work?
        mainFirst.ended();
        String last = lastMinute(new ArrayList<>(samples));
        if (last != null) AgvnSessionLog.event(last);
        int tilerOoms = AgvnWineTail.get().tilerOoms();
        if (tilerOoms > 0) AgvnSessionLog.event(TILER_EVENT + tilerOoms + " lần cả phiên");
    }

    private void poll() {
        try {
            long now = SystemClock.uptimeMillis();
            float fps = AgvnSessionTrack.unseen() ? -1 : AgvnSessionTrack.takeFrames() * 1000f / Math.max(1, now - lastMs);
            lastMs = now;
            List<Sample> window;
            synchronized (this) {
                samples.addLast(new Sample(fps, probe.gpuPercent(now), probe.busiestThread(now), probe.mainThread()));
                mainFirst.sampled(probe.game(), samples.getLast()); // the strong cores for its main thread, when switched on
                AgvnStallCause.game = probe.game(); // whose work a pause between frames is measured by
                AgvnWineGone.seen(probe.processes(), now); // which of Wine's processes went
                AgvnFileLoad.sample(now); // files opened, for a game black at its end (AgvnDoctor)
                AgvnStillLoading.read(probe.readMb()); // and data read
                AgvnSessionLog.keepWineTail(now); // Wine's last lines, also for a game the player swipes away
                while (samples.size() > WINDOW) samples.removeFirst();
                window = new ArrayList<>(samples);
            }
            minuteFps = median(window, 'f');
            if (!asked && AgvnWineTail.get().tilerOoms() >= AgvnEvidence.TILER_OOM_MANY) {
                asked = true; // a GPU short of tiler memory stalls the game: asked at once, RAM saved from next start
                AgvnSessionLog.event(TILER_EVENT + AgvnWineTail.get().tilerOoms() + " lần");
                AgvnMemorySaver.markRamShort(shortcut, TILER_PROBLEM + ": GPU hết bộ nhớ dựng hình "
                        + AgvnWineTail.get().tilerOoms() + " lần");
                AgvnSlowBar.ask(activity, shortcut, TILER_PROBLEM, params(window), exitGame);
                return;
            }
            if (AgvnSessionTrack.seconds(System.currentTimeMillis()) < AgvnEvidence.GOOD_AFTER_S) AgvnDx12.look(); // a game may load it after its splash
            AgvnBox64Spin.sampled(shortcut, window); // for the black-screen bar
            AgvnStartHang.sampled(activity, shortcut, window.get(window.size() - 1)); // a start that stands still
            AgvnGoodParts.polled(activity, shortcut); // or one that shows its picture
            boolean warm = AgvnSessionTrack.started() && AgvnSessionTrack.seconds(System.currentTimeMillis()) >= WARMUP_S;
            XServerRendererView view = activity.getXServerView();
            int fpsCap = view != null ? view.getFpsLimit() : 0;
            if (tune.sample(window, warm, fpsCap) || asked || !warm) return; // a change on trial is measured, not asked about
            String id = verdict(window, fpsCap, SLOW_FPS);
            if (id == null) return;
            asked = true;
            Map<String, String> params = params(window);
            AgvnSessionLog.event("Game chậm (" + id + "): " + params);
            AgvnSlowBar.ask(activity, shortcut, id, params, exitGame);
        } catch (RuntimeException e) {
            Log.w(TAG, "slow watch sample failed", e);
        }
    }

    /**
     * "slow-gpu", "slow-cpu", "slow" or null for the last {@link #WINDOW} polls: under {@code slowFps} steadily, a GPU
     * from {@link #GPU_BUSY}% or a thread from {@link #CPU_BUSY} of a core. Without an FPS reading in half of them (Ren'Py
     * has one only while something moves), only a thread busy all the time ({@link #CPU_BUSY_ALONE}) counts. A game that keeps a round
     * frame rate by itself ({@link #ownPace}) is not slow, unless the app knows a faster one of its own. Pure Java.
     */
    static String verdict(List<Sample> window, int fpsCap, float slowFps) {
        if (window.size() < WINDOW) return null;
        double fps = median(window, 'f'), gpu = median(window, 'g'), cpu = median(window, 'c');
        int known = 0;
        for (Sample s : window) if (s.fps >= 0) known++;
        if (known < WINDOW / 2) return cpu >= CPU_BUSY_ALONE ? "slow-cpu" : null;
        for (Sample s : window) if (s.fps >= 0 && s.fps < STILL_FPS) return null; // a still screen at times
        if (fps >= slowFps || (fpsCap > 0 && fps >= fpsCap - 2)) return null;
        if (gpu >= GPU_BUSY) return "slow-gpu";
        if (cpu >= CPU_BUSY) return "slow-cpu";
        if (gpu >= 0) return null; // the GPU says it is not busy: the game holds its own pace
        if (slowFps <= SLOW_FPS && ownPace(window, cpu)) return null;
        return cpu >= 0 ? "slow" : "slow-unknown"; // "slow": the CPU is not busy, so most likely the GPU is
    }

    /**
     * True when nearly every poll (3 may differ: a scene that loads) found the same round frame rate while the busiest
     * thread had half its time free: a game that cannot keep up wavers. A game that draws 20 frames a second by its own
     * clock (19.97 for a minute, its busiest thread at 17% of a core, a phone that tells nothing of its GPU) was called
     * slow, "so most likely the GPU is" busy (17/12/2026).
     */
    private static boolean ownPace(List<Sample> window, double cpu) {
        if (cpu < 0 || cpu >= CPU_FREE) return false;
        for (double pace : OWN_FPS) {
            int kept = 0;
            for (Sample s : window) if (Math.abs(s.fps - pace) <= OWN_FPS_SPREAD) kept++;
            if (kept >= window.size() - 3) return true;
        }
        return false;
    }

    /** The running game's frame rate over its last minute (median), -1 when not known ({@link AgvnHeatFps}). */
    static double minuteFps() {
        return minuteFps;
    }

    /** Median FPS ('f'), GPU ('g') or CPU ('c') of the known values; -1 when none is known. */
    static double median(List<Sample> window, char what) {
        List<Double> values = new ArrayList<>();
        for (Sample s : window) {
            double v = what == 'f' ? s.fps : what == 'g' ? s.gpu : s.cpu;
            if (v >= 0) values.add(v);
        }
        if (values.isEmpty()) return -1;
        Collections.sort(values);
        return values.get(values.size() / 2);
    }

    /**
     * The polls of {@code window} for the session events, oldest first: frames per second, the busiest thread (percent
     * of a core) and the GPU (percent, where the phone tells), and how long the game drew nothing at the end. A game
     * the player called frozen then shows whether it still drew (a scene that does not go on, input it waits for),
     * worked without drawing (loading, a loop) or did nothing (waiting). Isekai NTR Inn and Rina "froze" with no line in
     * any log (07/10/2026). Null for no poll.
     */
    static String lastMinute(List<Sample> window) {
        if (window.isEmpty()) return null;
        StringBuilder fps = new StringBuilder(), cpu = new StringBuilder(), gpu = new StringBuilder();
        boolean cpuKnown = false, gpuKnown = false;
        int still = 0;
        for (Sample s : window) {
            fps.append(' ').append(s.fps < 0 ? "?" : String.valueOf(Math.round(s.fps)));
            cpu.append(' ').append(s.cpu < 0 ? "?" : String.valueOf(Math.round(s.cpu * 100)));
            gpu.append(' ').append(s.gpu < 0 ? "?" : String.valueOf(s.gpu));
            cpuKnown |= s.cpu >= 0;
            gpuKnown |= s.gpu >= 0;
            still = s.fps >= 0 && s.fps < 1 ? still + 1 : 0;
        }
        StringBuilder line = new StringBuilder("Phút cuối của game (mỗi " + POLL_S + " giây): FPS").append(fps);
        if (cpuKnown) line.append("; luồng bận nhất (% một nhân)").append(cpu);
        if (gpuKnown) line.append("; GPU (%)").append(gpu);
        if (still > 0) line.append("; không vẽ khung nào trong ").append(still * POLL_S).append(" giây cuối");
        return line.toString();
    }

    /** The texts' values: fps, speed (" (14 FPS)", empty without one: Ren'Py), gpu (percent), cpu (percent of a core). */
    static Map<String, String> params(List<Sample> window) {
        Map<String, String> params = new LinkedHashMap<>();
        long fps = Math.round(median(window, 'f'));
        params.put("fps", String.valueOf(fps));
        params.put("speed", fps >= 0 ? " (" + fps + " FPS)" : "");
        params.put("gpu", String.valueOf(Math.round(median(window, 'g'))));
        params.put("cpu", String.valueOf(Math.round(median(window, 'c') * 100)));
        return params;
    }
}
