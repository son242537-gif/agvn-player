/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;

import androidx.preference.PreferenceManager;

/**
 * Which way up the app's own screens stand (games have theirs). They turn as the phone's own rotation setting says: with
 * "sensor" they turned on a phone whose player had locked it. The direction picked in the library's ⋮ menu goes before
 * that, and is kept: it was forgotten each time the app was opened, so after every Windows game.
 */
public final class AgvnOrientation {
    public static final String AUTO = "auto", VERTICAL = "vertical", HORIZONTAL = "horizontal";
    private static final String MODE = "agvn_orientation", LOCKED = "agvn_orientation_locked";

    private AgvnOrientation() {}

    /** The direction for {@code mode} ("Chế độ dọc", "Chế độ ngang"), or as {@code locked} stood when it was locked. */
    static int request(String mode, String locked) {
        String way = AUTO.equals(mode) ? locked : mode;
        if (VERTICAL.equals(way)) return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        if (HORIZONTAL.equals(way)) return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        return ActivityInfo.SCREEN_ORIENTATION_FULL_USER;
    }

    private static SharedPreferences prefs(Activity a) {
        return PreferenceManager.getDefaultSharedPreferences(a);
    }

    public static String mode(Activity a) {
        return prefs(a).getString(MODE, AUTO);
    }

    public static boolean locked(Activity a) {
        return !prefs(a).getString(LOCKED, "").isEmpty();
    }

    /** For a screen that opens; one {@code overGame} stands as the game does, or the game would turn with it. */
    public static void start(Activity a, boolean overGame) {
        a.setRequestedOrientation(overGame ? ActivityInfo.SCREEN_ORIENTATION_BEHIND
                : request(mode(a), prefs(a).getString(LOCKED, "")));
    }

    /** The player picked {@code mode} and whether the screen is locked as it stands now. */
    public static void choose(Activity a, String mode, boolean locked) {
        boolean wide = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        prefs(a).edit().putString(MODE, mode).putString(LOCKED, !locked ? "" : wide ? HORIZONTAL : VERTICAL).apply();
        // "locked" is also upside down or turned the other way, which only this one keeps
        a.setRequestedOrientation(locked && AUTO.equals(mode) ? ActivityInfo.SCREEN_ORIENTATION_LOCKED : request(mode, ""));
    }
}
