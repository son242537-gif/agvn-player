/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * "Khôi phục" of one of the copies in "Save của game". One tap used to write the newest zip over the saves being played, for
 * good. Now it says first which save takes the place of which, by their dates; the saves that go are kept
 * (AgvnSavePutBack), and are in the same list then, so this can be undone the same way.
 */
public final class AgvnSaveRestore {
    private AgvnSaveRestore() {}

    /**
     * Asks, then puts {@code zip} back; {@code done} once it is over, on the main thread, however it ends: the screen's
     * buttons wait for it, as a second tap while the saves are being read asked twice, and the second restore hid the saves
     * of the first.
     */
    public static void ask(Activity activity, Shortcut shortcut, File zip, Runnable done) {
        long[] last = new long[1];
        AgvnSaveDialogs.read(activity, () -> {
            AgvnHtmlStoreVisit.copy(activity, shortcut); // what the page has now is to be kept too
            AgvnSavePutBack game = AgvnSaveDialogs.game(shortcut);
            last[0] = game.lastPlayed(zip);
            return game;
        }, game -> {
            boolean undo = AgvnSaveBackups.kept(zip.getName());
            String then = date(undo ? game.saved : zip.lastModified());
            String now = last[0] > 0 ? date(last[0]) : activity.getString(R.string.agvn_nc_luu_no_save);
            String back = game.found ? activity.getString(R.string.agvn_nc_luu_restore_back) : AgvnSaveDialogs.unsure(activity, game);
            String text = undo ? activity.getString(R.string.agvn_nc_luu_undo_ask, then, now)
                    : activity.getString(R.string.agvn_nc_luu_restore_ask, then, now, back);
            if (undo ? AgvnSaveBackups.newer(zip, game.saved, last[0]) : last[0] > zip.lastModified())
                text += activity.getString(undo ? R.string.agvn_nc_luu_undo_older : R.string.agvn_nc_luu_restore_older);
            if (game.strangers) text += activity.getString(R.string.agvn_nc_luu_restore_strangers);
            new AlertDialog.Builder(activity)
                    .setTitle(undo ? R.string.agvn_nc_luu_undo_title : R.string.agvn_nc_luu_restore_title)
                    .setMessage(text)
                    .setPositiveButton(undo ? R.string.agvn_nc_luu_undo_yes : R.string.agvn_ui_library_restore,
                            (d, w) -> restore(activity, shortcut, zip, done))
                    .setNegativeButton(R.string.agvn_cancel, (d, w) -> done.run())
                    .setOnCancelListener(d -> done.run())
                    .show();
        }, done);
    }

    private static void restore(Activity activity, Shortcut shortcut, File zip, Runnable done) {
        AgvnSaveDialogs.run(activity, () -> {
            File kept = AgvnSaveDialogs.newZip(shortcut, "truoc-khi-khoi-phuc");
            AgvnSavePutBack game = AgvnSaveDialogs.game(shortcut);
            int count;
            try {
                count = game.restore(zip, kept);
            } catch (IOException e) { // a broken zip, a full phone
                Log.w("AGVN", "saves not restored", e);
                return activity.getString(R.string.agvn_ui_library_restore_failed, e.getMessage())
                        + AgvnSaveDialogs.before(activity, kept);
            }
            if (count == 0 && !game.same)
                return activity.getString(R.string.agvn_nc_luu_restore_none) + AgvnSaveDialogs.notes(activity, shortcut, game);
            return AgvnSaveDialogs.restored(activity, game, count)
                    + (kept.isFile() ? activity.getString(R.string.agvn_nc_luu_restore_kept) : "")
                    + AgvnSaveDialogs.notes(activity, shortcut, game);
        }, done);
    }

    /** A day and a time, as everywhere in "Save của game". */
    static String date(long time) {
        return new SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(new Date(time));
    }
}
