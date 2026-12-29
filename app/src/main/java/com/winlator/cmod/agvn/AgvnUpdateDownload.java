/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.util.Log;

import com.winlator.cmod.R;

import java.io.File;

/**
 * The one download of an update, on a thread of its own that no screen owns: it goes on when the player leaves the app
 * or turns the screen off ({@link AgvnUpdateService}). {@link AgvnUpdateBox} shows it, {@link AgvnUpdateEnd} is
 * what follows it. Over mobile data only with the player's yes ({@link #mobileAgreed}), also when Wi-Fi is lost halfway.
 */
final class AgvnUpdateDownload {
    /** The one that goes on now, or null. Main thread. */
    private static AgvnUpdateDownload running;

    final AgvnUpdateInfo info;
    final File apk;
    final AgvnUpdateFetch fetch;
    private final Context app;
    volatile boolean mobileAgreed;
    /** The player sent its box away with "Tải ở nền". Main thread. */
    boolean hidden;
    private volatile long have;

    private AgvnUpdateDownload(Context app, AgvnUpdateInfo info, File apk, boolean mobileAgreed) {
        this.app = app;
        this.info = info;
        this.apk = apk;
        this.mobileAgreed = mobileAgreed;
        this.have = apk.length();
        this.fetch = new AgvnUpdateFetch(() -> connected(app) && !waitsForWifi());
    }

    static AgvnUpdateDownload running() {
        return running;
    }

    /** Main thread, with the app on the screen; only while none is {@link #running}. */
    static AgvnUpdateDownload begin(Context context, AgvnUpdateInfo info, File apk, boolean mobileAgreed) {
        Context app = context.getApplicationContext();
        AgvnUpdateDownload it = running = new AgvnUpdateDownload(app, info, apk, mobileAgreed);
        AgvnUpdateService.begin(app, it);
        new Thread(() -> {
            Exception error = null;
            try {
                AgvnUpdater.download(app, info, apk, it.fetch, (have, size) -> {
                    it.have = have;
                    AgvnUpdateService.progress(app, it);
                });
            } catch (Exception e) {
                Log.w("AGVN", "update download ended", e);
                error = e;
            }
            Exception failed = error;
            new Handler(Looper.getMainLooper()).post(() -> {
                running = null;
                AgvnUpdateEnd.ended(app, it, failed);
            });
        }, "AgvnUpdateDownload").start();
        return it;
    }

    /** True when only mobile data is there and the player has not agreed to it. */
    boolean waitsForWifi() {
        return !mobileAgreed && AgvnPartDialog.metered(app);
    }

    int permille() {
        return (int) (Math.min(have, info.size) * 1000 / info.size);
    }

    /** What it is doing, for the box and the notification. */
    String words(Context ctx) {
        if (have >= info.size) return ctx.getString(R.string.agvn_update_verifying);
        if (waitsForWifi()) return ctx.getString(R.string.agvn_nc_update_wait_wifi);
        if (!connected(ctx)) return ctx.getString(R.string.agvn_nc_update_wait_network);
        return ctx.getString(R.string.agvn_part_progress, Formatter.formatShortFileSize(ctx, have),
                Formatter.formatShortFileSize(ctx, info.size));
    }

    private static boolean connected(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo net = cm == null ? null : cm.getActiveNetworkInfo();
            return cm == null || net != null && net.isConnected();
        } catch (RuntimeException e) {
            return true; // the phone does not say: the download finds out
        }
    }
}
