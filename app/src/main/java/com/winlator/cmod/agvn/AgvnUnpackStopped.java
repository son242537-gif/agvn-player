/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.Formatter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

/**
 * When the app starts: what a stopped unpacking left ({@link AgvnUnpackLeftover}) is shown once, with its size and
 * "Giải nén lại", while the archive is still there, or "Xóa". Nothing is deleted before the player says so.
 */
final class AgvnUnpackStopped {
    /** The archive unpacked last, and the leftovers the player closed the question about. */
    private static final String PREF_ARCHIVE = "agvn_unpack_archive", PREF_LEFT = "agvn_unpack_left_known";
    /** Less than this is not worth a question. */
    private static final long MIN_BYTES = 1L << 20;
    /** Looked for once in a start of the app: what stops an unpacking ends the app too. */
    private static volatile boolean looked;

    private final AgvnUnpackLeftover left;
    private final long bytes;
    private final File archive;

    private AgvnUnpackStopped(AgvnUnpackLeftover left, long bytes, File archive) {
        this.left = left;
        this.bytes = bytes;
        this.archive = archive;
    }

    /** {@code archive} is being unpacked: noted, so that "Giải nén lại" knows it when the app is ended before the end. */
    static void began(Context ctx, File archive) {
        prefs(ctx).edit().putString(PREF_ARCHIVE, AgvnUnpackLeftover.note(archive, System.currentTimeMillis())).apply();
    }

    /** What to ask about; null for nothing. Slow: off the main thread. */
    static AgvnUnpackStopped look(Context ctx) {
        if (looked || AgvnUnpackService.running()) return null;
        looked = true;
        SharedPreferences prefs = prefs(ctx);
        Set<String> known = prefs.getStringSet(PREF_LEFT, new HashSet<>());
        for (AgvnUnpackLeftover left : AgvnUnpackLeftover.find(AgvnGameImporter.getGamesRoot())) {
            long bytes = known.contains(left.key()) ? 0 : left.bytes();
            if (bytes >= MIN_BYTES) return new AgvnUnpackStopped(left, bytes, left.archive(prefs.getString(PREF_ARCHIVE, null)));
        }
        return null;
    }

    /** Shows the question; {@code closed} runs when it is answered. False when it cannot be shown now: another time. */
    boolean ask(MainActivity a, Runnable closed) {
        if (a.isFinishing() || a.isDestroyed() || AgvnUnpackService.running()
                || !a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            looked = false;
            return false;
        }
        String size = Formatter.formatShortFileSize(a, bytes);
        AlertDialog.Builder dialog = new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_nen_left_title)
                .setMessage(a.getString(archive != null ? R.string.agvn_nc_nen_left_ask : R.string.agvn_nc_nen_left_ask_gone, left.name(), size))
                .setOnCancelListener(d -> keep(a))
                .setOnDismissListener(d -> closed.run());
        if (archive != null) {
            dialog.setPositiveButton(R.string.agvn_nc_nen_left_again, (d, w) -> again(a))
                    .setNegativeButton(R.string.agvn_nc_nen_left_delete, (d, w) -> delete(a, size));
        } else {
            dialog.setPositiveButton(R.string.agvn_nc_nen_left_delete, (d, w) -> delete(a, size))
                    .setNegativeButton(R.string.agvn_skip, (d, w) -> keep(a));
        }
        dialog.show();
        return true;
    }

    /** Left where it is, and not asked about again. */
    private void keep(Context ctx) {
        Set<String> known = new HashSet<>(prefs(ctx).getStringSet(PREF_LEFT, new HashSet<>()));
        known.add(left.key());
        prefs(ctx).edit().putStringSet(PREF_LEFT, known).apply();
    }

    private void again(MainActivity a) {
        AgvnUnpackDialog.WORK.execute(left::delete); // before the archive, which then has this room too
        AgvnUnpackFlow.run(a, archive, null, games -> {
            if (games > 1) AgvnAddGameHost.show(a); // several games: the list to pick from
        });
    }

    private void delete(MainActivity a, String size) {
        AgvnUnpackDialog.WORK.execute(() -> {
            boolean gone = left.delete();
            a.runOnUiThread(() -> Toast.makeText(a, gone ? a.getString(R.string.agvn_nc_nen_left_deleted, size)
                    : a.getString(R.string.agvn_nc_nen_left_not_deleted), Toast.LENGTH_LONG).show());
        });
    }

    private static SharedPreferences prefs(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx);
    }
}
