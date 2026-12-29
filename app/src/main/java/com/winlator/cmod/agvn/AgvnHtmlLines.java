/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.JavascriptInterface;

/** window.{@value #NAME}: assets/agvn/html-lines.js tells it the sentences of the game, for {@link AgvnReadFrame}. */
final class AgvnHtmlLines {
    static final String NAME = "AgvnLines", SCRIPT = "agvn/html-lines.js";

    private final AgvnHtmlActivity activity;

    AgvnHtmlLines(AgvnHtmlActivity activity) {
        this.activity = activity;
    }

    @JavascriptInterface
    public void said(String who, String what) {
        activity.runOnUiThread(() -> {
            if (activity.tools != null) activity.tools.frame.said(who, what, "");
        });
    }

    /** The game closed its message window. */
    @JavascriptInterface
    public void over() {
        activity.runOnUiThread(() -> {
            if (activity.tools != null) activity.tools.frame.over();
        });
    }
}
