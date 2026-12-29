/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * "Chọn lại tệp chạy", for a card that names no program ({@link AgvnStartCard}): the player finds the game in the folder
 * picker of "Thêm game" ({@link AgvnPickProgramHost}), and the same preview follows. The card itself is written anew, in
 * its own environment, so its place in the library, its saves and what the player set stay ({@link AgvnReimport}).
 */
final class AgvnPickProgram {
    private AgvnPickProgram() {}

    static void ask(MainActivity a, Shortcut s) {
        new AlertDialog.Builder(a)
                .setTitle(s.name)
                .setMessage(R.string.agvn_nc_lib_no_program)
                .setPositiveButton(R.string.agvn_nc_lib_pick_program, (d, w) -> choose(a, s))
                .setNegativeButton(R.string.agvn_close, null)
                .show();
    }

    /** The folder picker, opened at the game's folder when that is there. */
    static void choose(MainActivity a, Shortcut s) {
        if (AgvnGameImporter.storageBlocked()) AgvnImportDialog.show(a); // the permission question first
        else AgvnPickProgramHost.show(a, new File(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR)), (file, close) -> picked(a, s, file, close));
    }

    /** {@code file}: the game file tapped, or the game's folder. {@code onImported} runs once the card has its program. */
    static void picked(MainActivity a, Shortcut s, File file, Runnable onImported) {
        new Thread(() -> { // the folder and the library are read from storage
            try {
                AgvnImportEntry entry = file.isDirectory() ? null : AgvnImportEntry.forFile(a, file);
                File dir = entry != null ? entry.dir : file;
                String variant = entry != null ? entry.variant : null, exe = entry != null ? entry.chosen : null;
                // This card is updated, not a "name (2)" made beside it. The folder is written into it with the rest, once the
                // player agrees: kept from a preview that was cancelled, "Thêm game" on that folder wrote its game over this card
                AgvnLibraryIndex.Existing own = AgvnLibraryIndex.Existing.of(AgvnShortcutReload.of(s));
                own.over = true;
                // the card of the folder's own game starts what is picked, and stays the folder's: marked as that of an exe
                // beside the game, the folder was listed as not added, and adding it wrote over this card
                boolean whole = variant != null && !own.beside && GameExeResolver.isExe(variant) && AgvnExeChoice.oneGame(dir, entry.hasProfile);
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    AgvnImportDialog.preview(a, dir, whole ? null : variant, whole ? variant : exe,
                            AgvnReimport.tier(own, DeviceTierManager.current(a)), own, onImported);
                });
            } catch (RuntimeException e) {
                Log.w("AGVN", "program not picked: " + file, e);
            }
        }, "AgvnPickProgram").start();
    }
}
