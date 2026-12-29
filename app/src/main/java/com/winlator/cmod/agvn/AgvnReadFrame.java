/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

/**
 * "Khung đọc" of a "Chạy nhẹ" game: the sentence on the game's screen again in large letters, in a frame at the top
 * ({@link AgvnReadFrameView}), with the ones before it to read back, copy or hear in the phone's voice. For each game, off
 * until the player turns it on in the menu, which has the row once the game showed a sentence: the engines that tell them
 * are Ren'Py ({@link AgvnRenpyLines}), RPG Maker MV/MZ and Tyrano ({@link AgvnHtmlLines}). UI thread.
 */
final class AgvnReadFrame {
    private static final int STEP = 2;
    /** The game goes from one message window to the next within this time. */
    private static final long OVER_MS = 1500;

    private final AgvnLightTools tools;
    private final Activity a;
    private final AgvnLines lines = new AgvnLines();
    private final Runnable shrink = this::shrink;
    private boolean on;
    /** The list is open; every new sentence is read aloud; the game's message window is closed. */
    private boolean list, aloud, over;
    /** The phone's voice was asked for something. */
    private boolean spoke;
    /** The game's translation, for the voice. */
    private String code = "";
    private AgvnReadFrameView view;

    AgvnReadFrame(AgvnLightTools tools) {
        this.tools = tools;
        a = tools.activity;
        on = tools.prefs.readFrame(tools.game);
    }

    /** Whether the menu has a row for it. */
    boolean offered() {
        return on || lines.last() != null;
    }

    boolean on() {
        return on;
    }

    void set(boolean on) {
        this.on = on;
        tools.prefs.setReadFrame(tools.game, on);
        if (!on) quiet();
        list = false;
        show();
    }

    /** The frame's ✕. */
    void off() {
        set(false);
        AppUtils.showToast(a, R.string.agvn_nc_lines_off_note);
    }

    /** The game shows {@code what}, said by {@code who} ("" for nobody known). */
    void said(String who, String what, String code) {
        tools.keys.removeCallbacks(shrink);
        String fresh = lines.add(who, what);
        boolean back = over;
        over = false;
        this.code = code;
        if (on && aloud && fresh != null) speak(fresh);
        if (!list && (fresh != null || back)) show(); // the player reads back: the list stays as it is
    }

    /** The game closed its message window: the frame leaves the picture free, but for its row of keys. */
    void over() {
        lines.over();
        tools.keys.removeCallbacks(shrink);
        tools.keys.postDelayed(shrink, OVER_MS);
    }

    private void shrink() {
        over = true;
        if (!list) show();
    }

    /** Back closes the list. */
    boolean back() {
        if (!list) return false;
        turnList();
        return true;
    }

    /** The app is left, or the game ends. */
    void onPause() {
        if (spoke) AgvnRenpyVoice.stop();
        if (spoke && a.isFinishing()) AgvnRenpyVoice.close();
    }

    void turnList() {
        list = !list;
        show();
    }

    void resize(boolean larger) {
        tools.prefs.setReadSize(tools.prefs.readSize() + (larger ? STEP : -STEP));
        show();
    }

    /** Read aloud from now on, the sentence up now first; or no more. */
    void turnAloud() {
        if (aloud) {
            quiet();
        } else {
            aloud = true;
            speak(lines.last().what);
        }
        show();
    }

    private void quiet() {
        aloud = false;
        if (spoke) AgvnRenpyVoice.stop();
    }

    void speak(String text) {
        spoke = true;
        AgvnRenpyVoice.screen = a;
        AgvnRenpyVoice.speak(text.replace('\n', ' '), code, 1);
    }

    /** {@code line} null: the latest. */
    void copy(AgvnLines.Line line) {
        String text = (line != null ? line : lines.last()).toString();
        a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("AGVN", text));
        AppUtils.showToast(a, R.string.agvn_nc_lines_copied);
    }

    private void show() {
        boolean shown = on && lines.last() != null;
        if (view == null && !shown) return;
        if (view == null) view = new AgvnReadFrameView(tools, this);
        if (!shown) view.hide();
        else if (list) view.list(lines.all(), tools.prefs.readSize(), aloud);
        else view.line(over ? null : lines.last(), tools.prefs.readSize(), aloud);
    }
}
