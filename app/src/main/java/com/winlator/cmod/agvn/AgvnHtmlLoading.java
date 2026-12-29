/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.core.FileUtils;

/**
 * "Đang nạp game…" over a web game until it shows something (assets/agvn/html-loading.js): a heavy one is black for a
 * long while as its scripts and data load, and was taken for one that hangs. A small line at the foot of the screen,
 * which takes no touches; a game that is there within {@link #AFTER_MS} never shows it, and after {@link #MOST_MS} it goes
 * in any case, should the app misread the page. Also "Nạp lại game" of the menu ({@link #again}). On the UI thread.
 */
final class AgvnHtmlLoading {
    static final String SCRIPT = "agvn/html-loading.js";
    static final long AFTER_MS = 1_200, POLL_MS = 400, LONG_MS = 20_000, MOST_MS = 90_000;
    /** A page that has not answered by then is stuck in a script, and would not leave for its next one. */
    private static final long ANSWER_MS = 3_000;

    private final AgvnHtmlActivity activity;
    private final WebView web;
    private final String url, script;
    private final TextView line;
    private boolean waiting;
    /** Which wait this is: what an earlier one still has under way does nothing. */
    private int turn;

    /** {@code url}: the game's first page. */
    AgvnHtmlLoading(AgvnHtmlActivity activity, WebView web, String url) {
        this.activity = activity;
        this.web = web;
        this.url = url;
        script = FileUtils.readString(activity, SCRIPT);
        float dp = activity.getResources().getDisplayMetrics().density;
        line = new TextView(activity);
        line.setTextSize(14);
        line.setTextColor(Color.WHITE);
        line.setGravity(Gravity.CENTER);
        line.setPadding((int) (16 * dp), (int) (8 * dp), (int) (16 * dp), (int) (8 * dp));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xCC121216);
        bg.setCornerRadius(18 * dp);
        line.setBackground(bg);
        line.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins((int) (24 * dp), 0, (int) (24 * dp), (int) (24 * dp));
        activity.addContentView(line, lp);
    }

    /** A page of the game loads from now on. */
    void start() {
        if (script == null) return;
        int now = ++turn;
        waiting = true;
        later(now, AFTER_MS, () -> say(R.string.agvn_nc_load));
        later(now, LONG_MS, () -> say(R.string.agvn_nc_load_long));
        later(now, MOST_MS, this::stop);
        ask(now);
    }

    void stop() {
        waiting = false;
        line.setVisibility(View.GONE);
    }

    private void say(int text) {
        line.setText(text);
        line.setVisibility(View.VISIBLE);
    }

    private void ask(int now) {
        later(now, POLL_MS, () -> web.evaluateJavascript(script, shown -> {
            if (!waiting || now != turn) return;
            if ("true".equals(shown)) stop();
            else ask(now);
        }));
    }

    private void later(int now, long ms, Runnable what) {
        line.postDelayed(() -> {
            if (waiting && now == turn && !activity.isFinishing() && !activity.isDestroyed()) what.run();
        }, ms);
    }

    /** "Nạp lại game": from its first page, once the player has said yes. */
    void again() {
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_reload_title),
                activity.getString(R.string.agvn_nc_reload_detail),
                new AgvnWarningBar.Choice(R.string.agvn_html_keep_playing, null),
                new AgvnWarningBar.Choice(R.string.agvn_nc_reload_yes, this::reload));
    }

    private void reload() {
        boolean[] answered = new boolean[1];
        web.evaluateJavascript("window.__agvnLeaving=true", v -> {
            answered[0] = true;
            if (!activity.isDestroyed()) web.loadUrl(url);
        });
        start();
        line.postDelayed(() -> {
            if (answered[0] || activity.isFinishing() || activity.isDestroyed()) return;
            // stuck in a script that never ends: only the end of its process helps (AgvnHtmlActivity.onRenderProcessGone)
            if (Build.VERSION.SDK_INT >= 29 && web.getWebViewRenderProcess() != null) web.getWebViewRenderProcess().terminate();
        }, ANSWER_MS);
    }
}
