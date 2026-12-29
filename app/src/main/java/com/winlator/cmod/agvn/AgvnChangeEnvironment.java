/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * "Môi trường chạy" in a game's settings: the game goes to the environment picked, at once and with its saves
 * ({@link AgvnGameMove}). It was copied there and stayed here too: the library showed it twice under one name, and the
 * one in the new environment had none of its saves. Where another game has its saves in the same place, the player is
 * asked first: these may be replaced. So is the player of a .NET game that would not open there
 * ({@link AgvnWineMono#staysOnNine}).
 */
public final class AgvnChangeEnvironment {
    private static final String TAG = "AGVN", PROFILE = "profile/";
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
        ifItRunsThere(a, s, target, R.string.agvn_nc_lib_move_anyway, () -> go(a, s, target, done, false));
    }

    /**
     * {@code go}, also for a game that needs .NET when the player wants it in {@code target} although it does not run on
     * the Wine there; {@code anyway} names that choice. UI thread.
     */
    static void ifItRunsThere(Activity a, Shortcut s, Container target, int anyway, Runnable go) {
        if (!AgvnWine10.newer(target)) {
            go.run();
            return;
        }
        new Thread(() -> {
            boolean stays = AgvnWineMono.staysOnNine(s); // reads its exe
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (!stays) {
                    go.run();
                    return;
                }
                new AlertDialog.Builder(a).setMessage(a.getString(R.string.agvn_nc_net_not_there, target.getName()))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(anyway, (d, w) -> go.run()).show();
            });
        }, "AgvnChangeEnvironment").start();
    }

    /** {@code asked}: the player knows of the game there that saves in the same place, and wants the move. */
    private static void go(Activity a, Shortcut s, Container target, Callback<Shortcut> done, boolean asked) {
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_lib_moving).setCancelable(false).show();
        new Thread(() -> {
            String sharer = asked ? null : sharer(s, target);
            if (sharer != null) {
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    wait.dismiss();
                    new AlertDialog.Builder(a).setMessage(a.getString(R.string.agvn_nc_lib_move_shared, target.getName(), sharer))
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(R.string.agvn_nc_lib_move_anyway, (d, w) -> go(a, s, target, done, true)).show();
                });
                return;
            }
            boolean left = leavesSaves(s);
            List<String> told = new ArrayList<>();
            Shortcut moved = move(a, s, target, told);
            if (moved != null && left) told.add(a.getString(R.string.agvn_nc_lib_move_saves_unknown, target.getName(), s.container.getName()));
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                if (moved != null) done.call(moved);
                else message(a, a.getString(R.string.agvn_nc_lib_move_failed));
                if (moved != null && !told.isEmpty()) message(a, String.join("\n\n", told));
            });
        }, "AgvnChangeEnvironment").start();
    }

    /**
     * Another game of {@code target} that saves where {@code s} does, and has saves there: a copy ("Nhân bản"), another
     * version. The move may put those of {@code s} over them, and from then on the two share theirs. Null: none.
     */
    private static String sharer(Shortcut s, Container target) {
        try {
            List<AgvnSaveLocations.Location> places = AgvnSaveLocations.find(s);
            File root = target.getRootDir();
            if (!savesAt(places, root)
                    && AgvnSavePrefs.read(new File(root, ".wine/user.reg"), AgvnSaveDialogs.prefsKey(s)).isEmpty()) return null;
            File[] cards = target.getDesktopDir().listFiles((dir, name) -> name.endsWith(".desktop"));
            if (cards != null) for (File card : cards) {
                Shortcut other = new Shortcut(target, card);
                if (share(AgvnGameVersions.exeOf(s), places, AgvnGameVersions.exeOf(other), AgvnSaveLocations.find(other)))
                    return other.name;
            }
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves there not read", e);
        }
        return null;
    }

    /** True when the environment {@code root} has saves where the move would put those of {@code places}. */
    static boolean savesAt(List<AgvnSaveLocations.Location> places, File root) {
        File user = new File(root, ".wine/drive_c/users/" + ImageFs.USER);
        for (AgvnSaveLocations.Location place : places) {
            if (!place.zipPath.startsWith(PROFILE)) continue; // in the game's own folder: they stay as they are
            File there = new File(user, place.zipPath.substring(PROFILE.length()));
            if (AgvnRemoveEnvironment.within(Collections.singletonList(
                    new AgvnSaveLocations.Location(there, place.zipPath, place.files)), root)) return true;
        }
        return false;
    }

    /** True when two games save in one place of the Windows user folder: they are one exe, or both name that place. */
    static boolean share(File exe, List<AgvnSaveLocations.Location> places, File otherExe,
                         List<AgvnSaveLocations.Location> others) {
        if (!exe.getPath().isEmpty() && AgvnGameScanner.canonical(exe).equals(AgvnGameScanner.canonical(otherExe))) return true;
        for (AgvnSaveLocations.Location place : places) for (AgvnSaveLocations.Location other : others)
            if (place.zipPath.startsWith(PROFILE) && place.zipPath.equalsIgnoreCase(other.zipPath)) return true;
        return false;
    }

    /** True when {@code s} may have saves where it is that will not go with it: the app does not know its places. */
    private static boolean leavesSaves(Shortcut s) {
        try {
            return AgvnSaveLocations.find(s).isEmpty() && AgvnSaveDialogs.prefsKey(s) == null && AgvnRemoveEnvironment.hasSaves(s);
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static Shortcut move(Activity a, Shortcut s, Container target, List<String> told) {
        try {
            for (String mark : PENDING) s.putExtra(mark, null);
            s.saveData();
            return AgvnGameMove.move(a, s, target, told);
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
