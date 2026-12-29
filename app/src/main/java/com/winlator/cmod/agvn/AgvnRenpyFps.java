/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;

/**
 * Frames a second of a Ren'Py game while something moves on its screen, for the HUD and the slow-game check
 * ({@link AgvnLightSlow}). app/src/main/renpy/agvn_mobile.py measures it and calls {@link #said} by name every 2 s,
 * on Ren'Py's thread; a picture that stands still, a movie or a scene that loads says nothing.
 */
public final class AgvnRenpyFps {
    static final long KEPT_MS = 5000;
    private static volatile int rate = -1;
    private static volatile long since;

    private AgvnRenpyFps() {}

    public static void said(int fps) {
        since = SystemClock.uptimeMillis();
        rate = fps;
    }

    /** What the game said in the last {@value #KEPT_MS} ms, or -1. */
    static int now() {
        return SystemClock.uptimeMillis() - since <= KEPT_MS ? rate : -1;
    }
}
