/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * Frames a second of a runner that tells each frame it draws: {@link #drew} on its drawing thread, {@link #now} on any
 * other. The figure is the last whole second's; a runner that tells nothing for {@value #STILL_MS} ms draws nothing.
 * Pure Java (JVM-testable).
 */
final class AgvnFrameRate {
    private static final long SECOND_MS = 1000, STILL_MS = 2000;

    private long since = -1;
    private int frames;
    private volatile long told = -1;
    private volatile int rate = -1;

    void drew(long nowMs) {
        if (since < 0 || nowMs - since > STILL_MS) { // the first frame, or the first after a pause
            since = nowMs;
            frames = 0;
            return;
        }
        frames++;
        if (nowMs - since < SECOND_MS) return;
        rate = (int) Math.round(frames * 1000.0 / (nowMs - since));
        told = nowMs;
        since = nowMs;
        frames = 0;
    }

    /** Frames per second; 0 for a picture that stands still, -1 before the first second is over. */
    int now(long nowMs) {
        return told < 0 ? -1 : nowMs - told > STILL_MS ? 0 : rate;
    }
}
