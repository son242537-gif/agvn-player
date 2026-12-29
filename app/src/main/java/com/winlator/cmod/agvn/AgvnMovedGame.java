/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Trỏ lại thư mục": a game that was moved, renamed or copied to another memory card goes on from where it is now, by the
 * card it has in the library: only the folder in the card changes, so nothing the player set is lost. The one way before,
 * "Thêm game", made a new card beside the dead one. The player shows where the game is, and the app looks there and below
 * for the card's own program. It takes a folder at once when the program and the game's data are those it noted
 * ({@link AgvnGameMark}), and asks when it cannot tell: another game would go on with this one's saves.
 */
public final class AgvnMovedGame {
    /** A folder with the game of a card. */
    static final class Place {
        final File dir;
        /** False: the player is asked whether it is that game. */
        final boolean sure;

        Place(File dir, boolean sure) {
            this.dir = dir;
            this.sure = sure;
        }
    }

    private AgvnMovedGame() {}

    /** From the game's page, and from the question at its start ({@link AgvnGamePlace}). */
    public static void pick(MainActivity a, Shortcut s) {
        if (AgvnGameImporter.storageBlocked()) AgvnImportDialog.show(a); // the permission question first
        else if (AgvnStartCard.of(true, null, s.path) != AgvnStartCard.State.READY) AgvnPickProgram.choose(a, s); // it names none
        else AgvnPickProgramHost.show(a, near(AgvnImportTwin.folderOf(s), AgvnGameImporter.storageVolumes()),
                    (picked, close) -> look(a, s, picked, close));
    }

    /** Where the picker opens: the nearest folder above {@code dir} that is there; null (the storages) with its card out. */
    static File near(File dir, List<File> volumes) {
        File up = dir != null ? new File(AgvnGameScanner.canonical(dir)) : null;
        while (up != null && !up.isDirectory()) up = up.getParentFile();
        for (File volume : volumes) if (volume.equals(up) || up != null && AgvnProfileValidator.isInside(up, volume)) return up;
        return null;
    }

    private static void look(MainActivity a, Shortcut s, File picked, Runnable close) {
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(R.string.agvn_import_scanning).setCancelable(false).show();
        AgvnSaveDialogs.read(a, () -> find(picked, program(s), s.getExtra(AgvnGameImporter.EXTRA_ENGINE), AgvnGameMark.noted(a, s), light(s)), place -> {
            wait.dismiss();
            if (place == null) AgvnSaveDialogs.message(a, a.getString(R.string.agvn_nc_place_not_here, AgvnGameVersions.exeOf(s).getName()));
            else if (place.sure) point(a, s, place.dir, close);
            else new AlertDialog.Builder(a)
                        .setMessage(a.getString(R.string.agvn_nc_place_unsure, AgvnImportTwin.where(a, place.dir), s.name))
                        .setPositiveButton(R.string.agvn_nc_place_same, (d, w) -> point(a, s, place.dir, close))
                        .setNegativeButton(R.string.agvn_cancel, null)
                        .show();
        }, wait::dismiss);
    }

    /**
     * Where the game is in {@code picked}, a folder that is or holds the game's, or a file of the game: the first folder that
     * surely is its, else the one picked, or the only one there, when it may be. Null: not there, or two that may be.
     * {@code exe}: the game's program, below its folder; {@code was}: what was noted of it; {@code light}: it needs none.
     */
    static Place find(File picked, String exe, String engine, String was, boolean light) {
        Set<File> dirs = new LinkedHashSet<>();
        if (picked.isDirectory()) {
            dirs.add(picked);
            AgvnGameScanner.Found found = AgvnGameScanner.find(Collections.singletonList(new AgvnGameScanner.Root(picked, AgvnGameRoots.DEPTH, true)));
            dirs.addAll(found.games);
            dirs.addAll(found.unsure);
        } else {
            String path = picked.getPath(), end = File.separator + exe.replace('/', File.separatorChar);
            boolean program = path.toLowerCase(Locale.ROOT).endsWith(end.toLowerCase(Locale.ROOT));
            dirs.add(program ? new File(path.substring(0, path.length() - end.length())) : AgvnLightGame.folderOf(picked));
        }
        List<File> maybe = new ArrayList<>();
        for (File dir : dirs) {
            if (!holds(dir, exe, engine, light)) continue;
            AgvnGameMark.Match match = AgvnGameMark.compare(was, AgvnGameMark.of(dir, exe), exe, light);
            if (match == AgvnGameMark.Match.SAME) return new Place(dir, true);
            if (match == AgvnGameMark.Match.UNSURE) maybe.add(dir);
        }
        boolean one = maybe.size() == 1 || maybe.contains(picked);
        return one ? new Place(maybe.get(0), false) : null; // the folder picked is the first of them
    }

    /** True when the game could run from {@code dir}: by its program, or on "Chạy nhẹ" with the same engine's files. */
    private static boolean holds(File dir, String exe, String engine, boolean light) {
        return new File(dir, exe).isFile()
                || light && AgvnGameScanner.isGameDir(dir) && GameExeResolver.detectEngine(dir).name().equals(engine);
    }

    /** Whether the game in {@code dir}, with program {@code exe}, is that of {@code s}, whose own is not where its card says. */
    static AgvnGameMark.Match match(Context ctx, Shortcut s, File dir, String exe) {
        String own = program(s);
        // a card that starts another exe by the player's choice is that of the folder all the same
        boolean has = exe.equalsIgnoreCase(own) || !s.getExtra(AgvnExeChoice.EXTRA_CHOSEN).isEmpty() && new File(dir, own).isFile();
        if (!has || AgvnGamePlace.of(s, false) == AgvnGamePlace.State.THERE) return AgvnGameMark.Match.OTHER;
        return AgvnGameMark.compare(AgvnGameMark.noted(ctx, s), AgvnGameMark.of(dir, own), own, light(s));
    }

    /** The card of {@code library} whose game surely is the one now in {@code dir}, under whatever name; or null. */
    static Shortcut cardOf(Context ctx, List<Shortcut> library, File dir, String exe) {
        for (Shortcut s : library) if (match(ctx, s, dir, exe) == AgvnGameMark.Match.SAME) return s;
        return null;
    }

    /** The program of {@code s} below its game's folder. */
    static String program(Shortcut s) {
        File exe = AgvnGameVersions.exeOf(s);
        String below = AgvnProfileSettings.relative(AgvnImportTwin.folderOf(s), exe);
        return below != null ? below : exe.getName();
    }

    static boolean light(Shortcut s) {
        return AgvnHtmlGame.isLight(AgvnLightRecheck.runner(s));
    }

    /** The game of {@code s} is in {@code dir} from now on; then {@code close} (or null), and the library again. */
    static void point(MainActivity a, Shortcut s, File dir, Runnable close) {
        if (new File(dir, program(s)).getPath().contains("wine ")) { // no card can name such a path: the preview says why
            AgvnPickProgram.picked(a, s, dir, close);
            return;
        }
        AgvnImportDialog.IO.execute(() -> {
            String note = null;
            boolean done = false;
            try {
                note = AgvnMovedCard.move(a, AgvnShortcutReload.of(s), dir);
                done = true;
            } catch (IOException | RuntimeException e) {
                Log.w("AGVN", s.name + " not pointed at " + dir, e);
            }
            String told = done ? note : a.getString(R.string.agvn_nc_place_failed);
            boolean moved = done;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (told != null) AgvnSaveDialogs.message(a, told);
                else Toast.makeText(a, a.getString(R.string.agvn_nc_place_done, s.name, AgvnImportTwin.where(a, dir)), Toast.LENGTH_LONG).show();
                if (!moved) return;
                if (close != null) close.run();
                a.navigateToMainDestination(R.id.main_menu_shortcuts);
            });
        });
    }
}
