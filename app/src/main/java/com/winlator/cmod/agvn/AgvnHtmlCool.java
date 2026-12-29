/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebView;

import com.winlator.cmod.core.FileUtils;

import java.util.function.Consumer;

/**
 * "30 FPS, mát máy" of a web game ({@link AgvnLightCool}): assets/agvn/html-cool.js, which a page gets only once it is
 * asked for. On the UI thread.
 */
final class AgvnHtmlCool {
    static final String SCRIPT = "agvn/html-cool.js";
    /** An engine that is not there yet is asked again, this often and this many times. */
    private static final long AGAIN_MS = 1_000;
    private static final int TIMES = 30;

    private final AgvnHtmlActivity activity;
    private final WebView web;
    private String script;
    /** Which question is the last: an earlier one that waits for its engine is over. */
    private int turn;

    AgvnHtmlCool(AgvnHtmlActivity activity, WebView web) {
        this.activity = activity;
        this.web = web;
    }

    /** {@code can}: hears whether the game keeps its speed so. */
    void set(boolean on, Consumer<Boolean> can) {
        if (script == null) script = FileUtils.readString(activity, SCRIPT);
        if (script != null) ask(++turn, on, can, TIMES);
    }

    private void ask(int now, boolean on, Consumer<Boolean> can, int left) {
        if (now != turn || activity.isFinishing() || activity.isDestroyed()) return;
        web.evaluateJavascript(script + "\n;window.__agvnCool(" + on + ")", answer -> {
            if ("\"yes\"".equals(answer) || "\"no\"".equals(answer)) can.accept("\"yes\"".equals(answer));
            else if (on && left > 0) web.postDelayed(() -> ask(now, true, can, left - 1), AGAIN_MS);
        });
    }
}
