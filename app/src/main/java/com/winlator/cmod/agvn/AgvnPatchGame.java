/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * "Chép bản dịch, bản vá" on a game's page: the player picks the downloaded archive, sees where it goes and which files
 * of the game it replaces, and only then is it copied ({@link AgvnPatch}). The same button takes the last one out again.
 * Never offered by itself.
 */
public final class AgvnPatchGame {
    private static final String TAG = "AGVN";

    private final MainActivity a;
    private final String title;
    private final File dir;

    private AgvnPatchGame(MainActivity a, String title, File dir) {
        this.a = a;
        this.title = title;
        this.dir = dir;
    }

    /** {@code screen}: the library's activity, whose page shows {@code game}. */
    public static void start(Context screen, Shortcut game) {
        if (!(screen instanceof MainActivity)) return;
        MainActivity a = (MainActivity) screen;
        File dir = AgvnImportTwin.folderOf(AgvnShortcutReload.of(game));
        if (AgvnGameImporter.storageBlocked()) AgvnImportDialog.show(a); // the permission question first
        else if (AgvnUnpackService.running()) Toast.makeText(a, R.string.agvn_nc_nen_busy, Toast.LENGTH_LONG).show();
        else if (dir == null || !dir.isDirectory()) say(a, a.getString(R.string.agvn_nc_nen_patch_no_folder, game.name));
        else new AgvnPatchGame(a, game.name, dir).open();
    }

    private void open() {
        AgvnUnpackDialog.WORK.execute(() -> {
            clearNow(); // left by a run the phone stopped
            List<AgvnPatch> applied = AgvnPatch.applied(dir);
            onScreen(() -> {
                if (applied.isEmpty()) {
                    pick();
                    return;
                }
                AgvnPatch last = applied.get(applied.size() - 1);
                new AlertDialog.Builder(a)
                        .setTitle(title)
                        .setMessage(a.getString(R.string.agvn_nc_nen_patch_have, applied.size(), last.name()))
                        .setPositiveButton(R.string.agvn_nc_nen_patch_more, (d, w) -> pick())
                        .setNeutralButton(R.string.agvn_nc_nen_patch_undo, (d, w) -> askUndo(last))
                        .setNegativeButton(R.string.agvn_close, null)
                        .show();
            });
        });
    }

    private void pick() {
        AgvnPatchPickHost.show(a, archive -> {
            AgvnUnpackStopped.copying(a, AgvnPatch.staging(dir), archive.getName());
            AgvnUnpackDialog.start(a, archive, AgvnPatch.staging(dir), (result, password) ->
                    AgvnUnpackDialog.WORK.execute(() -> {
                        AgvnPatchPlace place = AgvnPatchPlace.find(dir, result.dir, result.top);
                        onScreen(() -> ask(archive.getName(), place));
                    }));
        });
    }

    /** Where it goes and what it replaces; nothing of the game has changed yet. */
    private void ask(String name, AgvnPatchPlace place) {
        List<String> replaced = new ArrayList<>(place.replaced), added = new ArrayList<>(place.files.keySet());
        added.removeAll(place.replaced);
        String where = AgvnImportTwin.where(new File(dir, place.into).getPath(), Environment.getExternalStorageDirectory().getAbsolutePath(),
                a.getString(R.string.agvn_internal_storage));
        String files = replaced.isEmpty() ? a.getString(R.string.agvn_nc_nen_patch_none_same) + "\n\n"
                : AgvnCheckFiles.names(a, R.string.agvn_nc_nen_patch_replaced, replaced);
        new AlertDialog.Builder(a)
                .setTitle(a.getString(R.string.agvn_nc_nen_patch_ask, title))
                .setMessage(name + "\n" + a.getString(R.string.agvn_nc_nen_patch_where, where) + "\n\n" + files
                        + AgvnCheckFiles.names(a, R.string.agvn_nc_nen_patch_added, added) + a.getString(R.string.agvn_nc_nen_patch_keeps))
                .setPositiveButton(R.string.agvn_nc_nen_patch_copy, (d, w) -> copy(name, place))
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> clear())
                .setOnCancelListener(d -> clear())
                .show();
    }

    private void clear() {
        AgvnUnpackDialog.WORK.execute(this::clearNow);
    }

    private void clearNow() {
        AgvnPatch.clear(dir);
        AgvnUnpackStopped.copied(a, AgvnPatch.staging(dir));
    }

    private void copy(String name, AgvnPatchPlace place) {
        int[] before = {0};
        run(name, R.string.agvn_nc_nen_copy_progress, a.getString(R.string.agvn_ui_app_fm_copying), listener -> {
            boolean done;
            try {
                before[0] = AgvnPatch.applied(dir).size();
                done = AgvnPatch.apply(dir, name, place, listener) != null;
            } finally {
                clearNow();
            }
            return done ? a.getString(R.string.agvn_nc_nen_patch_done, name, title) : null;
        }, () -> AgvnPatch.applied(dir).size() > before[0] ? R.string.agvn_nc_nen_patch_undo_failed : R.string.agvn_nc_nen_patch_failed);
    }

    private void askUndo(AgvnPatch patch) {
        new AlertDialog.Builder(a)
                .setTitle(a.getString(R.string.agvn_nc_nen_patch_undo_ask, patch.name()))
                .setMessage(R.string.agvn_nc_nen_patch_undo_message)
                .setPositiveButton(R.string.agvn_nc_nen_patch_undo_yes, (d, w) ->
                        run(patch.name(), R.string.agvn_nc_nen_patch_undoing, a.getString(R.string.agvn_nc_nen_patch_undo_yes), listener -> {
                            patch.undo();
                            return a.getString(R.string.agvn_nc_nen_patch_undone, patch.name());
                        }, () -> R.string.agvn_nc_nen_patch_undo_failed))
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }

    private interface Work {
        /** What to tell the player; null when it was cancelled. */
        String run(AgvnUnpack.Listener listener) throws IOException;
    }

    private void run(String name, int notification, String heading, Work work, IntSupplier failed) {
        AgvnFileWork.start(a, heading, notification, name, listener -> {
            try {
                return work.run(listener);
            } catch (IOException e) {
                Log.w(TAG, "patch " + name + " of " + dir, e);
                return a.getString(failed.getAsInt(), name, e.getMessage());
            }
        }, told -> told, told -> {
            if (told == null) Toast.makeText(a, R.string.agvn_ui_app_fm_cancelled, Toast.LENGTH_SHORT).show();
            else say(a, told).setOnDismissListener(d -> AgvnWebPackOffer.replaced(a, dir, title));
        });
    }

    private void onScreen(Runnable show) {
        a.runOnUiThread(() -> {
            if (!a.isFinishing() && !a.isDestroyed()) show.run();
        });
    }

    private static AlertDialog say(MainActivity a, String text) {
        return new AlertDialog.Builder(a).setMessage(text).setPositiveButton(R.string.agvn_close, null).show();
    }
}
