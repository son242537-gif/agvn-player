/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;

import java.io.File;

/**
 * "Chặn mạng của game": a Windows game the player keeps off the network. Off by default, one switch per game
 * (ShortcutEditorV2). Wine starts with libagvnnonetwork.so, which says what is stopped and how (cpp/agvn/no-network.c);
 * two more ways out are closed here: Android looking names up for the game, and web pages opened in the phone's browser.
 * It is no sandbox, and the help text says so.
 */
public final class AgvnNoNetwork {
    /** Shortcut extra, "1": the game has no network. */
    public static final String EXTRA = "agvnNoNetwork";
    static final String LIB = "libagvnnonetwork.so";
    private static volatile String note;

    private AgvnNoNetwork() {}

    /**
     * GuestProgramLauncherComponent, with the game's {@link #EXTRA} (null or "" for none): {@code ldPreload} with the
     * library first, so that no other one's calls stand before its own; {@code env} is what Wine starts with.
     */
    public static String preload(String chosen, String ldPreload, String nativeLibDir, EnvVars env) {
        note = null;
        if (!"1".equals(chosen)) return ldPreload;
        env.put("ANDROID_DNS_MODE", "local"); // bionic asks no name of Android's netd: it would need a socket itself
        env.put("WINE_OPEN_WITH_ANDROID_BROWSER", "0");
        File lib = new File(nativeLibDir, LIB);
        if (!lib.isFile()) {
            note = "Chặn mạng của game: KHÔNG chặn được, thiếu " + LIB;
            return ldPreload;
        }
        note = "Chặn mạng của game (" + LIB + "): game không kết nối ra ngoài máy được";
        return ldPreload.isEmpty() ? lib.getPath() : lib.getPath() + ":" + ldPreload;
    }

    /** The line for the session's events, once; null for a game with network. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
