/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Several PC keys on one on-screen button, all down while it is held ("Ctrl+S"): the key editor adds one to those the
 * button has ({@link AgvnKeyboardPicker}). Shift, Ctrl and Alt go down first, or the game would get the other key alone.
 */
final class AgvnKeyChord {
    /** As many as a button of Winlator's own editor. */
    static final int MOST = 4;

    private AgvnKeyChord() {}

    /** The keys {@code button} presses; none when another key cannot join them (a gamepad's button, moving the mouse). */
    static List<Binding> of(ControlElement button) {
        List<Binding> keys = new ArrayList<>();
        for (int i = 0; i < button.getBindingCount(); i++) {
            Binding key = button.getBindingAt(i);
            if (key == Binding.NONE || keys.contains(key)) continue;
            if (!AgvnBindingLabels.offered(key)) return new ArrayList<>();
            keys.add(key);
        }
        return button.isMouseMoveMode() ? new ArrayList<>() : keys;
    }

    /** {@code keys} and {@code key}, in the order they go down. */
    static List<Binding> with(List<Binding> keys, Binding key) {
        List<Binding> held = new ArrayList<>(), others = new ArrayList<>(), all = new ArrayList<>(keys);
        if (!all.contains(key) && all.size() < MOST) all.add(key);
        for (Binding b : all) (holds(b) ? held : others).add(b);
        held.addAll(others);
        return held;
    }

    private static boolean holds(Binding key) {
        switch (key) {
            case KEY_SHIFT_L: case KEY_SHIFT_R: case KEY_CTRL_L: case KEY_CTRL_R: case KEY_ALT_L: case KEY_ALT_R:
                return true;
            default:
                return false;
        }
    }

    /** {@code button} presses {@code key} too. Its name goes along when it is that of the keys; the player's own stays. */
    static void add(Context ctx, ControlElement button, Binding key) {
        List<Binding> before = of(button), after = with(before, key);
        boolean named = button.getText().isEmpty() || button.getText().equals(face(ctx, before));
        for (int i = 0; i < Math.max(after.size(), button.getBindingCount()); i++)
            button.setBindingAt(i, i < after.size() ? after.get(i) : Binding.NONE);
        if (named) button.setText(face(ctx, after));
    }

    /** "Ctrl+S". */
    static String face(Context ctx, List<Binding> keys) {
        List<String> names = new ArrayList<>();
        for (Binding key : keys) names.add(AgvnBindingLabels.faceText(ctx, key));
        return String.join("+", names);
    }
}
