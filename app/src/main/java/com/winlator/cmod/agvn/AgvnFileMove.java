/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.function.Consumer;

/**
 * "Dán", "Xóa" and "Đổi tên" of the file manager on a game's folder ({@link AgvnFilePaste} does the work). A copy of
 * several GB ran on a plain thread of the screen, and stopped with the app when the player went elsewhere: it goes on
 * behind the notification of {@link AgvnFileWork} now. What was moved or renamed is followed by the library
 * ({@link AgvnFollowGames}).
 */
public final class AgvnFileMove {
    private static final String TAG = "AGVN";

    /** How a paste ended that was not cancelled. */
    private static final class End {
        /** Cards that follow their game. */
        int games;
        Exception error;
    }

    private AgvnFileMove() {}

    /** {@code done}: true when all of it arrived; not called when the screen is gone by then. */
    public static void paste(MainActivity a, File source, File dest, boolean move, Consumer<Boolean> done) {
        if (move && source.renameTo(dest)) { // on one storage: at once
            Toast.makeText(a, R.string.agvn_ui_app_fm_move_done, Toast.LENGTH_SHORT).show();
            followed(a, source, dest);
            done.accept(true);
            return;
        }
        String name = source.getName();
        Context app = a.getApplicationContext();
        AgvnFileWork.start(a, a.getString(move ? R.string.agvn_ui_app_fm_moving : R.string.agvn_ui_app_fm_copying),
                move ? R.string.agvn_nc_nen_move_progress : R.string.agvn_nc_nen_copy_progress, name, listener -> {
            End end = new End();
            File work = new File(dest.getAbsoluteFile().getParentFile(), AgvnFilePaste.PARTIAL);
            AgvnUnpackStopped.copying(app, work, name);
            try {
                if (!AgvnFilePaste.run(source, dest, move, at(listener, name))) return null;
            } catch (Exception e) {
                Log.w(TAG, "not pasted: " + source, e);
                end.error = e;
            } finally {
                AgvnUnpackStopped.copied(app, work);
            }
            if (move && end.error == null) end.games = follow(app, source, dest);
            return end;
        }, end -> end.error != null ? why(app, end.error) : a.getString(move ? R.string.agvn_nc_nen_moved : R.string.agvn_nc_nen_copied, name), end -> {
            if (end == null) Toast.makeText(a, R.string.agvn_ui_app_fm_cancelled, Toast.LENGTH_SHORT).show();
            else if (end.error != null) new AlertDialog.Builder(a).setMessage(why(a, end.error)).setPositiveButton(R.string.agvn_close, null).show();
            else Toast.makeText(a, move ? R.string.agvn_ui_app_fm_move_done : R.string.agvn_ui_app_fm_success, Toast.LENGTH_SHORT).show();
            if (end != null && end.games > 0) Toast.makeText(a, R.string.agvn_nc_nen_moved_games, Toast.LENGTH_LONG).show();
            done.accept(end != null && end.error == null);
        });
    }

    /** {@code done}: also when some of it stays, or the player stopped it; not called when the screen is gone by then. */
    public static void delete(MainActivity a, File file, Runnable done) {
        String name = file.getName();
        AgvnFileWork.start(a, a.getString(R.string.agvn_nc_fm_deleting, name), R.string.agvn_nc_fm_deleting, name, listener -> {
            AgvnFilePaste.delete(file, listener::cancelled);
            return listener.cancelled() ? null : !file.exists() && !AgvnFilePaste.isLink(file);
        }, gone -> a.getString(gone ? R.string.agvn_nc_nen_deleted : R.string.agvn_nc_nen_not_deleted, name), gone -> {
            if (gone != null && !gone) Toast.makeText(a, a.getString(R.string.agvn_nc_nen_not_deleted, name), Toast.LENGTH_LONG).show();
            done.run();
        });
    }

    /** Gives {@code file} the name typed; the player is told why when it keeps its own. True when it is renamed. */
    public static boolean rename(Activity a, File file, String name) {
        File to = new File(file.getParentFile(), name);
        if (free(file, name) && file.renameTo(to)) {
            followed(a, file, to);
            return true;
        }
        Toast.makeText(a, to.exists() && !name.isEmpty() ? a.getString(R.string.agvn_nc_nen_rename_taken, name)
                : a.getString(R.string.agvn_ui_app_fm_rename_failed), Toast.LENGTH_LONG).show();
        return false;
    }

    /** {@code name} is one, and no other file has it: Android puts a file in the place of another without a word. */
    static boolean free(File file, String name) {
        if (name.trim().isEmpty() || name.contains("/") || name.equals(".") || name.equals("..")) return false;
        File to = new File(file.getParentFile(), name);
        return AgvnFilePaste.same(file, to) || !to.exists() && !AgvnFilePaste.isLink(to); // "game" to "Game" is one file
    }

    /** As {@link #follow}, told on the screen: for what was moved at once. */
    private static void followed(Activity a, File from, File to) {
        Context app = a.getApplicationContext();
        new Thread(() -> {
            if (follow(app, from, to) > 0)
                a.runOnUiThread(() -> Toast.makeText(app, R.string.agvn_nc_nen_moved_games, Toast.LENGTH_LONG).show());
        }, "AgvnFollowGames").start();
    }

    private static int follow(Context app, File from, File to) {
        try {
            return AgvnFollowGames.follow(app, from, to);
        } catch (RuntimeException e) {
            Log.w(TAG, "library not told of " + to, e);
            return 0;
        }
    }

    private static String why(Context ctx, Exception e) {
        return e instanceof AgvnFilePaste.NoRoom
                ? ctx.getString(R.string.agvn_unpack_err_no_space, Formatter.formatShortFileSize(ctx, ((AgvnFilePaste.NoRoom) e).missing))
                : ctx.getString(R.string.agvn_ui_app_fm_paste_error, e.getMessage());
    }

    private static AgvnFilePaste.Listener at(AgvnUnpack.Listener work, String name) {
        return new AgvnFilePaste.Listener() {
            @Override
            public void onProgress(long doneBytes, long totalBytes) {
                work.onProgress(doneBytes, totalBytes, name);
            }

            @Override
            public boolean cancelled() {
                return work.cancelled();
            }
        };
    }
}
