/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * "Khôi phục" in the two screens that show a game's backups. One tap used to write the newest zip over the saves being
 * played, for good. Now it says first which save takes the place of which, by their dates; the saves that go are kept
 * (AgvnSavePutBack), and the same question offers them back ("Lấy lại save đã thay"), which can be undone the same way.
 */
public final class AgvnSaveRestore {
    /** What is asked about: the zip to put back, and when the saves there are were last written. */
    private static final class Question {
        File zip, kept;
        boolean undo;
        AgvnSavePutBack game;
        long last;
    }

    private AgvnSaveRestore() {}

    /** True when there are saves that were kept as others took their place, by a change of Wine too: no backup is needed. */
    public static boolean undoable(Shortcut shortcut) {
        return AgvnSaveBackups.latestKept(GameSaveManager.getGameDir(shortcut)) != null;
    }

    /**
     * Asks, then restores; {@code done} once it is over, on the main thread, however it ends: the screen's button waits for
     * it, as a second tap while the saves are being read asked twice, and the second restore hid the saves of the first.
     */
    public static void ask(Activity activity, Shortcut shortcut, Runnable done) {
        ask(activity, shortcut, false, done);
    }

    /** {@code undo}, and without a backup: the zip is the saves kept when others took their place. */
    private static void ask(Activity activity, Shortcut shortcut, boolean undo, Runnable done) {
        AgvnSaveDialogs.read(activity, () -> {
            AgvnHtmlStoreVisit.copy(activity, shortcut); // what the page has now is to be kept too
            File dir = GameSaveManager.getGameDir(shortcut), backup = AgvnSaveBackups.latest(dir);
            Question q = new Question();
            q.kept = AgvnSaveBackups.latestKept(dir);
            q.undo = undo || backup == null;
            q.zip = q.undo ? q.kept : backup;
            q.game = AgvnSaveDialogs.game(shortcut);
            if (q.zip != null) q.last = q.game.lastPlayed(q.zip);
            return q;
        }, q -> {
            if (q.zip == null) { // deleted since the screen was opened
                done.run();
                return;
            }
            String then = date(q.undo ? q.game.saved : q.zip.lastModified());
            String now = q.last > 0 ? date(q.last) : activity.getString(R.string.agvn_nc_luu_no_save);
            String back = q.game.found ? activity.getString(R.string.agvn_nc_luu_restore_back) : AgvnSaveDialogs.unsure(activity, q.game);
            String text = q.undo ? activity.getString(R.string.agvn_nc_luu_undo_ask, then, now)
                    : activity.getString(R.string.agvn_nc_luu_restore_ask, then, now, back);
            if (q.undo ? AgvnSaveBackups.newer(q.zip, q.game.saved, q.last) : q.last > q.zip.lastModified())
                text += activity.getString(q.undo ? R.string.agvn_nc_luu_undo_older : R.string.agvn_nc_luu_restore_older);
            if (q.game.strangers) text += activity.getString(R.string.agvn_nc_luu_restore_strangers);
            AlertDialog.Builder dialog = new AlertDialog.Builder(activity)
                    .setTitle(q.undo ? R.string.agvn_nc_luu_undo_title : R.string.agvn_nc_luu_restore_title)
                    .setMessage(text)
                    .setPositiveButton(q.undo ? R.string.agvn_nc_luu_undo_yes : R.string.agvn_ui_library_restore,
                            (d, w) -> restore(activity, shortcut, q.zip, done))
                    .setNegativeButton(R.string.agvn_cancel, (d, w) -> done.run())
                    .setOnCancelListener(d -> done.run());
            if (!q.undo && q.kept != null)
                dialog.setNeutralButton(R.string.agvn_nc_luu_undo, (d, w) -> ask(activity, shortcut, true, done));
            dialog.show();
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

    /** As the backup's own date is shown beside the button. */
    private static String date(long time) {
        return new SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(new Date(time));
    }
}
