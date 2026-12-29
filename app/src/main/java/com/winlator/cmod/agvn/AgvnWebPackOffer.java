/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.HashMap;

/**
 * "Thêm game" on a web game whose pages are packed ({@link AgvnWebPack}): the player is asked once, before its preview,
 * whether to unpack them for "Chạy nhẹ" or to leave it on Windows. Only for a new game: one in the library runs as it did.
 */
final class AgvnWebPackOffer {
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
        if (again || entry.existing != null || entry.variant != null || entry.exe == null
                || entry.engine != GameExeResolver.Engine.UNKNOWN) return false;
        Runnable go = () -> {
            answered = entry.dir;
            preview.run();
        };
        new Thread(() -> {
            long found = 0;
            try (AgvnWebPack pack = AgvnRunMode.saysWindows(AgvnGameImporter.profileFor(entry.dir, AgvnProfileCatalog.get(a), new HashMap<>()))
                    ? null : AgvnWebPack.find(entry.dir, entry.exe)) {
                if (pack != null) found = pack.bytes;
            } catch (RuntimeException e) {
                Log.w("AGVN", "not looked for packed pages: " + entry.dir, e);
            }
            long bytes = found, free = entry.dir.getUsableSpace();
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (bytes == 0) {
                    go.run();
                    return;
                }
                new AlertDialog.Builder(a)
                        .setTitle(entry.title)
                        .setMessage(a.getString(R.string.agvn_nc_nen_web_ask, Formatter.formatShortFileSize(a, bytes),
                                Formatter.formatShortFileSize(a, free)))
                        .setPositiveButton(R.string.agvn_nc_nen_web_yes, (d, w) -> unpack(a, entry, go))
                        .setNegativeButton(R.string.agvn_runner_confirm_yes, (d, w) -> go.run())
                        .show();
            });
        }, "AgvnWebPack").start();
        return true;
    }

    private static void unpack(MainActivity a, AgvnImportEntry entry, Runnable go) {
        AgvnUnpackException[] error = {null};
        AgvnFileWork.<Boolean>start(a, a.getString(R.string.agvn_nc_nen_web_title, entry.title), R.string.agvn_nc_nen_web_progress, entry.title, listener -> {
            try (AgvnWebPack pack = AgvnWebPack.find(entry.dir, entry.exe)) {
                if (pack == null) throw new AgvnUnpackException(AgvnUnpackException.Reason.DAMAGED);
                pack.unpack(entry.dir, listener, -1);
                return true;
            } catch (AgvnUnpackException e) {
                if (e.reason == AgvnUnpackException.Reason.CANCELLED) return null;
                Log.w("AGVN", "pages not unpacked: " + entry.dir, e);
                error[0] = e;
                return false;
            }
        }, done -> a.getString(done ? R.string.agvn_nc_nen_web_done : R.string.agvn_unpack_notif_failed, entry.title), done -> {
            if (done == null) return; // "Hủy": back to the list
            if (done) {
                go.run();
                return;
            }
            new AlertDialog.Builder(a)
                    .setTitle(entry.title)
                    .setMessage(a.getString(R.string.agvn_nc_nen_web_failed) + (error[0] != null && error[0].reason == AgvnUnpackException.Reason.NO_SPACE
                            ? "\n\n" + AgvnUnpackPassword.message(a, error[0]) : ""))
                    .setPositiveButton(R.string.agvn_runner_confirm_yes, (d, w) -> go.run())
                    .setNegativeButton(R.string.agvn_cancel, null)
                    .show();
        });
    }
}
