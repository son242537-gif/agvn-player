/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.util.function.IntPredicate;

/**
 * The one download of an update, on a thread of its own that no screen owns: it goes on when the player leaves the app
 * or turns the screen off ({@link AgvnUpdateService}). {@link AgvnUpdateBox} shows it, {@link AgvnUpdateEnd} is
 * what follows it. Over mobile data only with the player's yes ({@link #mobileAgreed}), also when Wi-Fi is lost halfway.
 * It brings the patch for the installed version where there is one ({@link AgvnUpdatePatch}), else the whole APK.
 */
final class AgvnUpdateDownload implements AgvnUpdatePatch.Steps {
    /** The one that goes on now, or null. Main thread. */
    private static AgvnUpdateDownload running;

    final AgvnUpdateInfo info;
    final File apk;
    final AgvnUpdateFetch fetch;
    private final Context app;
    volatile boolean mobileAgreed;
    /** The player sent its box away with "Tải ở nền". Main thread. */
    boolean hidden;
    /** Of the patch or of the APK, whichever it brings; of the new APK while it is put together. */
    private volatile long have, size;
    private volatile boolean building, wholeInstead;

    private AgvnUpdateDownload(Context app, AgvnUpdateInfo info, AgvnUpdateInfo.Patch patch, File apk, boolean mobileAgreed) {
        this.app = app;
        this.info = info;
        this.apk = apk;
        this.mobileAgreed = mobileAgreed;
        this.size = patch != null ? patch.size : info.size;
        this.have = (patch != null ? AgvnUpdatePatch.file(apk) : apk).length();
        this.fetch = new AgvnUpdateFetch(() -> connected(app) && !waitsForWifi());
    }

    static AgvnUpdateDownload running() {
        return running;
    }

    /** Main thread, with the app on the screen; only while none is {@link #running}. */
    static AgvnUpdateDownload begin(Context context, AgvnUpdateInfo info, AgvnUpdateInfo.Patch patch, File apk,
            boolean mobileAgreed) {
        Context app = context.getApplicationContext();
        AgvnUpdateDownload it = running = new AgvnUpdateDownload(app, info, patch, apk, mobileAgreed);
        AgvnUpdateAsked.begun(PreferenceManager.getDefaultSharedPreferences(app), info.versionCode);
        AgvnUpdateService.begin(app, it);
        new Thread(() -> {
            Exception error = null;
            try {
                AgvnUpdater.download(app, info, patch, apk, it.fetch, it);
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

    @Override
    public void at(long have, long size) {
        show(have, size, false);
    }

    @Override
    public void building(long done, long size) {
        show(done, size, true);
    }

    /** The player agreed to a few MB of mobile data, not to hundreds: they are asked anew. */
    @Override
    public void wholeInstead(IOException why) {
        Log.w("AGVN", "the update's patch did not do, the whole APK is downloaded", why);
        wholeInstead = true;
        mobileAgreed = false;
        show(apk.length(), info.size, false);
    }

    private void show(long have, long size, boolean building) {
        this.building = building;
        this.size = size;
        this.have = have;
        AgvnUpdateService.progress(app, this);
    }

    /**
     * True when only mobile data is there and the player has not agreed to it; for the whole APK in the patch's place, of
     * which nobody has asked them, also on Wi-Fi that is paid by the byte.
     */
    boolean waitsForWifi() {
        return !mobileAgreed && (wholeInstead ? AgvnPartDialog.metered(app) : onMobile(app));
    }

    /**
     * The phone is on mobile data. Android counts Wi-Fi as paid by the byte as well when it is another phone's hotspot or
     * a VPN runs over it: worth a question before the download, but no Wi-Fi was lost there and none is waited for.
     */
    static boolean onMobile(Context ctx) {
        if (!AgvnPartDialog.metered(ctx)) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities net = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return net == null || !overWifi(net::hasTransport);
        } catch (RuntimeException e) {
            return true; // the phone does not say: better to ask
        }
    }

    /** {@code has}: NetworkCapabilities.hasTransport of a network; a VPN has that of the network it runs over too. */
    static boolean overWifi(IntPredicate has) {
        return has.test(NetworkCapabilities.TRANSPORT_WIFI) && !has.test(NetworkCapabilities.TRANSPORT_CELLULAR);
    }

    int permille() {
        long all = size;
        return (int) (Math.min(have, all) * 1000 / all);
    }

    /** What it is doing, for the box and the notification. */
    String words(Context ctx) {
        if (have >= size) return ctx.getString(R.string.agvn_update_verifying);
        if (building) return ctx.getString(R.string.agvn_nc_update_building);
        if (waitsForWifi()) return wholeInstead ? ctx.getString(R.string.agvn_nc_update_whole_wait, Formatter.formatShortFileSize(ctx, size))
                : ctx.getString(R.string.agvn_nc_update_wait_wifi);
        if (!connected(ctx)) return ctx.getString(R.string.agvn_nc_update_wait_network);
        return ctx.getString(R.string.agvn_part_progress, Formatter.formatShortFileSize(ctx, have),
                Formatter.formatShortFileSize(ctx, size));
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
