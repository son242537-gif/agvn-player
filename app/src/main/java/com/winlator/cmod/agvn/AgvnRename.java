/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contentdialog.ContentDialog;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/**
 * "Đổi tên", from a game's menu and its settings. A game is called what its card's file is, and much of it is kept under
 * that name: how long it was played, the picture the player picked, its profile, the state of "Tự sửa lỗi", its save
 * copies, its logs; and its icon on the home screen starts that file. Only the file was renamed: all that was lost, and
 * a name another game had was refused without a word.
 */
public final class AgvnRename {
    private static final String TAG = "AGVN";
    /** As in a profile ({@link AgvnProfileValidator}): a file's name has room for 255 bytes, and some letters take 3. */
    private static final int LONGEST = 80;

    private AgvnRename() {}

    /** Asks for another name of {@code s}; {@code done} gets the renamed game. */
    public static void ask(Activity a, Shortcut s, Callback<Shortcut> done) {
        ContentDialog.prompt(a, R.string.agvn_ui_app_rename, s.name, typed -> start(a, s, typed, done));
    }

    /**
     * {@code s} is called {@code typed} from now on, and {@code done} gets it. Its own name, or none, changes nothing;
     * the player is told when another game has the name, or it cannot be written.
     */
    public static void start(Activity a, Shortcut s, String typed, Callback<Shortcut> done) {
        String name = name(s.name, typed);
        if (name == null) return;
        new Thread(() -> {
            Shortcut renamed = null;
            int why = R.string.agvn_nc_lib_rename_failed;
            try {
                if (taken(s.name, name, AgvnCardFiles.names(AgvnDuplicate.desktops(a)))) why = R.string.agvn_nc_lib_rename_taken;
                else renamed = rename(a, s, name);
            } catch (RuntimeException e) {
                Log.w(TAG, "game not renamed: " + s.file, e);
            }
            Shortcut now = renamed;
            String said = now == null ? a.getString(why, name, s.name) : null;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (now != null) done.call(now);
                else AgvnChangeEnvironment.message(a, said);
            });
        }, "AgvnRename").start();
    }

    /** What the game {@code old} is called after {@code typed}, as its files can be; null when it keeps its name. */
    static String name(String old, String typed) {
        if (old.equals(typed)) return null; // left as it is, also one with a character that is not put into a name here
        String name = AgvnProfile.cleanName(typed).replaceAll("\\p{Cntrl}+", " ");
        if (name.length() > LONGEST) name = name.substring(0, LONGEST).trim();
        return name.matches("[. ]*") || name.equals(old) ? null : name; // ".." would be a folder
    }

    /** True when another card, in any environment, has the name: the pictures and the save copies would be of both. */
    static boolean taken(String old, String name, Set<String> cards) {
        return !name.equalsIgnoreCase(old) && cards.contains(name.toLowerCase(Locale.ROOT));
    }

    /** The game under its new name, with all that is kept under the old one; null, and all as it was, when the card stays. */
    private static Shortcut rename(Context ctx, Shortcut s, String name) {
        if (!s.file.isFile()) return null;
        AgvnShortcutReload.of(s).saveData(); // so the card's file holds all of it
        File card = AgvnCardFiles.rename(s.file, name, s.container.id), root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        if (card == null) return null;
        // a card of the old name in another environment, copied before copies got names of their own, keeps its things
        boolean both = AgvnCardFiles.names(AgvnDuplicate.desktops(ctx)).contains(s.name.toLowerCase(Locale.ROOT));
        AgvnNamedFiles.carry(root, s.name, name, both);
        AgvnNamedFiles.folder(new File(AgvnSessionLog.root(), AgvnLogFolders.safeName(s.name)),
                new File(AgvnSessionLog.root(), AgvnLogFolders.safeName(name)), both);
        AgvnGoodConfig.renamed(ctx, s.container, s.file.getName(), card.getName());
        AgvnStartTimes.remember(ctx, card.getPath(), AgvnStartTimes.last(ctx, s.file.getPath()));
        played(ctx, s.name, name, both);
        Shortcut now = new Shortcut(s.container, card);
        AgvnNamedFiles.folder(GameSaveManager.getGameDir(s), GameSaveManager.getGameDir(now), both);
        File profile = AgvnNamedFiles.profile(root, name);
        if (!now.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH).isEmpty() && profile.isFile()) {
            now.putExtra(AgvnGameImporter.EXTRA_PROFILE_PATH, profile.getAbsolutePath());
            now.saveData();
        }
        icon(ctx, now);
        return now;
    }

    /** How long and how often it was played, as XServerDisplayActivity counts it and Big Picture shows it. */
    private static void played(Context ctx, String from, String to, boolean both) {
        SharedPreferences played = ctx.getSharedPreferences("playtime_stats", Context.MODE_PRIVATE);
        SharedPreferences.Editor edit = played.edit().putLong(to + "_playtime", played.getLong(from + "_playtime", 0))
                .putInt(to + "_play_count", played.getInt(from + "_play_count", 0));
        if (!both) edit.remove(from + "_playtime").remove(from + "_play_count");
        edit.apply();
    }

    /** The game's icon on the home screen, if it has one, keeps its picture, shows the new name and starts the new file. */
    private static void icon(Context ctx, Shortcut now) {
        String id = now.getExtra("uuid");
        ShortcutManager icons = ctx.getSystemService(ShortcutManager.class);
        if (id.isEmpty() || icons == null) return;
        Intent start = new Intent(ctx, XServerDisplayActivity.class).setAction(Intent.ACTION_VIEW)
                .putExtra("container_id", now.container.id).putExtra("shortcut_path", now.file.getPath());
        try {
            icons.updateShortcuts(Collections.singletonList(new ShortcutInfo.Builder(ctx, id)
                    .setShortLabel(now.name).setLongLabel(now.name).setIntent(start).build()));
        } catch (RuntimeException e) {
            Log.w(TAG, "home-screen icon not renamed", e);
        }
    }
}
