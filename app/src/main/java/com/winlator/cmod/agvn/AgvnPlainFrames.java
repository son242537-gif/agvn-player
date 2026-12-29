/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;

import com.winlator.cmod.xserver.ScreenInfo;
import com.winlator.cmod.xserver.Window;

/**
 * The frames of a Windows game that draws without Vulkan and OpenGL (an old 2D game, on Windows' own GDI): the HUD
 * counted those of a window a graphics driver had put its name on, and showed 0 FPS for such a game. Wine sends what
 * changed in a window at once, one picture for each frame, sometimes in pieces. The window that counts is a large one, and
 * stays the same as long as it draws. Called from the X server's threads at each change, so kept cheap.
 */
public final class AgvnPlainFrames {
    /** Pieces that come this close together (ms) are one picture. */
    static final long ONE_PICTURE = 3;
    /** A window that drew nothing for this long (ms) gives way to another one. */
    static final long QUIET = 1000;

    private int window = -1;
    private long counted, drew;

    /** {@code w} changed: true when that is a new frame of the game. */
    public boolean drew(Window w, ScreenInfo screen) {
        return w.attributes.isMapped() && AgvnSessionTrack.big(w.getWidth(), w.getHeight(), screen.width, screen.height)
                && drew(w.id, SystemClock.elapsedRealtime());
    }

    synchronized boolean drew(int id, long nowMs) {
        if (id != window && window != -1 && nowMs - drew < QUIET) return false;
        boolean next = id != window || nowMs - counted >= ONE_PICTURE;
        window = id;
        drew = nowMs;
        if (next) counted = nowMs;
        return next;
    }
}
