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
 * is offered once, and one the player unpacked another way is not offered at all. One he skipped waits in "Thêm game"
 * ({@link #waiting}). What is new and what to offer: {@link AgvnNewArchives}. See docs/agvn/tep-nen-moi-trong-download.md.
 */
public final class AgvnNewArchive {
    /** The archives known (name and size), and whether Download was looked at before. */
    private static final String TAG = "AGVN", PREF = "agvn_new_archive_known", PREF_LOOKED = "agvn_new_archive_looked";
    /** Those of them that were offered and are not unpacked yet. */
    private static final String PREF_WAITING = "agvn_new_archive_waiting";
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

    /** The files of {@code folder}; null when it cannot be read. */
    private static List<AgvnNewArchives.Entry> files(File folder) {
        File[] list = folder.listFiles();
        if (list == null) return null;
        List<AgvnNewArchives.Entry> files = new ArrayList<>();
        for (File f : list) {
            if (f.isFile()) files.add(new AgvnNewArchives.Entry(f.getName(), f.length(), f.lastModified()));
        }
        return files;
    }

    /** Reads {@code folder} and what is known of it; the archive to offer, or null. */
    private static AgvnNewArchives.Entry look(Context ctx, File folder, long now) {
        List<AgvnNewArchives.Entry> files = files(folder);
        if (files == null) return null;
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
        String key = AgvnNewArchives.key(e.name, e.size);
        note(a, PREF, key, true); // offered once, whatever the answer
        note(a, PREF_WAITING, key, true); // until it is unpacked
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
            note(ctx, PREF, key(archive), true);
        } catch (RuntimeException e) {
            Log.w(TAG, "archive not noted", e);
        }
    }

    /** What tells an archive from others; for a later part of a split one that of its first, which stands for all. */
    private static String key(File archive) {
        String head = AgvnArchiveKind.headName(archive.getName());
        File first = head != null ? new File(archive.getParentFile(), head) : archive;
        File of = first.isFile() ? first : archive;
        return AgvnNewArchives.key(of.getName(), of.length());
    }

    /** The archives in Download that were offered and are not unpacked, the newest first. Slow: off the main thread. */
    static List<AgvnNewArchives.Entry> waiting(Context ctx) {
        Set<String> offered = PreferenceManager.getDefaultSharedPreferences(ctx).getStringSet(PREF_WAITING, new HashSet<>());
        List<AgvnNewArchives.Entry> files = offered.isEmpty() ? null : files(folder());
        return files != null ? AgvnNewArchives.waiting(files, offered) : new ArrayList<>();
    }

    /** {@code archive} is unpacked: it waits no longer. */
    static void unpacked(Context ctx, File archive) {
        if (folder().equals(archive.getParentFile())) note(ctx, PREF_WAITING, key(archive), false);
    }

    private static synchronized void note(Context ctx, String pref, String key, boolean in) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        Set<String> keys = new HashSet<>(prefs.getStringSet(pref, new HashSet<>()));
        if (in ? keys.add(key) : keys.remove(key)) prefs.edit().putStringSet(pref, keys).apply();
    }
}
