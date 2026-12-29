/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * How long each step of a Windows game's start takes, in su-kien.txt: the app's own steps in one line once Wine runs,
 * then Wine's and the game's part when the game is up. Only the whole time was known ({@link AgvnStartTimes}), so a
 * log of a slow start did not say what to make faster. A step is what ran since the one before it ended.
 */
public final class AgvnLaunchSteps {
    private static final StringBuilder steps = new StringBuilder();
    private static long beganMs, stepMs, wineMs, windowMs;

    private AgvnLaunchSteps() {}

    /** The game's screen opens (XServerDisplayActivity.onCreate). */
    public static void begin() {
        begin(System.currentTimeMillis());
    }

    static synchronized void begin(long now) {
        steps.setLength(0);
        beganMs = stepMs = now;
        wineMs = windowMs = 0;
    }

    /** {@code step} has just ended. */
    public static void done(String step) {
        done(step, System.currentTimeMillis());
    }

    static synchronized void done(String step, long now) {
        steps.append(step).append(' ').append(now - stepMs).append(" · ");
        stepMs = now;
    }

    /** Wine has been started: the app's part is over. */
    public static void wineRuns() {
        AgvnSessionLog.event(wineRuns(System.currentTimeMillis()));
    }

    static synchronized String wineRuns(long now) {
        done("chạy Wine", now);
        wineMs = now;
        return "Các bước mở game (ms): " + steps + "cộng " + (now - beganMs);
    }

    /** The game's first window drew ({@link AgvnOwnWindow}; X server thread, holding locks: only the time is kept). */
    public static void window() {
        window(System.currentTimeMillis());
    }

    static synchronized void window(long now) {
        windowMs = now;
    }

    /** The game is up ({@link AgvnStartupProgress}). */
    static void up() {
        AgvnSessionLog.event(up(AgvnSessionTrack.firstFrameMs()));
    }

    /** {@code firstFrameMs}: when the game first drew into a large window or presented a frame, 0 when it is not known. */
    static synchronized String up(long firstFrameMs) {
        String parts = parts(firstFrameMs);
        return "Game đã lên, tính từ lúc chạy Wine (ms): " + (parts.isEmpty() ? "không rõ" : parts.substring(3));
    }

    private static String parts(long firstFrameMs) {
        return (windowMs != 0 ? " · cửa sổ đầu tiên " + (windowMs - wineMs) : "")
                + (firstFrameMs != 0 ? " · khung hình đầu tiên " + (firstFrameMs - wineMs) : "");
    }

    /** How far the start came, for the line of a game that failed ({@link AgvnStartStep#note}). */
    static synchronized String reached(long firstFrameMs) {
        if (wineMs == 0) return "chưa chạy tới Wine";
        String parts = parts(firstFrameMs);
        return "app chuẩn bị " + (wineMs - beganMs) + " ms, tính từ lúc chạy Wine (ms): "
                + (parts.isEmpty() ? "chưa có cửa sổ, chưa có khung hình" : parts.substring(3));
    }
}
