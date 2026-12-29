/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.text.format.DateUtils;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.io.File;

/**
 * window.{@value #NAME} of an RPG Maker MV/MZ game: where the player was as they left it, kept in the app's own folder
 * ({@link AgvnHtmlResumeFile}), which no load screen, no "Xuất save" and no other game sees. assets/agvn/html-resume.js
 * hands it over when the game is left and is quiet; here it is asked for as well when the battery is nearly empty. The next
 * start offers it once. It is for a game that was ended by the phone: one the player quits, having been asked, leaves none.
 */
final class AgvnHtmlResume {
    static final String NAME = "AgvnResume";
    /** Percent: from here on, at each one lost. */
    static final int LOW = 10;

    private final Activity activity;
    private final WebView web;
    private final AgvnHtmlResumeFile file;
    private int lastPercent = 100;
    private boolean watching;
    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent i) {
            int percent = percent(i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), i.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
            boolean save = asks(percent, lastPercent, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0);
            lastPercent = percent;
            if (save) web.evaluateJavascript("window.__agvnResume&&window.__agvnResume.soon()", null);
        }
    };

    /** {@code key}: the game's own name among the web games ({@link AgvnHtmlGame#hostFor}). */
    AgvnHtmlResume(Activity activity, WebView web, String key) {
        this.activity = activity;
        this.web = web;
        file = new AgvnHtmlResumeFile(new File(activity.getFilesDir(), "agvn/html-resume"), key);
        web.addJavascriptInterface(this, NAME);
    }

    /** Percent of the battery; 100 when the phone does not say. */
    static int percent(int level, int scale) {
        return level < 0 || scale <= 0 ? 100 : 100 * level / scale;
    }

    static boolean asks(int percent, int last, boolean plugged) {
        return !plugged && percent <= LOW && percent != last;
    }

    /** The game is on the screen, or not. */
    void watch(boolean on) {
        if (on == watching) return;
        watching = on;
        if (on) activity.registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        else activity.unregisterReceiver(battery);
    }

    /** The player quits: there is nothing to go on with next time. */
    void quit() {
        file.close(true);
    }

    /** The screen is over. */
    void close() {
        file.close(false);
    }

    @JavascriptInterface
    public boolean has() {
        return file.exists();
    }

    @JavascriptInterface
    public String read() {
        return file.read();
    }

    @JavascriptInterface
    public boolean write(String text) {
        return file.write(text);
    }

    @JavascriptInterface
    public void offer() {
        activity.runOnUiThread(this::ask);
    }

    /** The player started or loaded a game instead. */
    @JavascriptInterface
    public void over() {
        activity.runOnUiThread(() -> AgvnWarningBar.hide(activity));
    }

    /** What was kept cannot be loaded. */
    @JavascriptInterface
    public void failed() {
        Log.w("AGVN", "the place kept in the game does not load");
        file.drop();
        activity.runOnUiThread(() -> AppUtils.showToast(activity, R.string.agvn_nc_resume_failed));
    }

    private void ask() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (AgvnWarningBar.isUp(activity)) { // after what the player has to answer first
            web.postDelayed(this::ask, 1000);
            return;
        }
        file.offered();
        String when = DateUtils.formatDateTime(activity, file.time(), DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE);
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_resume_title),
                activity.getString(R.string.agvn_nc_resume_detail, when),
                new AgvnWarningBar.Choice(R.string.agvn_nc_resume_no, () -> {
                    file.drop();
                    web.evaluateJavascript("window.__agvnResume.no()", null);
                }),
                new AgvnWarningBar.Choice(R.string.agvn_nc_resume_yes, () -> web.evaluateJavascript("window.__agvnResume.load()", null)));
    }
}
