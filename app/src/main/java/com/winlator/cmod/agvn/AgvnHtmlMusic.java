/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.function.Predicate;

/**
 * The music of an RPG Maker MZ game on "Chạy nhẹ" (assets/agvn/html-music.js, always there: it tells a long wait to the
 * log). {@link #EARLY}, a choice of its player ({@link AgvnHtmlChoices}), off until then: a long song begins as soon as its
 * first seconds are decoded. No phone has been measured with it yet. Pure Java.
 */
final class AgvnHtmlMusic {
    static final String EARLY = "music";

    private AgvnHtmlMusic() {}

    /** True for the game of first page {@code index} when its engine has the decoder that is used for it: MZ. */
    static boolean fits(File index) {
        File js = new File(index.getParentFile(), "js");
        return new File(js, "rmmz_core.js").isFile() && new File(js, "libs/vorbisdecoder.js").isFile();
    }

    /** The line before html-music.js; "" while it is not {@code on}. */
    static String script(Predicate<String> on) {
        return on.test(EARLY) ? "window.__agvnMusicEarly = true;\n" : "";
    }
}
