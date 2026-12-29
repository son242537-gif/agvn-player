/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.winlator.cmod.container.Shortcut;

import java.util.List;
import java.util.Locale;

/**
 * Big Picture: the game it stands at, and two of its lines in a player's words. After a game the screen is often made
 * anew (a game that plays sideways, a Windows game after which the app starts again), and it stood at the first game.
 */
public final class AgvnBigPicture {
    private static final String PREF_GAME = "big_picture_game";

    private AgvnBigPicture() {}

    /** The player chose {@code s}. */
    public static void chosen(Context ctx, Shortcut s) {
        PreferenceManager.getDefaultSharedPreferences(ctx).edit().putString(PREF_GAME, s.file.getPath()).apply();
    }

    /** Where the game chosen last stands in {@code games}, which are not empty; the first when it is gone. */
    public static int place(Context ctx, List<Shortcut> games) {
        return place(PreferenceManager.getDefaultSharedPreferences(ctx).getString(PREF_GAME, null),
                games.stream().map(s -> s.file.getPath()).toArray(String[]::new));
    }

    static int place(String chosen, String... cards) {
        for (int i = 0; i < cards.length; i++) if (cards[i].equals(chosen)) return i;
        return 0;
    }

    /** The game at {@code place} stands in the middle of {@code strip}, and a gamepad goes on from there. */
    public static void show(RecyclerView strip, int place) {
        if (place == 0) return;
        strip.scrollToPosition(place);
        strip.post(() -> {
            LinearLayoutManager row = (LinearLayoutManager) strip.getLayoutManager();
            android.view.View game = row == null ? null : row.findViewByPosition(place);
            if (game == null) return;
            strip.scrollBy((game.getLeft() + game.getRight() - strip.getWidth()) / 2, 0);
            if (!strip.isInTouchMode()) game.requestFocus();
        });
    }

    /** The version of the game's graphics driver alone, from the text that holds all its settings; "" when none is set. */
    public static String driverVersion(Shortcut s) {
        return driverVersion(AgvnFixes.driverConfig(s));
    }

    static String driverVersion(String config) {
        return AgvnFixEdits.configValue(config, "version", ';');
    }

    /** "Tổng 3 giờ 20 phút", as a card of the library says it; "" for less than a minute. */
    public static String played(Context ctx, long time) {
        String total = AgvnCardText.total(ctx, time);
        return total.isEmpty() ? "" : total.substring(0, 1).toUpperCase(Locale.getDefault()) + total.substring(1);
    }
}
