/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.Callback;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * "Môi trường chạy" in a game's settings: the game goes to the environment picked, at once and with its saves
 * ({@link AgvnGameMove}). It was copied there and stayed here too: the library showed it twice under one name, and the
 * one in the new environment had none of its saves.
 */
public final class AgvnChangeEnvironment {
    private static final String TAG = "AGVN";
    /** A move to another Wine that was asked for and is not done yet: the environment picked now counts. */
    static final List<String> PENDING =
            Arrays.asList(AgvnGameMove.EXTRA_TO, AgvnWine10Fix.EXTRA_WANTED, AgvnWine11Fix.EXTRA_WANTED);

    private AgvnChangeEnvironment() {}

    /** Moves {@code s} to {@code target}; {@code done} gets the moved game. When it stays, the player is told why. */
    public static void start(Activity a, Shortcut s, Container target, Callback<Shortcut> done) {
        if (installedIn(s, s.container)) {
            message(a, a.getString(R.string.agvn_nc_lib_installed_there, s.container.getName()));
            return;
        }
        if (new File(target.getDesktopDir(), s.file.getName()).exists()) {
            message(a, a.getString(R.string.agvn_nc_lib_move_taken, target.getName(), s.name));
            return;
        }
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_lib_moving).setCancelable(false).show();
        new Thread(() -> {
            boolean left = leavesSaves(s);
            Shortcut moved = move(a, s, target);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                if (moved != null) done.call(moved);
                else message(a, a.getString(R.string.agvn_nc_lib_move_failed));
                if (moved != null && left) message(a, a.getString(R.string.agvn_nc_lib_move_saves_unknown,
                        target.getName(), s.container.getName()));
            });
        }, "AgvnChangeEnvironment").start();
    }

    /** True when {@code s} may have saves where it is that will not go with it: the app does not know its places. */
    private static boolean leavesSaves(Shortcut s) {
        try {
            return AgvnSaveLocations.find(s).isEmpty() && AgvnSaveDialogs.prefsKey(s) == null && AgvnRemoveEnvironment.hasSaves(s);
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static Shortcut move(Activity a, Shortcut s, Container target) {
        try {
            for (String mark : PENDING) s.putExtra(mark, null);
            s.saveData();
            Shortcut moved = AgvnGameMove.move(s, target);
            if (moved != null) AgvnGoodConfig.moved(a, s, moved); // "Tự sửa lỗi"'s state of it
            return moved;
        } catch (Exception e) {
            Log.w(TAG, "game not moved", e);
            return null;
        }
    }

    /** True when the files of {@code s} are in {@code c} itself, on its drive C: it runs nowhere else, and is gone with it. */
    static boolean installedIn(Shortcut s, Container c) {
        return inside(c.getRootDir(), AgvnGameVersions.exeOf(s), s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR));
    }

    static boolean inside(File root, File exe, String gameDir) {
        return AgvnProfileValidator.isInside(exe, root)
                || !gameDir.isEmpty() && AgvnProfileValidator.isInside(new File(gameDir), root);
    }

    static void message(Activity a, String text) {
        new AlertDialog.Builder(a).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
    }
}
