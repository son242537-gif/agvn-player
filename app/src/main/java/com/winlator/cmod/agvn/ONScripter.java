/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.nio.charset.StandardCharsets;

/**
 * What OnscripterYuri's library calls in the app ({@link AgvnOnsActivity}). The library finds this class and its methods
 * by their names, which are its own: scripts/agvn/onscripter builds it with this package's.
 */
final class ONScripter {
    /** Has to come before the engine starts: it calls the methods below without looking whether it has them. */
    native int nativeInitJavaCallbacks();

    /** A movie: MPEG-1 or AVI, which no Android plays. The game goes on after it. */
    @SuppressWarnings("unused")
    public void playVideo(byte[] path) {
        Log.w("AGVN", "NScripter movie skipped: " + new String(path, StandardCharsets.UTF_8));
    }

    /** A file the engine could not open itself: the app has no other way to it. */
    @SuppressWarnings("unused")
    public int getFD(byte[] path, int mode) {
        return -1;
    }

    /** A folder the engine could not make itself. */
    @SuppressWarnings("unused")
    public int mkdir(byte[] path) {
        return -1;
    }
}
