/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

/**
 * Light or dark for every screen of the app. Set at the start of its process: AppCompat makes every open screen anew when
 * it changes, so a game started by its home-screen icon on a phone in light mode was closed when the library opened.
 */
public final class AgvnNight {
    private AgvnNight() {}

    /** Before the first screen, and as often as wanted: nothing happens while the player's choice is the same. */
    public static void apply(Context context) {
        AppCompatDelegate.setDefaultNightMode(PreferenceManager.getDefaultSharedPreferences(context).getBoolean("dark_mode", true)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
