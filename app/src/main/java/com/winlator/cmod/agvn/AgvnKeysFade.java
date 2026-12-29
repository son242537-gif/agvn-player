/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;
import android.view.View;

import com.winlator.cmod.inputcontrols.ControlElement;
import com.winlator.cmod.widget.InputControlsView;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * "Tự ẩn phím ảo khi không chạm" in the in-game menu, off by default: with no finger on the screen for {@link #IDLE_MS}
 * the on-screen keys fade out, and the next touch, anywhere, brings them back. Winlator had cut its switch for it off
 * from the code, so it did nothing; "Chạy nhẹ" games have a switch of their own ({@link AgvnLightPrefs#fade}). The keys
 * only turn transparent: a gamepad keeps its buttons, and whether the game has its keys on screen at all stays with
 * "👁 Ẩn" on the bar. A finger that lands on a button nobody sees only brings the keys back: a reader who taps to go on
 * would press "Tua". Arrows and sticks under it work at once. On the UI thread.
 */
public final class AgvnKeysFade {
    /** The setting. A new one: the keys of a player who once left the switch that did nothing on stay as they are. */
    public static final String PREF = "agvn_keys_fade";
    static final long IDLE_MS = 5000;
    private static final long ANIM_MS = 300;

    /** Whether the touch going on brought the keys back, and whether it did only that. Pure Java. */
    static final class Waking {
        private boolean gone, woke, only;

        void keys(boolean gone) {
            this.gone = gone;
        }

        /** The first finger of a touch lands; before the keys are shown for it. */
        void down(boolean finger) {
            woke = gone && finger;
        }

        /** True for a touch whose first finger landed on a button ({@code button}) that was not to be seen, until it ends. */
        boolean only(int action, boolean button) {
            if (action == MotionEvent.ACTION_DOWN) only = woke && button;
            return only;
        }
    }

    private final View keys;
    /** How opaque the keys are when they show. */
    private final DoubleSupplier full;
    private final BooleanSupplier edited;
    private final Runnable fade = this::fade;
    private final Waking waking = new Waking();
    private boolean on;

    /** The keys of a Windows game, which draw themselves with their own opacity. */
    public AgvnKeysFade(InputControlsView keys, boolean on) {
        this(keys, () -> 1, keys::isEditMode, on);
        keys.agvnFade = this;
    }

    AgvnKeysFade(View keys, DoubleSupplier full, BooleanSupplier edited, boolean on) {
        this.keys = keys;
        this.full = full;
        this.edited = edited;
        set(on);
    }

    /** The switch in the menu. */
    public void set(boolean on) {
        this.on = on;
        show();
    }

    boolean on() {
        return on;
    }

    /** The keys show, and go again when nothing is touched from now on. */
    public void show() {
        show(IDLE_MS);
    }

    /** {@code event} reached the game's screen. */
    public void on(MotionEvent event) {
        long idle = idle(event.getActionMasked());
        boolean mouse = AgvnMouseCursor.fromMouse(event.getSource(), event.getToolType(0));
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) waking.down(!mouse);
        if (on && idle != 0 && !mouse) show(idle);
    }

    /** {@code event} reached the keys of a Windows game: true when it is not for them, nor for the game. */
    public boolean takes(MotionEvent event, InputControlsView view) {
        boolean button = false;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && waking.woke && view.isShowTouchscreenControls()
                && !view.isEditMode() && view.getProfile() != null) {
            for (ControlElement e : AgvnKeyTouch.under(view.getProfile().getElements(), event.getX(), event.getY()))
                button |= e.getType() == ControlElement.Type.BUTTON;
        }
        return waking.only(event.getActionMasked(), button);
    }

    /** The touch going on brought the keys back. */
    boolean woke() {
        return waking.woke;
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
        waking.keys(false);
        keys.removeCallbacks(fade);
        keys.animate().cancel();
        keys.setAlpha((float) full.getAsDouble());
        if (on && idle > 0) keys.postDelayed(fade, idle);
    }

    /** Not while the keys are edited or a dialog about them is open; the next touch counts again. */
    private void fade() {
        if (!keys.hasWindowFocus() || edited.getAsBoolean()) return;
        waking.keys(true);
        keys.animate().alpha(0f).setDuration(ANIM_MS).start();
    }
}
