/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;

/**
 * "Thêm game" on an RPG Maker 2000/2003 game with movies: EasyRPG Player, its "Chạy nhẹ", plays none and goes on
 * without them. The player is told before the game is added and picks the way it runs: "Chạy nhẹ", or Windows, where
 * the movies may play. A game that is on "Chạy nhẹ" already, or that Windows cannot run, is not asked about: its
 * preview has the line alone.
 */
final class AgvnImportFilms {
    private AgvnImportFilms() {}

    /** True when the game, as it is added now ({@code light}), runs on EasyRPG Player and has movies. */
    static boolean skipped(AgvnRunMode.Light light, File gameDir) {
        return light != null && AgvnHtmlGame.RUNNER_EASYRPG.equals(light.runner) && AgvnEasyRpgGame.hasMovies(gameDir);
    }

    /**
     * True when there is a choice: the exe is there, the game's profile names no runner, and its entry in the library
     * ({@code now}: that one's runner, null or "" without one) is not on "Chạy nhẹ".
     */
    static boolean asks(AgvnGameImporter.Candidate c, String now) {
        return c.profile.runner == null && new File(c.gameDir, c.exe).isFile() && !AgvnHtmlGame.isLight(now);
    }

    /** {@code proceed}: adds the game, on the way the player picks; at once when there is nothing to ask. */
    static void ask(MainActivity a, AgvnGameImporter.Candidate c, boolean choose, Runnable proceed) {
        if (!choose) {
            proceed.run();
            return;
        }
        new AlertDialog.Builder(a)
                .setTitle(c.profile.name)
                .setMessage(a.getString(R.string.agvn_nc_films_skipped) + "\n\n" + a.getString(R.string.agvn_nc_films_windows))
                .setPositiveButton(R.string.agvn_nc_films_light, (d, w) -> add(c, false, proceed))
                .setNegativeButton(R.string.agvn_runner_confirm_yes, (d, w) -> add(c, true, proceed))
                .show();
    }

    private static void add(AgvnGameImporter.Candidate c, boolean onWindows, Runnable proceed) {
        c.onWindows = onWindows;
        proceed.run();
    }
}
