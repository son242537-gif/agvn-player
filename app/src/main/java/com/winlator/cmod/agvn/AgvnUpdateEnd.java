/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.function.Consumer;

/**
 * What follows the update's download ({@link AgvnUpdateDownload}). A player who watched it gets Android's installer, as
 * before. One who sent it to the background, left the app or turned the screen off is told by a notification, and asked
 * when the library is on the screen, "Cài ngay" or "Để sau": nothing opens by itself over a game or another app. All of
 * it on the main thread.
 */
public final class AgvnUpdateEnd {
    /** The version whose APK is downloaded and checked and which the player has not been asked about. */
    static final String PREF_CODE = "agvn_update_ready_code", PREF_NAME = "agvn_update_ready_name";
    /** The library's screen, last seen resumed. */
    private static WeakReference<Activity> library = new WeakReference<>(null);
    /** What to say in the library of a download that failed out of sight. */
    private static Consumer<Activity> unsaid;
    /** The version the player was asked about since the app started. */
    private static int told;

    private AgvnUpdateEnd() {}

    /** The download is over: whole and checked ({@code why} null), cancelled, or failed. */
    static void ended(Context app, AgvnUpdateDownload run, Exception why) {
        AgvnUpdateInfo info = run.info;
        AgvnUpdateAsked.ended(prefs(app));
        Activity a = library.get();
        boolean here = a instanceof LifecycleOwner && !a.isFinishing()
                && ((LifecycleOwner) a).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
        boolean watched = here && AgvnUpdateBox.isOn(a);
        AgvnUpdateBox.dismiss();
        if (why != null && run.fetch.isCancelled()) {
            AgvnUpdateService.end(app, null);
            Toast.makeText(app, R.string.agvn_update_paused, Toast.LENGTH_LONG).show();
            return;
        }
        if (why == null && watched) {
            AgvnUpdateService.end(app, null);
            told = info.versionCode;
            AgvnUpdateInstall.install(a, run.apk, info.versionCode, AgvnUpdateRetry.preferSession(a));
            return;
        }
        if (why == null) prefs(app).edit().putInt(PREF_CODE, info.versionCode).putString(PREF_NAME, info.versionName).apply();
        else unsaid = screen -> failed(screen, info, why);
        AgvnUpdateService.end(app, here ? null : why == null ? app.getString(R.string.agvn_nc_update_ready_tap, info.versionName)
                : app.getString(R.string.agvn_update_failed, AgvnUpdateDialogs.reason(app, why)));
        if (here) say(a);
    }

    /** From the library's onResume: the running download's dialog again, or how it ended while the player was away. */
    public static void onResume(Activity activity) {
        library = new WeakReference<>(activity);
        AgvnUpdateDownload run = AgvnUpdateDownload.running();
        if (run != null) {
            if (!run.hidden && !AgvnUpdateBox.isOn(activity)) AgvnUpdateBox.show(activity);
            return;
        }
        say(activity);
        if (!AgvnUpdateAsked.cutOff(prefs(activity))) return;
        // after a crash it stays ended: should the download be what crashed the app, the app would crash again and again
        if (CrashRecorder.hasPendingCrash(activity)) AgvnUpdateAsked.ended(prefs(activity));
        else AgvnUpdateDialogs.goOn(activity);
    }

    /** The check has read {@code found}. True when its download was cut off with the app: it goes on, out of sight. */
    static boolean goesOn(Activity activity, AgvnUpdateInfo found, boolean manual) {
        if (AgvnUpdateDownload.running() != null || !AgvnUpdateAsked.goesOn(prefs(activity), found) || manual
                || !found.isNewerThan(AgvnUpdater.installedCode(activity))) return false;
        told = found.versionCode;
        AgvnUpdateInstall.start(activity, found, true);
        return true;
    }

    /** True when the player has been asked about {@code info} already: the daily check does not ask again over that. */
    static boolean told(AgvnUpdateInfo info) {
        return info.versionCode == told;
    }

    /** Says what the player has not heard yet, once: a version is ready to install, or why it is not. */
    private static void say(Activity a) {
        SharedPreferences prefs = prefs(a);
        int code = prefs.getInt(PREF_CODE, 0);
        String name = prefs.getString(PREF_NAME, "");
        Consumer<Activity> failure = unsaid;
        if (code <= 0 && failure == null) return;
        unsaid = null;
        prefs.edit().remove(PREF_CODE).remove(PREF_NAME).apply();
        AgvnUpdateService.forget(a);
        File apk = AgvnUpdater.apkFile(a, code);
        if (failure != null) {
            failure.accept(a);
        } else if (code > AgvnUpdater.installedCode(a) && apk.isFile()) {
            told = code;
            new AlertDialog.Builder(a)
                    .setTitle(a.getString(R.string.agvn_nc_update_ready, name))
                    .setMessage(R.string.agvn_nc_update_ready_ask)
                    .setPositiveButton(R.string.agvn_nc_update_install,
                            (d, w) -> AgvnUpdateInstall.install(a, apk, code, AgvnUpdateRetry.preferSession(a)))
                    .setNegativeButton(R.string.agvn_update_later, null)
                    .show();
        }
    }

    private static void failed(Activity a, AgvnUpdateInfo info, Exception why) {
        new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.agvn_update_failed, AgvnUpdateDialogs.reason(a, why)))
                .setPositiveButton(R.string.agvn_nc_update_again, (d, w) -> AgvnUpdateInstall.start(a, info))
                .setNegativeButton(R.string.agvn_close, null)
                .show();
    }

    private static SharedPreferences prefs(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx);
    }
}
