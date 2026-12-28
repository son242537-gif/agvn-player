/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.AppUtils;

import java.io.File;

/**
 * Why a Godot game runs on Windows, in the player's words. {@link AgvnGodotLight#fit} tells eight reasons apart, which
 * only logcat had: "Cách chạy" said no more than that the game has no "Chạy nhẹ", the preview of "Thêm game" nothing at
 * all, and a game that had been on "Chạy nhẹ" went to Windows without a word.
 */
final class AgvnGodotReason {
    private AgvnGodotReason() {}

    /** The sentence for {@code fit}; 0 for a game "Chạy nhẹ" runs. */
    static int text(AgvnGodotLight.Fit fit) {
        switch (fit) {
            case NO_PACK: return R.string.agvn_nc_godot_no_data;
            case NOT_GODOT_4: return R.string.agvn_nc_godot_older;
            case NEWER: return R.string.agvn_nc_light_fail_newer;
            case ENCRYPTED: return R.string.agvn_nc_godot_locked;
            case UNKNOWN_SCRIPTS: return R.string.agvn_nc_godot_scripts;
            case EXTENSIONS: return R.string.agvn_nc_light_fail_part;
            case MODULES: return R.string.agvn_nc_godot_animations;
            case CSHARP: return R.string.agvn_nc_godot_language;
            default: return 0;
        }
    }

    /**
     * Adds the reason to {@code box}, which says {@code text}: "Cách chạy" of a game that has only Windows, or the
     * {@code preview} of one that will run there. The game's pack is read off the main thread.
     */
    static void explain(Activity a, GameExeResolver.Engine engine, File exe, AlertDialog box, String text, boolean preview) {
        if (engine != GameExeResolver.Engine.GODOT) return;
        AgvnImportDialog.IO.execute(() -> {
            try {
                int why = text(AgvnGodotLight.fit(AgvnGodotLight.mainPack(exe)));
                if (why == 0) return; // it could run on "Chạy nhẹ": its profile or the player says Windows
                String reason = preview ? "\n" + a.getString(R.string.agvn_nc_godot_on_windows, a.getString(why))
                        : "\n\n" + a.getString(why);
                a.runOnUiThread(() -> {
                    if (box.isShowing()) box.setMessage(text + reason);
                });
            } catch (RuntimeException e) {
                Log.w("AGVN", "Godot game not read", e);
            }
        });
    }

    /**
     * {@code s} starts on Windows because of {@code fit}, though its entry says "Chạy nhẹ" (an update of the game brought
     * what Godot for Android lacks): the entry says Windows from now on and the player is told, once. A start that finds
     * the game fit again puts it back on "Chạy nhẹ" ({@link AgvnHtmlGame#redirect}).
     */
    static void moved(Activity a, Shortcut s, AgvnGodotLight.Fit fit) {
        if (!AgvnHtmlGame.RUNNER_GODOT.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) return;
        s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, null);
        s.saveData();
        AppUtils.showToast(a, a.getString(R.string.agvn_nc_godot_on_windows, a.getString(text(fit))));
    }
}
