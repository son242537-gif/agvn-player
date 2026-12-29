/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * "Chạy bằng Wine mới (Proton 10)" in "Tự sửa lỗi", for an Electron or NW.js game that froze on Proton 9. An Electron
 * 18.3 game (Chromium 100, Cocos Creator 2.4, Steam through greenworks) stayed on its first page on Proton 9 at every
 * try, while the app's Proton 10.0-4 ran it at 30 FPS (POCO F8 Pro) and GameHub's Proton 11 ran it too (27/10/2026).
 * The game moves to Proton 10's container at its next start ({@link AgvnGameMove}). When Proton 10 is not unpacked yet
 * (about a minute, 900 MB), the next start from the library unpacks it first and shows how far ({@link #prepare}). A
 * game that fails on Proton 10 goes back ("wine-old") and is not offered it again.
 */
final class AgvnWine10Fix {
    static final String ID = "wine-new";
    /** "1": the game moves to Proton 10 at its next start from the library, once Proton 10 is unpacked. */
    static final String EXTRA_WANTED = "agvnWine10Wanted";
    /**
     * game-problems.json's finding of a Wine that stopped as it started, before the game ran: its wineserver dropped
     * the first connection (Kinjo No Hitozuma, MEIZU 20 Pro, three starts in a row, 06/11/2026). Proton 10's container
     * has its own prefix and wineserver.
     */
    static final String WINE_GONE = "wine-gone";
    /**
     * game-problems.json's finding of a game that ended as its movie began ({@link AgvnMovieEnd}): Demonion II's WMV
     * movies through wmvcore, on Proton 9 (Xiaomi 2510DPC44G, 10/11/2026).
     */
    static final String MOVIE_CRASH = "movie-crash";

    private AgvnWine10Fix() {}

    /**
     * The button for {@code s}, or null: a game on Proton 9 that did not come back from 10, and a Chromium one (Electron,
     * NW.js), unless Wine itself did not start ({@link #WINE_GONE}): then Proton 10's own container may; or the game
     * ended as its movie began ({@link #MOVIE_CRASH}), a movie Proton 10 may read. For the game's sound, only one with
     * MIDI files, which Proton 9 may not play ({@link AgvnMidiFix}).
     */
    static AgvnFixes.Fix make(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding) {
        if (AgvnWine10.newer(s.container) || AgvnWine10.failed(s) || AgvnWineMono.staysOnNine(s)) return null;
        if (!helps(finding != null ? finding.id() : "", AgvnEngineLogs.gameDir(s))) return null;
        return new AgvnFixes.Fix(ID, a.getString(R.string.agvn_fix_wine_new), null);
    }

    /** Pure: Proton 10 may cure {@code problem} for the game in {@code gameDir}. */
    static boolean helps(String problem, File gameDir) {
        if (AgvnWine11Fix.SOUND.equals(problem)) return AgvnMidiFix.needsNewerWine(gameDir);
        return WINE_GONE.equals(problem) || MOVIE_CRASH.equals(problem) || GameExeResolver.chromiumShell(gameDir);
    }

    /** The move when Proton 10's container is there, else the mark {@link #prepare} acts on; the caller saves. */
    static void apply(Context ctx, Shortcut s) {
        Container ten = AgvnWine10.find(new ContainerManager(ctx).getContainers(), true);
        if (ten != null) to(s, ten);
        else s.putExtra(EXTRA_WANTED, "1");
    }

    /** Marks the move to {@code ten}, and where the game comes from; the caller saves. */
    private static void to(Shortcut s, Container ten) {
        s.putExtra(AgvnWine10.EXTRA_FROM, String.valueOf(s.container.id));
        s.putExtra(AgvnGameMove.EXTRA_TO, String.valueOf(ten.id));
    }

    /** From a running game (the movie bar): the move asked for, saved; the caller starts the game again. */
    static void request(Shortcut s, Container ten) {
        to(s, ten);
        s.saveData();
    }

    /** Before a library start (PreLaunchCheck): Proton 10 unpacked for a game that wants it, then {@code next}. */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        if (!"1".equals(s.getExtra(EXTRA_WANTED))) {
            next.run();
            return;
        }
        Log.i("AGVN", "Proton 10 unpacked before " + s.name + " starts");
        AlertDialog dialog = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.agvn_wine10_installing, 0))
                .setCancelable(false)
                .show();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            // a build without Proton 10 asks to download it; "Để sau", or a download that did not come, leaves
            // the game on Proton 9, and the question is not put again at every start: the fix never ran, so
            // "Tự sửa lỗi" may offer it again (AgvnRepairCheck.notFetched)
            boolean fetched = AgvnWine10.fetched(a);
            Container ten = !fetched ? null : AgvnWine10.container(app, percent -> a.runOnUiThread(() -> {
                if (dialog.isShowing()) dialog.setMessage(a.getString(R.string.agvn_wine10_installing, percent));
            }));
            a.runOnUiThread(() -> {
                try {
                    if (dialog.isShowing()) dialog.dismiss();
                } catch (RuntimeException e) {
                    // its screen is gone already
                }
                s.putExtra(EXTRA_WANTED, null);
                if (ten != null) to(s, ten);
                else if (fetched) Toast.makeText(a, R.string.agvn_wine10_failed, Toast.LENGTH_LONG).show();
                s.saveData();
                if (ten == null) AgvnRepairCheck.notFetched(a, s, ID);
                if (!a.isFinishing() && !a.isDestroyed()) next.run(); // on the Wine it had when it could not
            });
        }, "AgvnWine10").start();
    }
}
