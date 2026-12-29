/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.HashMap;

/**
 * Looks, as a game is started, whether it still is where its card says. One whose folder was moved, renamed or deleted, or
 * whose memory card is out, went on to Wine: a black screen that closed, then the advice to add the game again, which cost
 * its keys, graphics and settings. Now the player is told at once which of these it is, and can point the card to where the
 * game is now ({@link AgvnMovedGame}). Only for games in the phone's storage: nobody moves what is on Windows' drive C.
 */
final class AgvnGamePlace {
    enum State {THERE, CARD_OUT, FOLDER_GONE, PROGRAM_GONE}

    private static final File STORAGE = new File("/storage");

    private AgvnGamePlace() {}

    /** {@code windows}: the game starts in Wine, "Chạy nhẹ" having left it, and so needs its program. */
    static State of(Shortcut s, boolean windows) {
        File dir = AgvnImportTwin.folderOf(s);
        if (dir == null || AgvnEngineLogs.exe(s).isFile()) return State.THERE;
        State state = of(STORAGE, new File(AgvnGameScanner.canonical(dir)));
        if (state != State.PROGRAM_GONE) return state;
        return !windows && AgvnMovedGame.light(s) || profileStarts(s, dir) ? State.THERE : state;
    }

    /** What became of {@code dir}, the folder of a game whose program is not there; {@code storage}: "/storage". */
    static State of(File storage, File dir) {
        String root = storage.getPath() + File.separator, path = dir.getPath();
        if (!path.startsWith(root)) return State.THERE;
        if (dir.isDirectory()) return State.PROGRAM_GONE;
        int end = path.indexOf(File.separatorChar, root.length());
        return new File(end > 0 ? path.substring(0, end) : path).isDirectory() ? State.FOLDER_GONE : State.CARD_OUT;
    }

    /** True when this start takes the program that the game's profile, changed since, names instead ({@link AgvnProfileExe}). */
    private static boolean profileStarts(Shortcut s, File dir) {
        if (!AgvnProfileExe.heard(s.getExtra(AgvnGameImporter.EXTRA_ENGINE), s.getExtra(AgvnExeChoice.EXTRA_CHOSEN))) return false;
        File file = AgvnProfileEnv.edited(new File(dir, AgvnProfile.FILE_NAME), new File(s.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH)));
        AgvnProfile p = file != null ? AgvnProfileMend.read(FileUtils.readString(file), null, new HashMap<>()) : null;
        String name = p != null ? AgvnProfileExe.follow(p.exe, dir, AgvnGameVersions.exeOf(s)) : null;
        return name != null && !name.isEmpty();
    }

    /** A game chosen in the library: true when it is there; else the player is told, and offered what helps. */
    static boolean ready(Activity a, Shortcut s) {
        State state = of(s, false);
        if (state == State.THERE) {
            AgvnImportDialog.IO.execute(() -> AgvnGameMark.note(a.getApplicationContext(), s)); // to know it by, once it is moved
            return true;
        }
        Log.w("AGVN", "not started, " + state + ": " + AgvnGameVersions.exeOf(s));
        if (a instanceof MainActivity) ask((MainActivity) a, s, state);
        else Toast.makeText(a.getApplicationContext(), text(a, s, state), Toast.LENGTH_LONG).show();
        return false;
    }

    /** For a start that did not come by the library: what the player is told when the game is not there, else null. */
    static String why(Context ctx, Shortcut s) {
        State state = of(s, true);
        return state != State.THERE ? text(ctx, s, state) : null;
    }

    private static void ask(MainActivity a, Shortcut s, State state) {
        if (AgvnGameImporter.storageBlocked()) { // nothing is found without the permission: that question first
            AgvnImportDialog.show(a);
            return;
        }
        boolean program = state == State.PROGRAM_GONE;
        String help = state == State.CARD_OUT ? a.getString(R.string.agvn_nc_place_card_out_do)
                : program ? a.getString(R.string.agvn_nc_place_program_do)
                : a.getString(R.string.agvn_nc_place_folder_do, AgvnImportTwin.where(a, AgvnImportTwin.folderOf(s)));
        new AlertDialog.Builder(a)
                .setTitle(s.name)
                .setMessage(text(a, s, state) + "\n\n" + help)
                .setPositiveButton(program ? R.string.agvn_nc_lib_pick_program : R.string.agvn_nc_place_point, (d, w) -> {
                    if (program) AgvnPickProgram.choose(a, s);
                    else AgvnMovedGame.pick(a, s);
                })
                .setNegativeButton(R.string.agvn_close, null)
                .show();
    }

    private static String text(Context ctx, Shortcut s, State state) {
        return state == State.CARD_OUT ? ctx.getString(R.string.agvn_nc_place_card_out)
                : state == State.FOLDER_GONE ? ctx.getString(R.string.agvn_nc_place_folder)
                : ctx.getString(R.string.agvn_nc_place_program, AgvnGameVersions.exeOf(s).getName());
    }
}
