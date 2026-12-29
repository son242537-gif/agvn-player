/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Color;
import android.webkit.WebView;

import com.winlator.cmod.core.FileUtils;

/**
 * The colour behind a page game that names none: black, as around a game, but white as on a PC once the page is found to
 * write in black on nothing (assets/agvn/html-paper.js). A small Twine or HTML story was a black screen. The page itself
 * is not changed.
 */
final class AgvnHtmlPaper {
    /** Milliseconds after the page loaded: a story may write its first words late. */
    private static final int[] LOOKS = {0, 1000, 3000, 8000};

    private AgvnHtmlPaper() {}

    /** {@code view} has loaded a page. */
    static void look(WebView view) {
        view.setBackgroundColor(Color.BLACK);
        String script = FileUtils.readString(view.getContext(), "agvn/html-paper.js"), url = view.getUrl();
        if (script == null || url == null) return;
        for (int after : LOOKS) view.postDelayed(() -> {
            if (!url.equals(view.getUrl())) return; // another page, which is looked at itself
            view.evaluateJavascript(script, white -> {
                if ("true".equals(white)) view.setBackgroundColor(Color.WHITE);
            });
        }, after);
    }
}
