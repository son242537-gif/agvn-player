/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.view.WindowManager;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.ShortcutsFragment;

/**
 * "Riêng tư" in Cài đặt, for a phone other people get to hold. Both are off until the player turns them on: the picture
 * of the app in the list of recent apps, and the games (name and cover) in the menu of the app's icon.
 */
public final class AgvnPrivacy {
    private static final String PREF_RECENTS = "agvn_hide_recents", PREF_ICON_MENU = "agvn_hide_icon_games";

    private AgvnPrivacy() {}

    /** Before Android 13 the picture cannot be left out alone: screenshots and recordings of the app stop working too. */
    public static boolean stopsScreenshots() {
        return Build.VERSION.SDK_INT < 33;
    }

    public static boolean hidesRecents(Context ctx) {
        return is(ctx, PREF_RECENTS);
    }

    public static void hideRecents(Activity a, boolean hide) {
        set(a, PREF_RECENTS, hide);
        apply(a);
    }

    /** Each screen of the app as it comes in front, a game's too ({@link AgvnScreens}). */
    static void apply(Activity a) {
        boolean hide = hidesRecents(a);
        int secure = WindowManager.LayoutParams.FLAG_SECURE;
        if (!stopsScreenshots()) a.setRecentsScreenshotEnabled(!hide);
        else if (hide != ((a.getWindow().getAttributes().flags & secure) != 0)) a.getWindow().setFlags(hide ? secure : 0, secure);
    }

    /** The icons the player put on the home screen are not meant: those stay. */
    public static boolean hidesIconGames(Context ctx) {
        return is(ctx, PREF_ICON_MENU);
    }

    /** Shown again, they come back as the library opens. */
    public static void hideIconGames(Context ctx, boolean hide) {
        set(ctx, PREF_ICON_MENU, hide);
        if (hide) ShortcutsFragment.clearIconMenu(ctx);
    }

    static boolean is(Context ctx, String pref) {
        return PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean(pref, false);
    }

    static void set(Context ctx, String pref, boolean on) {
        PreferenceManager.getDefaultSharedPreferences(ctx).edit().putBoolean(pref, on).apply();
    }
}
