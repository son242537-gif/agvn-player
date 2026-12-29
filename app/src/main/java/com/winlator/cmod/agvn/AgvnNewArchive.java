/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A game archive that has just arrived in Download is offered to be unpacked when the player comes back to the
 * library (maintainer's decision, 02/12/2026). The app downloads no game: of the hosts agvn.io lists, the fast ones
 * (MediaFire, Buzzheavier) give their files to a browser only, so the phone's browser downloads, and the app goes on
 * from the file without the player looking for it. The app reads the names, sizes and times of the files in Download
 * and nothing else; no network. What was there more than a day before the first look is never offered, each archive
 * is offered once, and one the player unpacked another way is not offered at all. What is new and what to offer:
 * {@link AgvnNewArchives}. See docs/agvn/tep-nen-moi-trong-download.md.
 */
public final class AgvnNewArchive {
    /** The archives known (name and size), and whether Download was looked at before. */
    private static final String TAG = "AGVN", PREF = "agvn_new_archive_known", PREF_LOOKED = "agvn_new_archive_looked";
    private static final AtomicBoolean LOOKING = new AtomicBoolean();
    private static boolean asking;

    private AgvnNewArchive() {}

    /** Where the phone's browsers put what they download. */
    static File folder() {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
    }

    /** The library is on screen. */
    public static void onResume(MainActivity a) {
        if (a.isFinishing() || a.getIntent().getBooleanExtra("edit_input_controls", false)) return;
        if (asking || !AgvnOpenArchiveActivity.ready(a) || AgvnGameImporter.storageBlocked()) return;
        if (!LOOKING.compareAndSet(false, true)) return;
        Context app = a.getApplicationContext();
        new Thread(() -> {
            AgvnNewArchives.Entry found = null;
            AgvnUnpackStopped left = null;
            try {
                left = AgvnUnpackStopped.look(app); // first: what an unpacking left that was stopped midway
                if (left == null) found = look(app, folder(), System.currentTimeMillis());
            } catch (RuntimeException e) {
                Log.w(TAG, "Download not looked at", e);
            } finally {
                LOOKING.set(false);
            }
            AgvnNewArchives.Entry offer = found;
            AgvnUnpackStopped stopped = left;
            if (stopped != null) a.runOnUiThread(() -> asking = stopped.ask(a, () -> asking = false));
            else if (offer != null) a.runOnUiThread(() -> ask(a, offer));
        }, "AgvnNewArchive").start();
    }

    /** Reads {@code folder} and what is known of it; the archive to offer, or null. */
    private static AgvnNewArchives.Entry look(Context ctx, File folder, long now) {
        File[] list = folder.listFiles();
        if (list == null) return null;
        List<AgvnNewArchives.Entry> files = new ArrayList<>();
        for (File f : list) {
            if (f.isFile()) files.add(new AgvnNewArchives.Entry(f.getName(), f.length(), f.lastModified()));
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        Set<String> kept = prefs.getStringSet(PREF, new HashSet<>());
        boolean first = !prefs.getBoolean(PREF_LOOKED, false);
        AgvnNewArchives.Found found = AgvnNewArchives.decide(files, kept, first, now);
        if (first || !found.known.equals(kept)) {
            prefs.edit().putStringSet(PREF, found.known).putBoolean(PREF_LOOKED, true).apply();
        }
        return found.offer;
    }

    private static void ask(MainActivity a, AgvnNewArchives.Entry e) {
        boolean shown = !a.isFinishing() && !a.isDestroyed()
                && a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
        File archive = new File(folder(), e.name);
        if (asking || !shown || !archive.isFile()) return;
        remember(a, AgvnNewArchives.key(e.name, e.size)); // offered once, whatever the answer
        asking = true;
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_new_archive_title)
                .setMessage(a.getString(R.string.agvn_new_archive_message, e.name,
                        Formatter.formatShortFileSize(a, e.total)))
                .setPositiveButton(R.string.agvn_unpack_start, (d, w) -> AgvnUnpackFlow.run(a, archive, null, games -> {
                    if (games > 1) AgvnAddGameHost.show(a); // several games: the list to pick from
                }))
                .setNegativeButton(R.string.agvn_skip, null)
                .setOnDismissListener(d -> asking = false)
                .show();
    }

    /** {@code archive} goes into unpacking (any way the player chose): it is not offered afterwards. */
    static void seen(Context ctx, File archive) {
        try {
            if (archive == null || !folder().equals(archive.getParentFile())) return;
            remember(ctx, AgvnNewArchives.key(archive.getName(), archive.length()));
        } catch (RuntimeException e) {
            Log.w(TAG, "archive not noted", e);
        }
    }

    private static void remember(Context ctx, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        Set<String> kept = prefs.getStringSet(PREF, new HashSet<>());
        if (kept.contains(key)) return;
        Set<String> known = new HashSet<>(kept);
        known.add(key);
        prefs.edit().putStringSet(PREF, known).apply();
    }
}
