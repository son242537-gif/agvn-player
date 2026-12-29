/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What the running Windows game did, for {@link AgvnDoctor} when it ends and {@link AgvnSlowWatch} while it runs:
 * <ul>
 *   <li>whether it showed itself: a window of its own ({@link AgvnOwnWindow}) of at least a quarter of the screen drew,
 *   or it presented frames, {@link #STARTED_UPDATES} in all. An error box ("The current resolution is too low...") is
 *   smaller, so a game that only showed one never started;</li>
 *   <li>who ended it: Wine by itself (the game closed, crashed or showed its error and quit), or the player;</li>
 *   <li>how many frames it showed and when it last showed one (drawn or presented, Vulkan and OpenGL included),
 *   and how often the player pressed something since: a game that shows nothing while the player keeps pressing has
 *   frozen;</li>
 *   <li>when free RAM last fell under the RAM bar's level ({@link AgvnMemoryWatch}): a game that ends just after it
 *   most likely ran out of memory, since Android or the kernel ends it without a word in any log;</li>
 *   <li>how much memory the app and the game took lately, and how much the game read: one that still takes in data is
 *   loading ({@link AgvnStillLoading});</li>
 *   <li>a crash the game's engine caught itself, as Unity does ({@link AgvnUnityCrashWatch}): Wine goes on, the game
 *   does not.</li>
 * </ul>
 * One game at a time, as XServerDisplayActivity runs one. Pure Java (JVM-testable).
 */
public final class AgvnSessionTrack {
    static final int STARTED_UPDATES = 20;
    /** A smaller window of the game's that drew this often is the game itself: an error box draws a few times. */
    static final int SMALL_UPDATES = 100;
    /** Frames that follow this long without one begin a new stretch: a game that loaded, then came up. */
    static final long STRETCH_GAP_MS = 10_000;
    static final double BIG_AREA = 0.25;
    private static final AtomicInteger frames = new AtomicInteger();
    private static final AtomicInteger smallUpdates = new AtomicInteger();
    private static volatile long startMs;
    private static volatile Map<String, String> settings = Collections.emptyMap();
    private static volatile String engineCrash;
    private static volatile boolean bigSeen, desktopSeen, wineEnded, playerQuit, exiting, unseen;
    private static volatile long firstFrameMs, stretchMs, lastFrameMs, endMs, stoppedAtStartNs;
    private static final AtomicInteger pressesSinceFrame = new AtomicInteger(), framesSeen = new AtomicInteger();
    private static final AtomicInteger pressesInStretch = new AtomicInteger(), presses = new AtomicInteger();
    private static long lowRamAtMs, lowRamFreeMb = -1;
    /** The RAM bar's level, and the level under which free RAM is all but gone ({@link AgvnMemoryRules#floorMb}). */
    private static long lowRamLevelMb, lowRamFloorMb;
    /** Samples kept: a minute of them. */
    private static final int KEPT = 12;
    /** {time, MB}: what the app and the game take (RSS and DMA-BUF), and what the game has read so far. */
    private static final ArrayDeque<long[]> used = new ArrayDeque<>(), read = new ArrayDeque<>();

    private AgvnSessionTrack() {}

    /** A new game starts (AgvnSessionLog.start) with {@code ranWith}: its settings as it starts (AgvnGoodConfig). */
    static synchronized void start(long nowMs, Map<String, String> ranWith) {
        start(nowMs);
        settings = Collections.unmodifiableMap(ranWith);
    }

    static synchronized void start(long nowMs) {
        startMs = nowMs;
        settings = Collections.emptyMap();
        frames.set(0);
        smallUpdates.set(0);
        bigSeen = desktopSeen = wineEnded = playerQuit = exiting = unseen = false;
        firstFrameMs = stretchMs = lastFrameMs = endMs = 0;
        pressesSinceFrame.set(0);
        pressesInStretch.set(0);
        framesSeen.set(0);
        lowRamAtMs = 0;
        lowRamFreeMb = -1;
        used.clear();
        read.clear();
        engineCrash = null;
        AgvnOwnWindow.reset();
        AgvnBox64Spin.reset();
        AgvnStartHang.reset();
        AgvnGameEnd.reset();
        AgvnMovieEnd.reset();
        AgvnUnrealBox.reset();
        AgvnFrozenRest.reset();
        AgvnClosing.reset();
        AgvnWineGone.reset();
        AgvnDx12.reset();
        AgvnRamLimit.gameStarts();
        AgvnGamePause.reset(System.nanoTime());
        stoppedAtStartNs = AgvnGamePause.pausedNs(System.nanoTime());
    }

    /** True when the app stopped this game's processes for a while (the player left the app, or ⏸). */
    static boolean stopped(long nowNs) {
        return AgvnGamePause.pausedNs(nowNs) > stoppedAtStartNs;
    }

    /**
     * This game's frames go past the app: with DisplayX and "Bỏ qua X11" a Vulkan layer in the game puts them on the
     * screen (GuestProgramLauncherComponent). Whether it shows a picture, froze or is slow is then not known, and nothing
     * is said of it: a game that ran well was told to be black, or to have frozen.
     */
    static void framesUnseen() {
        unseen = true;
    }

    static boolean unseen() {
        return unseen;
    }

    /** Wine's desktop drew: Windows is up, if not the game. */
    static boolean desktopSeen() {
        return desktopSeen;
    }

    /** When this game first showed a frame (wall clock), 0 before that. */
    static long firstFrameMs() {
        return firstFrameMs;
    }

    /** A window drew, the game's when {@code own} ({@link AgvnOwnWindow}): X server thread, every frame, so kept cheap. */
    static void onWindowUpdate(int width, int height, int screenWidth, int screenHeight, boolean own) {
        if (!own) return;
        if (!big(width, height, screenWidth, screenHeight) && smallUpdates.incrementAndGet() < SMALL_UPDATES) return;
        bigSeen = true;
        frames.incrementAndGet();
        onFrame();
    }

    /**
     * Wine's desktop drew, as it does while Wine starts. No frame of the game's, but the app sees what is drawn, so a
     * game that shows nothing can be judged ({@link #judged}). It stays in the FPS: {@link AgvnFrozenRest} leaves out
     * the poll it drew in, in which Wine and the game started.
     */
    static void onDesktopUpdate() {
        desktopSeen = true;
        frames.incrementAndGet();
    }

    /**
     * The game presented a frame (AgvnInputHold.onGameFrame): Vulkan and OpenGL frames never reach its window's
     * content, so they count here for the FPS ({@link #takeFrames}). Kept cheap.
     */
    static void onPresent() {
        AgvnOwnWindow.presented();
        bigSeen = true;
        frames.incrementAndGet();
        onFrame();
    }

    /** The game showed a frame: drawn into its window, or presented ({@link #onPresent}). Kept cheap. */
    static void onFrame() {
        onFrame(System.currentTimeMillis());
    }

    static void onFrame(long nowMs) {
        if (firstFrameMs == 0) firstFrameMs = nowMs;
        if (nowMs - (lastFrameMs != 0 ? lastFrameMs : startMs) >= STRETCH_GAP_MS) { // before the first: since Wine's start
            stretchMs = nowMs;
            pressesInStretch.set(0);
        }
        lastFrameMs = nowMs;
        if (pressesSinceFrame.get() != 0) pressesSinceFrame.set(0);
        if (framesSeen.get() < STARTED_UPDATES) framesSeen.incrementAndGet();
    }

    /** The player pressed a key, a mouse button or the screen (AgvnInputHold.pressing). */
    static void onPress() {
        AgvnOwnWindow.pressed();
        pressesSinceFrame.incrementAndGet();
        pressesInStretch.incrementAndGet();
        presses.incrementAndGet();
    }

    static boolean big(int width, int height, int screenWidth, int screenHeight) {
        return screenWidth > 0 && screenHeight > 0 && (double) width * height >= BIG_AREA * screenWidth * screenHeight;
    }

    /** Wine's process ended (its termination callback). Before the player's exit, the game ended by itself. */
    public static void wineEnded() {
        if (!exiting) wineEnded = true;
        noteEnd(System.currentTimeMillis());
    }

    /** The game is being closed: by the player when Wine had not ended first. */
    public static synchronized void exitStarted() {
        if (exiting) return;
        exiting = true;
        playerQuit = !wineEnded;
        noteEnd(System.currentTimeMillis());
    }

    /** The session event for Wine's end with {@code status}: 137 is SIGKILL, the app's own when the player quit. */
    public static String wineEndText(int status) {
        return wineEndText(status, exiting);
    }

    static String wineEndText(int status, boolean exiting) {
        String text = "Wine kết thúc, mã thoát " + status;
        if (status != 137) return text;
        return text + (exiting ? " (app tắt game vì người chơi thoát)" : " (bị tắt từ bên ngoài: Android hoặc app)");
    }

    /**
     * How the game ended, for the summary: who ended it, after how long, and whether it showed anything. A Ren'Py
     * game whose folder had no lib/ showed nothing for 2.5 min, the player quit, and the summary read "Game kết thúc
     * bình thường (thoát từ menu hoặc game tự đóng)" (03/11/2026). {@code frozenS}: {@link #frozenSecondsAtEnd}.
     */
    static String endText(boolean playerQuit, boolean showed, long frozenS, long seconds) {
        if (!showed) return (playerQuit ? "Người chơi thoát sau " + seconds + " giây; game chưa hiện hình"
                : "Game tự đóng trước khi hiện hình") + " (chưa vẽ khung nào): không phải lần chạy tốt, xem su-kien.txt";
        if (!playerQuit) return "Game tự đóng sau " + seconds + " giây (người chơi thoát từ menu của game, hoặc game tự tắt)";
        if (frozenS >= AgvnEvidence.FROZEN_S)
            return "Người chơi thoát sau " + seconds + " giây; game không vẽ khung nào trong " + frozenS + " giây cuối";
        return "Người chơi thoát game sau " + seconds + " giây";
    }

    /** The game's end: Wine's, or the player's exit, whichever came first. */
    static void noteEnd(long nowMs) {
        if (endMs == 0) endMs = nowMs;
    }

    /** When the game ended ({@link #noteEnd}); 0 before. */
    static long endMs() {
        return endMs;
    }

    /**
     * True when the frames seen can tell what the game showed: Wine's desktop drew, or {@link #STARTED_UPDATES} frames
     * of the game's came. Not when they do not pass through the app ({@link #unseen}), nor when the game drew only small
     * windows, whose few updates are no frames: an error box, a launcher.
     */
    private static boolean judged() {
        return !unseen && (desktopSeen || framesSeen.get() >= STARTED_UPDATES) && (bigSeen || smallUpdates.get() == 0);
    }

    /**
     * Seconds from the game's last frame to its end, from its start when it showed none; -1 before the end, or when it
     * is not {@link #judged}.
     */
    static long frozenSecondsAtEnd() {
        long last = lastFrameMs != 0 ? lastFrameMs : startMs, end = endMs;
        return judged() && end != 0 && end >= last ? (end - last) / 1000 : -1;
    }

    /**
     * Seconds from the game's first frame to its last, judged as {@link #frozenSecondsAtEnd}: a few for a game that
     * showed only its loading screen, then nothing until it ended; 0 for one that showed nothing.
     */
    static long shownSecondsAtEnd() {
        long first = firstFrameMs, last = lastFrameMs, end = endMs;
        return judged() && end != 0 && end >= last ? (last - first) / 1000 : -1;
    }

    /**
     * Seconds from the start of the game's last stretch of frames, one that came after {@link #STRETCH_GAP_MS} without
     * any (its first frames too, that long after Wine's start), to its end; -1 before the end, when it is not
     * {@link #judged}, or when it never paused that long.
     */
    static long lastStretchSecondsAtEnd() {
        long stretch = stretchMs, last = lastFrameMs, end = endMs;
        return judged() && end >= last && stretch != 0 ? (end - stretch) / 1000 : -1;
    }

    /** Presses since the game's last stretch of frames began. */
    static int pressesInLastStretch() {
        return pressesInStretch.get();
    }

    /**
     * Milliseconds from the game's last frame (drawn or presented) to {@code nowMs}; Long.MAX_VALUE before one. 0, as for a
     * game that draws, when its frames are {@link #unseen}.
     */
    static long msSinceFrame(long nowMs) {
        long last = unseen ? nowMs : lastFrameMs;
        return last == 0 ? Long.MAX_VALUE : Math.max(0, nowMs - last);
    }

    /** Presses since the game's last frame. */
    static int pressesWithoutFrame() {
        return pressesSinceFrame.get();
    }

    /** Presses so far, this game and those before it. */
    static int presses() {
        return presses.get();
    }

    /** A memory sample while the game plays: {@code freeMb} under {@code lowFreeMb}, the RAM bar's level, is kept. */
    static synchronized void memory(long nowMs, long freeMb, long lowFreeMb) {
        lowRamLevelMb = lowFreeMb;
        if (freeMb < 0 || freeMb >= lowFreeMb) return;
        lowRamAtMs = nowMs;
        lowRamFreeMb = freeMb;
    }

    /** The memory watch starts: under {@code floorMb} of free RAM the phone has none left to give. */
    static synchronized void ramFloor(long floorMb) {
        lowRamFloorMb = floorMb;
    }

    static synchronized long lowRamFloorMb() {
        return lowRamFloorMb;
    }

    /** The RAM bar's level (MB), 0 before the first memory sample. */
    static synchronized long lowRamLevelMb() {
        return lowRamLevelMb;
    }

    /** The free RAM (MB) of the last sample under the RAM bar's level, if within {@code withinMs}; else -1. */
    static synchronized long lowRamFreeMb(long nowMs, long withinMs) {
        return lowRamFreeMb >= 0 && nowMs - lowRamAtMs <= withinMs ? lowRamFreeMb : -1;
    }

    /** A memory watch sample: {@code mb} is what the app and the game take (RSS and DMA-BUF). */
    static synchronized void used(long nowMs, long mb) {
        sample(used, nowMs, mb);
    }

    /** A slow watch sample: {@code mb} is what the game's processes have read so far ({@link AgvnLoadProbe#readMb}). */
    static synchronized void read(long nowMs, long mb) {
        sample(read, nowMs, mb);
    }

    /** MB the app and the game grew by over the samples within {@code withinMs} before {@code atMs}; 0 for none. */
    static synchronized long grewMb(long atMs, long withinMs) {
        return grew(used, atMs, withinMs);
    }

    /** MB the game read over the samples within {@code withinMs} before {@code atMs}; 0 when not known. */
    static synchronized long readMb(long atMs, long withinMs) {
        return grew(read, atMs, withinMs);
    }

    private static void sample(ArrayDeque<long[]> samples, long nowMs, long mb) {
        samples.addLast(new long[]{nowMs, mb});
        if (samples.size() > KEPT) samples.removeFirst();
    }

    /** From the least of the samples within {@code withinMs} before {@code atMs} to the last of them. */
    private static long grew(Iterable<long[]> samples, long atMs, long withinMs) {
        long least = Long.MAX_VALUE, last = Long.MAX_VALUE;
        for (long[] s : samples) {
            if (s[0] > atMs || atMs - s[0] > withinMs) continue;
            last = s[1];
            least = Math.min(least, last);
        }
        return last - least;
    }

    /** The game's engine caught a crash and said so in its log ({@link AgvnUnityCrash#describe}'s words). */
    static void engineCrashed(String crash) {
        engineCrash = crash;
    }

    /** The crash the game's engine caught this session, or null. */
    static String engineCrash() {
        return engineCrash;
    }

    /**
     * The game showed {@link #STARTED_UPDATES} frames, drawn into its own window or presented (Vulkan, OpenGL). False when
     * they are {@link #unseen}: not known.
     */
    static boolean started() {
        return !unseen && framesSeen.get() >= STARTED_UPDATES;
    }

    static boolean showedFrames() {
        return started();
    }

    /** A large window of the game's own drew, or it presented a frame. */
    static boolean bigWindowSeen() {
        return bigSeen;
    }

    static boolean endedByGame() {
        return wineEnded;
    }

    static boolean playerQuit() {
        return playerQuit;
    }

    /** The settings the game started with; a fix chosen while it plays changes the next start, not these. */
    static Map<String, String> settings() {
        return settings;
    }

    static long startMs() {
        return startMs;
    }

    /** Seconds from the game's start to {@code nowMs}, or to its end ({@link #noteEnd}): not the app's wait after it. */
    static long seconds(long nowMs) {
        long end = endMs != 0 ? Math.min(endMs, nowMs) : nowMs;
        return startMs > 0 ? Math.max(0, end - startMs) / 1000 : 0;
    }

    /** Frames the game drew into its window or presented since the last call. */
    static int takeFrames() {
        return frames.getAndSet(0);
    }
}
