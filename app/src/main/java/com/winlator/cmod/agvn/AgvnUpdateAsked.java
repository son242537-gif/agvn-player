/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.SharedPreferences;

/**
 * The version whose download the player asked for and which has not ended yet. Leaving a Windows game ends the app's
 * process and starts it anew (AppUtils.restartApplication), and the download goes with it; so does an app swiped away.
 * With this mark the next library screen goes on with it ({@link AgvnUpdateEnd#onResume}), as the player was told.
 */
final class AgvnUpdateAsked {
    static final String PREF_CODE = "agvn_update_asked_code";

    private AgvnUpdateAsked() {}

    static void begun(SharedPreferences prefs, int versionCode) {
        prefs.edit().putInt(PREF_CODE, versionCode).apply();
    }

    /** Whole, failed or cancelled: the player hears of it, and nothing goes on by itself. */
    static void ended(SharedPreferences prefs) {
        prefs.edit().putInt(PREF_CODE, 0).apply();
    }

    /** Asked while no download runs: one was cut off with the app. */
    static boolean cutOff(SharedPreferences prefs) {
        return prefs.getInt(PREF_CODE, 0) > 0;
    }

    /**
     * True, once, when {@code found}, what a check has just read, is the version that was cut off: one taken back or
     * replaced meanwhile is not downloaded to its end.
     */
    static boolean goesOn(SharedPreferences prefs, AgvnUpdateInfo found) {
        if (!cutOff(prefs)) return false;
        boolean same = found != null && found.versionCode == prefs.getInt(PREF_CODE, 0);
        ended(prefs);
        return same;
    }
}
