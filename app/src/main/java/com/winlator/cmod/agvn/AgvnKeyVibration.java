/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import androidx.preference.PreferenceManager;

/**
 * "Rung khi chạm màn hình": one switch for the on-screen keys of every game. A Windows game's menu keeps it in the
 * app's settings. A "Chạy nhẹ" game only reads it there: it has a process of its own, and one that writes that file
 * writes back all it read at its start. What is set in its menu stays in {@link AgvnLightPrefs}, for the other
 * "Chạy nhẹ" games, until a Windows game starts and takes it over.
 */
final class AgvnKeyVibration {
    private static final String PREF = "touchscreen_haptics_enabled"; // XServerDisplayActivity, InputControlsView

    private AgvnKeyVibration() {}

    /** The switch as a "Chạy nhẹ" game finds it; off until a player turns it on, as in Windows games. */
    static boolean on(Context ctx, AgvnLightPrefs prefs) {
        Boolean set = prefs.vibrates();
        return set != null ? set : PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean(PREF, false);
    }

    /** A Windows game starts, in the app's own process, before it reads the switch. */
    static void toWindows(Context ctx) {
        AgvnLightPrefs prefs = new AgvnLightPrefs(ctx.getFilesDir());
        Boolean set = prefs.vibrates();
        if (set == null) return;
        PreferenceManager.getDefaultSharedPreferences(ctx).edit().putBoolean(PREF, set).apply();
        prefs.setVibrates(null);
    }
}
