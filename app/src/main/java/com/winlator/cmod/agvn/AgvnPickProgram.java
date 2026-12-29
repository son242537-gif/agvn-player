/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Collections;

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
                .setPositiveButton(R.string.agvn_nc_lib_pick_program, (d, w) -> {
                    if (AgvnGameImporter.storageBlocked()) AgvnImportDialog.show(a); // the permission question first
                    else AgvnPickProgramHost.show(a, s);
                })
                .setNegativeButton(R.string.agvn_close, null)
                .show();
    }

    /** {@code file}: the game file tapped, or the game's folder. {@code onImported} runs once the card has its program. */
    static void picked(MainActivity a, Shortcut s, File file, Runnable onImported) {
        new Thread(() -> { // the folder and the library are read from storage
            try {
                AgvnImportEntry entry = file.isDirectory() ? null : AgvnImportEntry.forFile(a, file);
                File dir = entry != null ? entry.dir : file;
                String variant = entry != null ? entry.variant : null;
                Shortcut card = AgvnShortcutReload.of(s);
                // the folder's own card from now on: the import updates it, and does not add "name (2)" beside it
                card.putExtra(AgvnGameImporter.EXTRA_GAME_DIR, dir.getAbsolutePath());
                card.saveData();
                AgvnLibraryIndex.Existing own = new AgvnLibraryIndex(Collections.singletonList(card)).find(dir);
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    AgvnImportDialog.preview(a, dir, variant, AgvnReimport.tier(own, DeviceTierManager.current(a)), own, onImported);
                });
            } catch (RuntimeException e) {
                Log.w("AGVN", "program not picked: " + file, e);
            }
        }, "AgvnPickProgram").start();
    }
}
