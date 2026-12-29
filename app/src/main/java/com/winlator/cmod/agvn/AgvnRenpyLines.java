/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import org.renpy.android.PythonSDLActivity;

/**
 * The sentences of a Ren'Py game, for {@link AgvnReadFrame}: app/src/main/renpy/agvn_reading.py calls {@link #said} by
 * name as one comes up, on Ren'Py's thread.
 */
public final class AgvnRenpyLines {
    private AgvnRenpyLines() {}

    /** {@code code}: the game's translation ("vi"), "" for none, as in {@link AgvnRenpyVoice#speak}. */
    public static void said(String who, String what, String code) {
        Activity activity = PythonSDLActivity.mActivity;
        if (!(activity instanceof AgvnRenpyActivity)) return;
        activity.runOnUiThread(() -> {
            AgvnLightTools tools = ((AgvnRenpyActivity) activity).tools;
            if (tools != null) tools.frame.said(who, what, code);
        });
    }
}
