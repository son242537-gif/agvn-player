/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Whose turn it is to hear of a new version without asking. A version may go to a share of the phones first ("share="
 * in agvn-update.txt), and to all of them once nobody has reported a fault (tools/agvn/doi-ti-le.ps1). Each phone draws
 * a number once and compares it with the share by itself: the check sends nothing, as before. "Kiểm tra cập nhật" does
 * not wait for a turn, it shows the newest version at once.
 */
final class AgvnUpdateTurn {
    static final String PREF_DRAW = "agvn_update_draw";

    private AgvnUpdateTurn() {}

    /** What a check the player did not ask for finds: {@link AgvnUpdater#fetch}, null too before this phone's turn. */
    static AgvnUpdateInfo fetch(Context ctx) throws IOException {
        AgvnUpdateInfo info = AgvnUpdater.fetch(ctx);
        return info != null && hasCome(PreferenceManager.getDefaultSharedPreferences(ctx), info,
                AgvnUpdater.installedName(ctx)) ? info : null;
    }

    /** {@code installedName}: the version on this phone; a bad one does not wait to be replaced. */
    static synchronized boolean hasCome(SharedPreferences prefs, AgvnUpdateInfo info, String installedName) {
        if (info.isBad(installedName)) return true;
        if (prefs.getBoolean(AgvnUpdateDialogs.PREF_BETA, false)) return true; // asked for new versions early
        if (prefs.getInt(AgvnUpdateBadge.PREF_FOUND_CODE, 0) == info.versionCode) return true; // seen already
        int draw = prefs.getInt(PREF_DRAW, -1);
        if (draw < 0) {
            draw = ThreadLocalRandom.current().nextInt(100);
            prefs.edit().putInt(PREF_DRAW, draw).apply();
        }
        return info.isTurnOf(draw);
    }
}
