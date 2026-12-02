/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.lang.ref.WeakReference;

/**
 * "Tải game từ đường dẫn": the one download the app runs at a time, from the player's "Tải" to the archive in
 * Download, checked ({@link AgvnGameJob}), and handed to "Thêm từ tệp nén" ({@link AgvnUnpackFlow}). The work is on
 * its own thread and goes on while the player is in another app ({@link AgvnGameDownloadService}); the library
 * shows it and what came of it when it is on screen ({@link #onResume}). Nothing starts but on the player's tap
 * ({@link AgvnGameLinkDialog}).
 */
public final class AgvnGameDownload {
    private static final String TAG = "AGVN";
    /** The archive that is downloaded and not yet unpacked (its path); the link of one that is not whole yet. */
    private static final String PREF_READY = "agvn_game_download_ready", PREF_LAST = "agvn_game_download_last";
    /** A link shared with the app waits this long at most for the library to come up. */
    private static final long PENDING_MS = 10 * 60 * 1000L;

    private static volatile AgvnGameJob job;
    private static volatile AgvnGameLink pending;
    private static volatile long pendingAt;
    private static WeakReference<MainActivity> library = new WeakReference<>(null);

    private AgvnGameDownload() {}

    static AgvnGameJob current() {
        return job;
    }

    static File folder() {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
    }

    /** A link the player shared with the app: the library asks about it when it is on screen. */
    static void hand(AgvnGameLink link) {
        pending = link;
        pendingAt = SystemClock.elapsedRealtime();
    }

    /** The player tapped "Tải". */
    static void start(Context context, AgvnGameLink link, AgvnGameLink.Info info) {
        Context app = context.getApplicationContext();
        File folder = folder();
        folder.mkdirs();
        AgvnGameJob j = new AgvnGameJob(link, info, folder);
        job = j;
        prefs(app).edit().putString(PREF_LAST, link.page()).apply();
        AgvnGameDownloadService.begin(app, j.file.getName(), j.cancel);
        new Thread(() -> {
            j.run(link.api(), (have, size) -> AgvnGameDownloadService.progress(app, (int) (have * 1000 / size)));
            if (j.error != null) Log.w(TAG, "game download failed", j.error);
            new Handler(Looper.getMainLooper()).post(() -> ended(app, j));
        }, "AgvnGameDownload").start();
    }

    /** On the main thread: the library shows what came of it, or a notification says so. */
    private static void ended(Context app, AgvnGameJob j) {
        SharedPreferences.Editor edit = prefs(app).edit();
        if (j.stage == AgvnGameJob.Stage.DONE) edit.putString(PREF_READY, j.file.getPath()).remove(PREF_LAST);
        edit.apply();
        MainActivity a = library.get();
        boolean shown = a != null && !a.isFinishing() && !a.isDestroyed()
                && a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
        String name = j.file.getName();
        boolean done = j.stage == AgvnGameJob.Stage.DONE;
        int told = done ? R.string.agvn_link_notif_done : R.string.agvn_link_notif_failed;
        AgvnGameDownloadService.end(app, shown || j.stage == AgvnGameJob.Stage.STOPPED ? null
                : app.getString(told, name));
        if (shown) finish(a);
    }

    /** The download is over and the library is on screen: unpack, or say why not. */
    private static void finish(MainActivity a) {
        AgvnGameJob j = job;
        if (j == null || !j.over()) return;
        job = null;
        AgvnGameProgress.dismiss();
        if (j.stage == AgvnGameJob.Stage.DONE) unpack(a, j.file);
        else if (j.stage == AgvnGameJob.Stage.FAILED) AgvnGameLinkDialog.failed(a, j);
        else AgvnGameLinkDialog.stopped(a, j);
    }

    private static void unpack(MainActivity a, File archive) {
        prefs(a).edit().remove(PREF_READY).apply();
        AgvnUnpackFlow.run(a, archive, null, games -> {
            if (games > 1) AgvnAddGameHost.show(a); // several games: the list to pick from
        });
    }

    /** The link of a download that is not whole yet, to go on with; null for none. */
    static String unfinished(Context ctx) {
        return prefs(ctx).getString(PREF_LAST, null);
    }

    static void forget(Context ctx) {
        prefs(ctx).edit().remove(PREF_LAST).apply();
    }

    /** The library is on screen. */
    public static void onResume(MainActivity a) {
        library = new WeakReference<>(a);
        if (a.isFinishing() || a.getIntent().getBooleanExtra("edit_input_controls", false)) return;
        AgvnGameLink shared = pending;
        pending = null;
        if (shared != null && SystemClock.elapsedRealtime() - pendingAt > PENDING_MS) shared = null;
        AgvnGameJob j = job;
        if (j != null) {
            if (j.over()) finish(a);
            else if (shared != null) AgvnGameLinkDialog.say(a, a.getString(R.string.agvn_link_running));
            else if (!j.hidden) AgvnGameProgress.show(a, j);
            return;
        }
        String ready = prefs(a).getString(PREF_READY, null);
        if (ready != null && shared == null) {
            File archive = new File(ready);
            if (archive.isFile() && AgvnOpenArchiveActivity.ready(a)) unpack(a, archive);
            else prefs(a).edit().remove(PREF_READY).apply();
        } else if (shared != null && AgvnOpenArchiveActivity.ready(a)) {
            AgvnGameLinkDialog.look(a, shared);
        } else if (shared == null) {
            AgvnNewArchive.onResume(a); // nothing of the app's own: an archive the browser just downloaded?
        }
    }

    private static SharedPreferences prefs(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx);
    }
}
