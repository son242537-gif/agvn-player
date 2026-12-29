/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;

/**
 * Light or dark for every screen of the app, from the theme picked in "Cài đặt". The app kept that in two places: the
 * library and the settings read the theme, dialogs and older screens "dark_mode", which nothing ever changed, so "Trắng"
 * had dark dialogs. Both are written here only. The dialogs over a game stay dark, as the game's screen is.
 *
 * Set at the start of the process: AppCompat makes every open screen anew when it changes, so a game started by its
 * home-screen icon on a phone in light mode was closed when the library opened.
 */
public final class AgvnNight {
    /** "Theo máy": white while the phone is in light mode, else black. */
    public static final String PHONE = "system";
    private static final String THEME = "winlator_ui_theme", WHITE = "white", BLACK = "black", DARK = "dark_mode";

    private AgvnNight() {}

    /** The theme to show for the one picked. */
    static String shown(String picked, boolean phoneLight) {
        return PHONE.equals(picked) ? phoneLight ? WHITE : BLACK : picked;
    }

    static int mode(String picked) {
        return PHONE.equals(picked) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                : WHITE.equals(picked) ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES;
    }

    /** The phone's own light mode, whatever the app is set to. */
    public static boolean phoneLight() {
        int night = Resources.getSystem().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_NO;
    }

    public static String picked(Context context) {
        return prefs(context).getString(THEME, BLACK);
    }

    /** The id of the theme on screen: never {@link #PHONE}. */
    public static String theme(Context context) {
        return shown(picked(context), phoneLight());
    }

    /** The player picked a theme. */
    public static void pick(Context context, String theme) {
        prefs(context).edit().putString(THEME, theme).apply();
        apply(context);
    }

    /** Before the first screen, and as often as wanted: nothing happens while the player's choice is the same. */
    public static void apply(Context context) {
        SharedPreferences prefs = prefs(context);
        boolean dark = !WHITE.equals(theme(context));
        if (!prefs.contains(DARK) || prefs.getBoolean(DARK, true) != dark) prefs.edit().putBoolean(DARK, dark).apply();
        AppCompatDelegate.setDefaultNightMode(mode(picked(context)));
    }

    /** For a screen that is not over a game, before its content: its dialogs and menus take the white theme too. */
    public static void start(Activity screen) {
        if (WHITE.equals(theme(screen))) screen.getTheme().applyStyle(R.style.AgvnLight, true);
    }

    /** Whether {@code context} is a screen (or a dialog of one) that took the white theme. */
    public static boolean isLight(Context context) {
        TypedValue value = new TypedValue();
        return context.getTheme().resolveAttribute(androidx.appcompat.R.attr.isLightTheme, value, true) && value.data != 0;
    }

    /** {@code context} for an older layout drawn for dark only. */
    public static Context dark(Context context) {
        return isLight(context) ? new ContextThemeWrapper(context, R.style.AppTheme_Dark) : context;
    }

    private static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }
}
