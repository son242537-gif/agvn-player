/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Set;

/**
 * "Thêm game" on a web game whose pages are packed ({@link AgvnWebPack}): the player is asked once, before its preview,
 * whether to unpack them for "Chạy nhẹ" or to leave it on Windows. Only for a new game: one in the library runs as it did.
 * Of pages unpacked before, whether to do it again once the file they came from was replaced ({@link AgvnWebPackMark}).
 */
final class AgvnWebPackOffer {
    /** What the pages may be known as once they are unpacked, and {@code UNKNOWN} before. */
    private static final Set<GameExeResolver.Engine> PAGES = EnumSet.of(GameExeResolver.Engine.UNKNOWN,
            GameExeResolver.Engine.RPGMAKER_MV, GameExeResolver.Engine.TYRANO);
    /** The folder the player has just answered for: its preview comes now. */
    private static File answered;

    private AgvnWebPackOffer() {}

    /**
     * False when there is nothing to ask of {@code entry}, by what the list knows of it. True: its files are looked at,
     * and {@code preview} runs once they turn out to be no such game, or the player has answered and it is done.
     */
    static boolean asks(MainActivity a, AgvnImportEntry entry, Runnable preview) {
        boolean again = entry.dir.equals(answered);
        answered = null;
        // an exe picked out of a folder with other things (Download): no folder of its own to unpack into
        if (again || entry.variant != null || entry.exe == null || !PAGES.contains(entry.engine)) return false;
        look(a, entry.dir, entry.exe, entry.title, entry.existing == null && entry.engine == GameExeResolver.Engine.UNKNOWN, () -> {
            answered = entry.dir;
            preview.run();
        });
        return true;
    }

    /** What is asked about for a game of {@code engine} whose exe is {@code exe}: pages never unpacked, or replaced since. */
    static boolean due(File dir, File exe, GameExeResolver.Engine engine, AgvnProfile profile) {
        boolean unpacked = AgvnWebPack.folder(dir) != null;
        if (!unpacked && engine != GameExeResolver.Engine.UNKNOWN || AgvnRunMode.saysWindows(profile)) return false;
        try (AgvnWebPack pack = AgvnWebPack.find(dir, exe)) {
            return pack != null;
        }
    }

    /** Files of the game in {@code dir} were replaced: asks when its pages came from one of them. */
    static void replaced(MainActivity a, File dir, String title) {
        look(a, dir, null, title, false, () -> {});
    }

    /** {@code added}: to be asked about pages never unpacked too. {@code go}: what comes after, whatever the answer. */
    private static void look(MainActivity a, File dir, File known, String title, boolean added, Runnable go) {
        new Thread(() -> {
            String name = known == null ? GameExeResolver.resolveExe(dir, GameExeResolver.detectEngine(dir)) : null;
            File exe = name != null ? new File(dir, name) : known;
            long found = 0;
            boolean changed = false;
            try {
                if ((added || AgvnWebPack.folder(dir) != null)
                        && !AgvnRunMode.saysWindows(AgvnGameImporter.profileFor(dir, AgvnProfileCatalog.get(a), new HashMap<>()))) {
                    try (AgvnWebPack pack = AgvnWebPack.find(dir, exe)) {
                        if (pack != null) found = pack.bytes;
                        File other = AgvnWebPackMark.changed(dir, exe);
                        changed = other != null && (pack != null || AgvnWebPackMark.had(dir, other));
                    }
                }
            } catch (RuntimeException e) {
                Log.w("AGVN", "not looked for packed pages: " + dir, e);
            }
            long bytes = found, free = dir.getUsableSpace();
            boolean old = changed;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (bytes == 0) {
                    if (old) failed(a, title, true, null, go);
                    else go.run();
                    return;
                }
                new AlertDialog.Builder(a)
                        .setTitle(title)
                        .setMessage(a.getString(old ? R.string.agvn_nc_nen_web_again_ask : R.string.agvn_nc_nen_web_ask,
                                Formatter.formatShortFileSize(a, bytes), Formatter.formatShortFileSize(a, free)))
                        .setPositiveButton(old ? R.string.agvn_nc_nen_web_again_yes : R.string.agvn_nc_nen_web_yes,
                                (d, w) -> unpack(a, dir, exe, title, old, go))
                        .setNegativeButton(old ? R.string.agvn_update_later : R.string.agvn_runner_confirm_yes, (d, w) -> go.run())
                        .show();
            });
        }, "AgvnWebPack").start();
    }

    private static void unpack(MainActivity a, File dir, File exe, String title, boolean old, Runnable go) {
        AgvnUnpackException[] error = {null};
        boolean[] card = {false};
        AgvnFileWork.<Boolean>start(a, a.getString(R.string.agvn_nc_nen_web_title, title), R.string.agvn_nc_nen_web_progress, title, listener -> {
            File work = AgvnWebPackPlace.work(dir);
            AgvnUnpackStopped.copying(a, work, title);
            try (AgvnWebPack pack = AgvnWebPack.find(dir, exe)) {
                if (pack == null) throw new AgvnUnpackException(AgvnUnpackException.Reason.DAMAGED);
                pack.unpack(dir, listener, -1);
                card[0] = old && AgvnWebPackCard.follow(a, dir);
                return true;
            } catch (AgvnUnpackException e) {
                if (e.reason == AgvnUnpackException.Reason.CANCELLED) return null;
                Log.w("AGVN", "pages not unpacked: " + dir, e);
                error[0] = e;
                return false;
            } finally {
                AgvnUnpackStopped.copied(a, work);
            }
        }, done -> a.getString(!done ? R.string.agvn_unpack_notif_failed
                : old ? R.string.agvn_nc_nen_web_again_done : R.string.agvn_nc_nen_web_done, title), done -> {
            if (done == null) return; // "Hủy": back to the list
            if (!done) {
                failed(a, title, old, error[0], go);
                return;
            }
            if (card[0]) AgvnProfileUpdate.reload(a); // the library shows the card as it was
            if (old) Toast.makeText(a, a.getString(R.string.agvn_nc_nen_web_again_done, title), Toast.LENGTH_LONG).show();
            go.run();
        });
    }

    /** {@code old}: the pages of before are still there. */
    private static void failed(MainActivity a, String title, boolean old, AgvnUnpackException error, Runnable go) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(a.getString(old ? R.string.agvn_nc_nen_web_again_failed : R.string.agvn_nc_nen_web_failed)
                        + (error != null && error.reason == AgvnUnpackException.Reason.NO_SPACE ? "\n\n" + AgvnUnpackPassword.message(a, error) : ""))
                .setPositiveButton(old ? R.string.agvn_close : R.string.agvn_runner_confirm_yes, (d, w) -> go.run());
        if (!old) dialog.setNegativeButton(R.string.agvn_cancel, null);
        dialog.show();
    }
}
