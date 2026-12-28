/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;

import com.winlator.cmod.widget.InputControlsView;

/**
 * "Tự ẩn phím ảo khi không chạm" in the in-game menu, off by default: with no finger on the screen for {@link #IDLE_MS}
 * the on-screen keys fade out, and the next touch, anywhere, brings them back. Winlator had cut its switch for it off
 * from the code, so it did nothing. The keys only turn transparent: a finger where a key is presses it, a gamepad keeps
 * its buttons, and whether the game has its keys on screen at all stays with "👁 Ẩn" on the bar. On the UI thread.
 */
public final class AgvnKeysFade {
    /** The setting. A new one: the keys of a player who once left the switch that did nothing on stay as they are. */
    public static final String PREF = "agvn_keys_fade";
    static final long IDLE_MS = 5000;
    private static final long ANIM_MS = 300;

    private final InputControlsView keys;
    private final Runnable fade = this::fade;
    private boolean on;

    public AgvnKeysFade(InputControlsView keys, boolean on) {
        this.keys = keys;
        set(on);
    }

    /** The switch in the menu. */
    public void set(boolean on) {
        this.on = on;
        show();
    }

    /** The keys show, and go again when nothing is touched from now on. */
    public void show() {
        show(IDLE_MS);
    }

    /** {@code event} reached the game's screen. */
    public void on(MotionEvent event) {
        long idle = idle(event.getActionMasked());
        if (on && idle != 0 && !AgvnMouseCursor.fromMouse(event.getSource(), event.getToolType(0))) show(idle);
    }

    /**
     * Milliseconds from the touch event {@code action} until the keys go: -1 with a finger down, when they stay however
     * long a key is held, 0 for an event that changes nothing about that.
     */
    static long idle(int action) {
        if (action == MotionEvent.ACTION_DOWN) return -1;
        return action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL ? IDLE_MS : 0;
    }

    private void show(long idle) {
        keys.removeCallbacks(fade);
        keys.animate().cancel();
        keys.setAlpha(1f);
        if (on && idle > 0) keys.postDelayed(fade, idle);
    }

    /** Not while the keys are edited or a dialog about them is open; the next touch counts again. */
    private void fade() {
        if (keys.hasWindowFocus() && !keys.isEditMode()) keys.animate().alpha(0f).setDuration(ANIM_MS).start();
    }
}
