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
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.io.File;

/**
 * window.{@value #NAME} of an RPG Maker MV/MZ game: where the player was as they left it, kept in the app's own folder
 * ({@link AgvnHtmlResumeFile}), which no load screen, no "Xuất save" and no other game sees. assets/agvn/html-resume.js
 * hands it over when the game is left and is quiet; here it is asked for as well when the battery is nearly empty. The next
 * start offers it once. It is for a game that was ended by the phone or the app: one the player quits, having been asked,
 * leaves none.
 */
final class AgvnHtmlResume {
    static final String NAME = "AgvnResume";
    /** Percent: from here on, at each one lost. */
    static final int LOW = 10;

    private final Activity activity;
    private final WebView web;
    private final AgvnHtmlResumeFile file;
    private final File saves;
    /** The question on the screen, and whether it was answered. UI thread. */
    private View bar;
    private boolean answered;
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

    /** {@code key}: the game's own name among the web games ({@link AgvnHtmlGame#hostFor}); {@code saves}: its folder of saves. */
    AgvnHtmlResume(Activity activity, WebView web, String key, File saves) {
        this.activity = activity;
        this.web = web;
        this.saves = saves;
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

    /** The game is to end, by the app: where the player is now is kept first, when the page still answers. */
    void keep(Runnable then) {
        web.evaluateJavascript("window.__agvnResume&&window.__agvnResume.keep()", v -> then.run());
        web.postDelayed(then, 1000);
    }

    /** The screen is over. */
    void close() {
        file.close(false);
    }

    /** Asked by each page as it loads: "Nạp lại game" too, and a question of the page before is no more. */
    @JavascriptInterface
    public boolean has() {
        activity.runOnUiThread(() -> {
            hide();
            answered = false;
        });
        return file.stands(saves);
    }

    @JavascriptInterface
    public String read() {
        return file.read();
    }

    @JavascriptInterface
    public boolean write(String text) {
        return file.write(text);
    }

    /** Called again and again until the player has answered: a warning takes the place of the question. */
    @JavascriptInterface
    public void offer() {
        activity.runOnUiThread(this::ask);
    }

    /** The player started or loaded a game instead. */
    @JavascriptInterface
    public void over() {
        file.passed();
        activity.runOnUiThread(this::hide);
    }

    /** What was kept cannot be loaded. */
    @JavascriptInterface
    public void failed() {
        Log.w("AGVN", "the place kept in the game does not load");
        file.drop();
        activity.runOnUiThread(() -> AppUtils.showToast(activity, R.string.agvn_nc_resume_failed));
    }

    /** Takes the question away, and no other bar. */
    private void hide() {
        if (bar != null && bar.isAttachedToWindow()) AgvnWarningBar.hide(activity);
    }

    private void ask() {
        // a bar that is up: the question itself, or what the player has to answer first
        if (answered || activity.isFinishing() || activity.isDestroyed() || AgvnWarningBar.isUp(activity)) return;
        file.offered();
        String when = DateUtils.formatDateTime(activity, file.time(), DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE);
        bar = AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_resume_title),
                activity.getString(R.string.agvn_nc_resume_detail, when),
                new AgvnWarningBar.Choice(R.string.agvn_nc_resume_no, () -> {
                    answered = true;
                    file.drop();
                    web.evaluateJavascript("window.__agvnResume.no()", null);
                }),
                new AgvnWarningBar.Choice(R.string.agvn_nc_resume_yes, () -> {
                    answered = true;
                    web.evaluateJavascript("window.__agvnResume.load()", null);
                }));
    }
}
