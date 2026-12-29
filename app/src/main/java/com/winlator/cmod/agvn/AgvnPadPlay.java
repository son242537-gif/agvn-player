/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.hardware.input.InputManager;
import android.view.KeyEvent;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.inputcontrols.ExternalController;

/**
 * A game played with a gamepad: at the first button of a real one the on-screen keys go off the screen and out of the
 * fingers' way, with a line that says so, and they come back when the last gamepad is unplugged. The key set stays the
 * game's, because a gamepad bound to keys works through it. The player's own pick goes first: keys hidden with [👁 Ẩn]
 * stay hidden, and keys shown with [👁 Hiện] while a gamepad is plugged in stay on the screen with it in this game,
 * until [👁 Ẩn]. For games run by Windows ({@link AgvnControlsBar}) and "Chạy nhẹ" ones ({@link AgvnLightTools}).
 * On the UI thread.
 */
public final class AgvnPadPlay implements InputManager.InputDeviceListener {
    /** Shortcut extra "1": the player keeps this game's keys on the screen with a gamepad. */
    static final String EXTRA = "agvnPadKeys";

    /** The on-screen keys of a game. */
    interface Keys {
        /** On the screen, and not being edited. */
        boolean shown();

        /** Off the screen, for the gamepad {@code device}; or back on it, when no gamepad is left. */
        void away(boolean away, int device);

        /** Remembers for the game whether its keys stay on the screen with a gamepad. */
        void keep(boolean keep);
    }

    private final Keys keys;
    private boolean kept, away;

    AgvnPadPlay(Keys keys, boolean kept) {
        this.keys = keys;
        this.kept = kept;
    }

    /** The keys are off the screen for a gamepad. */
    public boolean away() {
        return away;
    }

    /** A key event of the game's screen, before the game gets it. The phone's own keys are no gamepad (AgvnGamepadCheck). */
    public void on(KeyEvent event, Context context) {
        if (away || kept || event.getAction() != KeyEvent.ACTION_DOWN || !KeyEvent.isGamepadButton(event.getKeyCode())
                || !ExternalController.isGameController(event.getDevice())) return;
        if (button(event.getDeviceId())) AppUtils.showToast(context, R.string.agvn_nc_pad_keys_away);
    }

    /** A button of the gamepad {@code device}: true when the keys go now. */
    boolean button(int device) {
        if (away || kept || !keys.shown()) return false;
        away = true;
        keys.away(true, device);
        return true;
    }

    /** A gamepad is gone; {@code left}: another one is still plugged in. */
    void unplugged(boolean left) {
        if (!away || left) return;
        away = false;
        keys.away(false, -1);
    }

    /** The keys were shown, hidden or edited in another way: a gamepad's next button takes shown ones away again. */
    public void over() {
        away = false;
    }

    /** The player pressed [👁]. */
    void picked(boolean show) {
        picked(show, !ExternalController.getControllers().isEmpty());
    }

    void picked(boolean show, boolean plugged) {
        away = false;
        if (kept == (show && plugged)) return;
        kept = !kept;
        keys.keep(kept);
    }

    /** The screen of a "Chạy nhẹ" game is in front, or not; a gamepad may have been unplugged in between. */
    void watch(Context context, boolean on) {
        InputManager devices = context.getSystemService(InputManager.class);
        devices.unregisterInputDeviceListener(this);
        if (!on) return;
        devices.registerInputDeviceListener(this, null);
        onInputDeviceRemoved(-1);
    }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        if (away) unplugged(!ExternalController.getControllers().isEmpty());
    }

    @Override
    public void onInputDeviceAdded(int deviceId) {}

    @Override
    public void onInputDeviceChanged(int deviceId) {}
}
