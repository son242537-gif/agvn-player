/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * A newer profile for a game that is in the library already. The list of game profiles ({@link AgvnProfileCatalog}) was
 * read only when a game was added, so a profile found or corrected later reached nobody who had the game. Once a newer
 * list is there (the player's "Kiểm tra cập nhật", or a new version of the app) the games it has another profile for are
 * asked about, all in one question. "Cập nhật" keeps what the player set and can be undone ({@link AgvnProfileSwitch}),
 * at once or later from "Tự sửa lỗi" ({@link #fix}); "Giữ như cũ" is for that profile, which is not asked about again.
 */
public final class AgvnProfileUpdate {
    static final String FIX = "undo-profile";
    /** The version of the list the library was last asked about. */
    private static final String PREF = "agvn_profile_update_list";
    private static boolean asking;

    private AgvnProfileUpdate() {}

    /** Asks when the list is newer than the one last asked about; off the UI thread until there is something to ask. */
    public static void look(Activity activity) {
        if (!(activity instanceof MainActivity) || activity.getIntent().getBooleanExtra("edit_input_controls", false)) return;
        MainActivity a = (MainActivity) activity;
        AgvnImportDialog.IO.execute(() -> {
            try {
                AgvnProfileCatalog list = AgvnProfileCatalog.get(a);
                if (prefs(a).getInt(PREF, 0) == list.version || AgvnDoctor.hasPending(a)) return; // a game's problem first
                Map<Shortcut, AgvnProfile> games = new LinkedHashMap<>();
                for (Shortcut s : new ContainerManager(a).loadShortcuts()) {
                    AgvnProfile newer = newer(s, list, AgvnGoodConfig.load(a, s).getProperty(AgvnProfileSwitch.ASKED));
                    if (newer != null) games.put(s, newer);
                }
                if (games.isEmpty()) prefs(a).edit().putInt(PREF, list.version).apply();
                else a.runOnUiThread(() -> ask(a, games, list.version));
            } catch (RuntimeException e) {
                Log.w("AGVN", "library not looked at for newer profiles", e);
            }
        });
    }

    private static AgvnProfile newer(Shortcut s, AgvnProfileCatalog list, String asked) {
        String dir = s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
        if (dir.isEmpty() || s.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH).isEmpty()) return null;
        return newer(new File(dir), AgvnQuality.profileOf(s), list, asked);
    }

    /**
     * The list's profile for the game in {@code dir}, null when it is the one the game has ({@code now}), was
     * {@code asked} about already, or the folder brings its own, which goes first.
     */
    static AgvnProfile newer(File dir, AgvnProfile now, AgvnProfileCatalog list, String asked) {
        if (new File(dir, AgvnProfile.FILE_NAME).length() > 0) return null;
        AgvnProfile p = list.find(dir);
        String content = p != null ? AgvnProfileSwitch.content(p) : null;
        return p == null || content.equals(asked) || content.equals(AgvnProfileSwitch.content(now)) ? null : p;
    }

    private static void ask(MainActivity a, Map<Shortcut, AgvnProfile> games, int version) {
        if (asking || a.isFinishing() || !a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) return;
        asking = true;
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_profile_new_title)
                .setMessage(a.getString(R.string.agvn_nc_profile_new, names(games.keySet())))
                .setPositiveButton(R.string.agvn_import_update, (d, w) -> answer(a, games, version, true))
                .setNegativeButton(R.string.agvn_nc_profile_keep, (d, w) -> answer(a, games, version, false))
                .setCancelable(false) // Back or a touch beside it is no answer: the question came again at every return
                .setOnDismissListener(d -> asking = false)
                .show();
    }

    private static void answer(MainActivity a, Map<Shortcut, AgvnProfile> games, int version, boolean update) {
        AgvnImportDialog.IO.execute(() -> {
            if (update) AgvnControls.ensureProfiles(a); // a key layout that came with this version of the app
            for (Map.Entry<Shortcut, AgvnProfile> e : games.entrySet()) {
                Shortcut s = new Shortcut(e.getKey().container, e.getKey().file); // as it is now
                Properties state = AgvnGoodConfig.load(a, s);
                state.setProperty(AgvnProfileSwitch.ASKED, AgvnProfileSwitch.content(e.getValue()));
                if (update) AgvnProfileSwitch.to(s, e.getValue(), state, DeviceTierManager.getRules(a));
                AgvnGoodConfig.save(a, s, state);
            }
            prefs(a).edit().putInt(PREF, version).apply();
            if (update) a.runOnUiThread(() -> updated(a, games.keySet()));
        });
    }

    /** The library reads its games again; false when the app is out of sight, where it does by itself once back. */
    private static boolean reload(MainActivity a) {
        if (a.isFinishing() || a.isDestroyed() || a.getSupportFragmentManager().isStateSaved()) return false;
        a.navigateToMainDestination(R.id.main_menu_shortcuts);
        return true;
    }

    private static void updated(MainActivity a, Collection<Shortcut> games) {
        if (!reload(a)) return;
        new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.agvn_nc_profile_done, names(games), a.getString(R.string.agvn_repair_title)))
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(R.string.agvn_nc_profile_undo, (d, w) -> AgvnImportDialog.IO.execute(() -> {
                    for (Shortcut game : games) {
                        Shortcut s = new Shortcut(game.container, game.file);
                        undo(a, s, AgvnGoodConfig.load(a, s));
                    }
                    a.runOnUiThread(() -> {
                        if (reload(a)) Toast.makeText(a, a.getString(R.string.agvn_nc_profile_undone, names(games)), Toast.LENGTH_LONG).show();
                    });
                }))
                .show();
    }

    private static void undo(Context ctx, Shortcut s, Properties state) {
        AgvnProfileSwitch.back(s, state);
        AgvnGoodConfig.save(ctx, s, state);
    }

    /** "Tự sửa lỗi"'s button to go back, at the library only: a running game would write its settings over it. */
    static AgvnFixes.Fix fix(Activity a, Properties state) {
        return a instanceof MainActivity && AgvnProfileSwitch.canGoBack(state)
                ? new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_undo_profile), null) : null;
    }

    static void applyFix(Activity a, Shortcut s, Properties state) {
        undo(a, s, state);
        Toast.makeText(a, a.getString(R.string.agvn_nc_profile_undone, s.name), Toast.LENGTH_LONG).show();
    }

    private static String names(Collection<Shortcut> games) {
        List<String> names = new ArrayList<>();
        for (Shortcut s : games) names.add(s.name);
        return String.join(", ", names);
    }

    private static SharedPreferences prefs(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx);
    }
}
