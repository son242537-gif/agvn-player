/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The words in the message window of an RPG Maker MV/MZ game on "Chạy nhẹ", three choices of its player, all off until
 * then ({@link AgvnHtmlChoices}): lines too long for the window go on in the next one, larger letters, the phone's font
 * (assets/agvn/html-writing.js). For a translation whose lines run over the edge. Pure Java.
 */
final class AgvnHtmlWriting {
    static final String WRAP = "wrap", SIZE = "size", FONT = "font", SCRIPT = "agvn/html-writing.js";

    private AgvnHtmlWriting() {}

    /** The script for what is {@code on}, before the game's own; "" when nothing is; {@code read}: an asset's text or null. */
    static String script(Predicate<String> on, UnaryOperator<String> read) {
        boolean wrap = on.test(WRAP), size = on.test(SIZE), font = on.test(FONT);
        String js = wrap || size || font ? read.apply(SCRIPT) : null;
        return js == null ? "" : "window.__agvnWriting = {wrap: " + wrap + ", size: " + size + ", font: " + font + "};\n" + js + "\n";
    }

    /** The choices of a game with {@code plugins} (on or not) go to {@code keys}, their words to {@code words}. */
    static void rows(List<String> plugins, List<String> keys, List<Integer> words) {
        if (!AgvnHtmlPlugins.wraps(plugins)) { // else the game breaks its lines by itself, for its own letters
            keys.add(WRAP);
            words.add(R.string.agvn_nc_words_wrap);
            keys.add(SIZE);
            words.add(R.string.agvn_nc_words_size);
        }
        keys.add(FONT);
        words.add(R.string.agvn_nc_words_font);
    }
}
