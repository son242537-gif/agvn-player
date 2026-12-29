/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * A game's card, looked at before the game starts. A card that is gone (the game was removed or renamed, and its
 * home-screen icon or an open page still had the old one) and a card that names no program (its file was cut short, or
 * written back empty) went on to Wine with nothing to run, and the whole app died (StringIndexOutOfBoundsException in
 * FileUtils.getDirname, test phone, 29/12/2026). Now the player is told and is back in the library, which asks for the
 * program of a card that lost it ({@link AgvnPickProgram}), and for the folder of a game that was moved
 * ({@link AgvnGamePlace}).
 */
public final class AgvnStartCard {
    enum State {READY, GONE, NO_PROGRAM}

    private AgvnStartCard() {}

    /**
     * {@code there}: the card's file is; {@code path}: what its Exec line starts ({@link Shortcut#path}). A program is
     * named by its path, the phone's or Windows' own. An Exec line cut before the program leaves its first part.
     */
    static State of(boolean there, String runner, String path) {
        if (!there) return State.GONE;
        if (AgvnHtmlGame.isLight(runner)) return State.READY; // "Chạy nhẹ" finds the game by its folder
        boolean named = path != null && (path.indexOf('/') >= 0 || path.indexOf('\\') >= 0) && !path.startsWith("env ");
        return named ? State.READY : State.NO_PROGRAM;
    }

    /** A game chosen in the library: true when it can start; else the player is told, or asked for the program. */
    static boolean ready(Activity a, Shortcut s) {
        State state = of(s.file.isFile(), AgvnLightRecheck.runner(s), s.path);
        if (state == State.NO_PROGRAM && a instanceof MainActivity) AgvnPickProgram.ask((MainActivity) a, s);
        else if (state != State.READY) say(a, state);
        return state == State.READY && AgvnGamePlace.ready(a, s);
    }

    /**
     * The start itself, once "Chạy nhẹ" has not taken the game: a home-screen icon and Big Picture come here straight.
     * True when there is nothing to start: the player is told, and the caller finishes.
     */
    public static boolean stop(Activity a) {
        try {
            Intent intent = a.getIntent();
            String path = intent != null ? intent.getStringExtra("shortcut_path") : null;
            if (path == null || path.isEmpty()) return false; // the desktop of an environment, no game
            File card = new File(path);
            int id = intent.getIntExtra("container_id", 0);
            Container c = new ContainerManager(a).getContainerById(id != 0 ? id : AgvnHtmlGame.containerIdIn(card));
            Shortcut s = c != null && card.isFile() ? new Shortcut(c, card) : null;
            State state = of(s != null, null, s != null ? s.path : null);
            String moved = state == State.READY ? AgvnGamePlace.why(a, s) : null;
            if (state == State.READY && moved == null) return false;
            Log.w("AGVN", "not started, " + (moved != null ? moved : state) + ": " + path);
            if (moved != null) Toast.makeText(a.getApplicationContext(), moved, Toast.LENGTH_LONG).show();
            else say(a, state);
            // an icon tapped while the app was closed: there is no library below to go back to
            if (a.isTaskRoot()) a.startActivity(Intent.makeRestartActivityTask(new ComponentName(a, MainActivity.class)));
            return true;
        } catch (RuntimeException e) {
            Log.w("AGVN", "card not checked before the start", e);
            return false;
        }
    }

    private static void say(Activity a, State state) {
        String text = a.getString(state == State.GONE ? R.string.agvn_nc_lib_gone : R.string.agvn_nc_lib_no_program_start);
        Toast.makeText(a.getApplicationContext(), text, Toast.LENGTH_LONG).show();
    }
}
