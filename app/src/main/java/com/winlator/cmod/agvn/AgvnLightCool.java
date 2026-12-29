/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

/**
 * "30 FPS, mát máy" of a "Chạy nhẹ" game: half the pictures for a cooler phone, the game as fast as before. Off until the
 * player switches it on, in the menu or on the heat warning, and kept for each game. Only for a runner that knows how
 * ({@link AgvnLightTools.Host#canCool}); an engine that counts time by its frames says no, and stays as it was.
 */
final class AgvnLightCool {
    static final int FPS = 30;
    /** By then an engine that says yes but steps once a frame has been found out (html-cool.js: 60 frames of it). */
    private static final long SURE_MS = 4_000;

    private final AgvnLightTools tools;
    private boolean on;

    AgvnLightCool(AgvnLightTools tools) {
        this.tools = tools;
        on = tools.prefs.cool(tools.game);
    }

    boolean on() {
        return on;
    }

    void set(boolean wanted) {
        on = wanted;
        tools.prefs.setCool(tools.game, wanted);
        loaded();
    }

    /** Switched just now, or the game has loaded, anew perhaps, with its own pace. */
    void loaded() {
        ask();
        if (on) tools.keys.postDelayed(this::ask, SURE_MS);
    }

    private void ask() {
        boolean wanted = on;
        tools.host.cool(wanted, can -> {
            if (can || !wanted || !on) return;
            on = false;
            tools.prefs.setCool(tools.game, false);
            AppUtils.showToast(tools.activity, R.string.agvn_nc_cool_no);
        });
    }
}
