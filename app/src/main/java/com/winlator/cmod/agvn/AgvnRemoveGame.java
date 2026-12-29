/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.ShortcutsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;

/**
 * "Xóa game và tệp" on "Dung lượng". Removing a game from the library leaves its files, several GB that nothing in the
 * app named any more. Here they go too: after a question with the folder and its size, once the saves are copied, and
 * only when the folder is this game's alone ({@link AgvnGameFolder}). The card goes last: with files left, the player
 * can try again.
 */
final class AgvnRemoveGame {
    private static final String TAG = "AGVN";

    private final Activity a;
    private final Shortcut s;
    private final Runnable done;
    private AgvnGameFolder.Answer answer;
    private File dir, copy;
    private long size;
    private boolean running, saves, sure, notCopied;
    /** What a web game's page keeps where the app does not reach; or "". */
    private String more = "";

    private AgvnRemoveGame(Activity a, Shortcut s, Runnable done) {
        this.a = a;
        this.s = AgvnShortcutReload.of(s);
        this.done = done;
    }

    /** Asks before {@code s} and its files are removed, or says why they are not; {@code done} once something was. */
    static void ask(Activity a, Shortcut s, Runnable done) {
        AgvnRemoveGame it = new AgvnRemoveGame(a, s, done);
        it.work(R.string.agvn_nc_dung_looking, it::look, it::question);
    }

    /** {@code job} off the main thread behind {@code message}, then {@code then}, unless the screen is gone by then. */
    private void work(int message, Runnable job, Runnable then) {
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(message).setCancelable(false).show();
        new Thread(() -> {
            job.run();
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                then.run();
            });
        }, "AgvnRemoveGame").start();
    }

    private void look() {
        running = AgvnSaveKeeper.playing(a);
        if (running) return;
        AgvnStorageGames library = new AgvnStorageGames(a);
        answer = library.check(s);
        dir = library.folder(s);
        if (answer.state != AgvnGameFolder.State.OWN) return;
        size = AgvnGameFolder.size(dir, () -> false);
        try {
            more = AgvnHtmlStoreVisit.copy(a, s); // a page game's saves, from its page to their file
            AgvnSaveSet found = AgvnSaveSet.of(s);
            saves = !found.isEmpty();
            sure = found.known;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not read: " + s.name, e);
            saves = true; // it may; the copy says so when it cannot be made
        }
    }

    private void question() {
        if (running) {
            say(a.getString(R.string.agvn_nc_luu_reset_running));
            return;
        }
        switch (answer.state) {
            case GONE:
                new AlertDialog.Builder(a).setTitle(s.name).setMessage(R.string.agvn_nc_dung_gone)
                        .setPositiveButton(R.string.agvn_ui_library_remove_from_library, (d, w) -> {
                            ShortcutsFragment.removeShortcut(a, s);
                            done.run();
                        }).setNegativeButton(R.string.agvn_cancel, null).show();
                break;
            case SHARED:
                say(a.getString(R.string.agvn_nc_dung_shared));
                break;
            case OTHER_GAME:
                say(a.getString(R.string.agvn_nc_dung_other, answer.other));
                break;
            default:
                String text = a.getString(R.string.agvn_nc_dung_ask, AgvnSaveDialogs.readable(dir), Formatter.formatShortFileSize(a, size))
                        + "\n\n" + a.getString(saves ? R.string.agvn_nc_dung_ask_saves : R.string.agvn_nc_dung_ask_no_saves)
                        + (saves && !sure ? "\n\n" + a.getString(R.string.agvn_nc_dung_ask_unsure) : "") + more;
                confirm(a.getString(R.string.agvn_nc_dung_ask_title, s.name), text, R.string.agvn_nc_dung_remove, true);
        }
    }

    private void confirm(String title, String text, int button, boolean keep) {
        AgvnWholeButtons.show(new AlertDialog.Builder(a).setTitle(title).setMessage(text)
                .setPositiveButton(button, (d, w) -> work(R.string.agvn_nc_dung_removing, () -> remove(keep), this::removed))
                .setNegativeButton(R.string.agvn_cancel, null).create());
    }

    /** {@code keep}: nothing is removed before the saves are copied. */
    private void remove(boolean keep) {
        running = AgvnSaveKeeper.playing(a);
        if (running) return;
        answer = new AgvnStorageGames(a).check(s); // a question may stay open for long, and a game be unpacked meanwhile
        if (answer.state != AgvnGameFolder.State.OWN) return;
        notCopied = keep && saves && !copySaves();
        if (notCopied) return;
        AgvnFilePaste.delete(dir, () -> false); // a link goes, what it leads to stays
        if (!dir.exists()) ShortcutsFragment.removeShortcut(a, s);
    }

    private void removed() {
        if (running || answer.state != AgvnGameFolder.State.OWN) {
            question();
            return;
        }
        if (notCopied) {
            confirm(a.getString(R.string.agvn_nc_dung_no_copy_title), a.getString(R.string.agvn_nc_dung_no_copy),
                    R.string.agvn_nc_dung_no_copy_yes, false);
            return;
        }
        String freed = Formatter.formatShortFileSize(a, size);
        if (dir.exists()) say(a.getString(R.string.agvn_nc_dung_left, AgvnSaveDialogs.readable(dir)));
        else if (copy != null) say(a.getString(R.string.agvn_nc_dung_removed_saves, s.name, freed, AgvnSaveDialogs.readable(copy)));
        else Toast.makeText(a, a.getString(R.string.agvn_nc_dung_removed, s.name, freed), Toast.LENGTH_LONG).show();
        done.run();
    }

    private void say(String text) {
        new AlertDialog.Builder(a).setTitle(s.name).setMessage(text).setPositiveButton(R.string.agvn_close, null).show();
    }

    /**
     * As "Xuất save" zips them, in the folder where a game added again under this name finds them. True once the copy has
     * each of them, byte for byte: the files themselves may go now.
     */
    private boolean copySaves() {
        try {
            AgvnHtmlStoreVisit.copy(a, s); // the question may have been open for long
            AgvnSaveSet found = AgvnSaveSet.of(s);
            if (found.isEmpty()) return false; // there were some, or they could not be read: the player says what now
            File zip = AgvnSaveDialogs.newZip(s, "save");
            if (found.write(zip) > 0 && AgvnSaveSet.of(s).in(zip, true)) copy = zip;
            else zip.delete();
            return copy != null;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not copied: " + s.name, e);
            return false;
        }
    }
}
