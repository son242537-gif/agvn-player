/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.format.DateUtils;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.io.File;

/**
 * "Lưu nhanh" and "Tải nhanh" in the menu of an RPG Maker MV/MZ game: one place of the app's own for each game, beside
 * the one kept as the player leaves ({@link AgvnHtmlResume}) and as unseen by the game's load screen, so no save of the
 * player's is written over. assets/agvn/html-resume.js makes it in the text the engine saves, only where the game stands
 * still on its map and lets itself be saved, and brings it back as the game's load screen does. window.{@value #NAME}.
 */
final class AgvnHtmlQuick {
    static final String NAME = "AgvnQuick";

    private final Activity activity;
    private final WebView web;
    private final AgvnHtmlResumeFile file;

    AgvnHtmlQuick(Activity activity, WebView web, String key) {
        this.activity = activity;
        this.web = web;
        file = new AgvnHtmlResumeFile(new File(activity.getFilesDir(), "agvn/html-quick"), key);
        web.addJavascriptInterface(this, NAME);
    }

    void save() {
        page("save", () -> AppUtils.showToast(activity, R.string.agvn_nc_quick_saved), R.string.agvn_nc_read_no_save);
    }

    /** What was played since is lost, so the player is asked. */
    void load() {
        if (!file.exists()) {
            AppUtils.showToast(activity, R.string.agvn_nc_read_none);
            return;
        }
        String when = DateUtils.formatDateTime(activity, file.time(), DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE);
        AgvnBindingPicker.show(activity, new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setMessage(activity.getString(R.string.agvn_nc_quick_load_ask, when))
                .setPositiveButton(R.string.agvn_nc_key_load, (d, which) -> page("load", () -> {}, R.string.agvn_nc_read_no_load))
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }

    private void page(String what, Runnable done, int not) {
        web.evaluateJavascript("window.__agvnQuick?window.__agvnQuick." + what + "():'no'", answer -> {
            if ("\"ok\"".equals(answer)) done.run();
            else AppUtils.showToast(activity, not);
        });
    }

    @JavascriptInterface
    public String read() {
        return file.read();
    }

    @JavascriptInterface
    public boolean write(String text) {
        return file.write(text);
    }

    /** What was kept does not load; it stays, for the game may be at fault this once. */
    @JavascriptInterface
    public void failed() {
        Log.w("AGVN", "the quick save does not load");
        activity.runOnUiThread(() -> AppUtils.showToast(activity, R.string.agvn_nc_resume_failed));
    }
}
