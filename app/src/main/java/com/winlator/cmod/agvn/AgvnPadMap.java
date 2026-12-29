/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.KeyEvent;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.ExternalControllerBinding;
import com.winlator.cmod.inputcontrols.GamepadState;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * What the controls of a real gamepad do in one game, as the player set them in "Tay cầm" ({@link AgvnPadDialog}): each
 * of its 24 ({@code GAMEPAD_...} of Binding: buttons, and the four ways of the sticks and the d-pad) is itself, another
 * one, a key or a mouse button, the mouse moving, or nothing; and whether the right stick looks up when pulled down.
 * Pure Java (JVM-testable).
 */
final class AgvnPadMap {
    /** Shortcut extra: "GAMEPAD_BUTTON_A=KEY_SPACE;flip=1". */
    static final String EXTRA = "agvnPad";
    /** The part of a stick's way the app takes for none (ControlElement.STICK_DEAD_ZONE); the player may ask for more. */
    static final float DEAD = 0.15f, MOST_DEAD = 0.6f;
    /** A stick or trigger that presses a key: pushed this far, and let go once back here, or its tremor would tap it. */
    static final float ON = 0.5f, OFF = 0.35f;
    static final int BUTTONS = 12;
    private static final int FIRST = Binding.GAMEPAD_BUTTON_A.ordinal(), COUNT = 24;
    static final int L2 = 10, R2 = 11, LEFT = 12, RIGHT = 16, DPAD = 20;

    private final Map<Binding, Binding> targets = new EnumMap<>(Binding.class);
    /** The right stick's up and down are swapped. */
    boolean flip;

    /** Control {@code i}: the buttons as in ExternalController.IDX_BUTTON_*, then each way of {@link #LEFT}, {@link #RIGHT}, {@link #DPAD}: up, right, down, left. */
    static Binding control(int i) {
        return Binding.values()[FIRST + i];
    }

    static int index(Binding control) {
        return control.ordinal() - FIRST;
    }

    /** The four ways of the stick or d-pad that begins at {@code first}. */
    static Binding[] ways(int first) {
        return new Binding[] {control(first), control(first + 1), control(first + 2), control(first + 3)};
    }

    /** The control a key event's key code, or an axis of ExternalControllerBinding, is; null for none. */
    static Binding of(int keyCode) {
        int button = ExternalController.getButtonIdxByKeyCode(keyCode);
        if (button >= 0) return control(button);
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return Binding.GAMEPAD_DPAD_UP;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return Binding.GAMEPAD_DPAD_RIGHT;
            case KeyEvent.KEYCODE_DPAD_DOWN: return Binding.GAMEPAD_DPAD_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return Binding.GAMEPAD_DPAD_LEFT;
            case ExternalControllerBinding.AXIS_Y_NEGATIVE: return Binding.GAMEPAD_LEFT_THUMB_UP;
            case ExternalControllerBinding.AXIS_X_POSITIVE: return Binding.GAMEPAD_LEFT_THUMB_RIGHT;
            case ExternalControllerBinding.AXIS_Y_POSITIVE: return Binding.GAMEPAD_LEFT_THUMB_DOWN;
            case ExternalControllerBinding.AXIS_X_NEGATIVE: return Binding.GAMEPAD_LEFT_THUMB_LEFT;
            case ExternalControllerBinding.AXIS_RZ_NEGATIVE: return Binding.GAMEPAD_RIGHT_THUMB_UP;
            case ExternalControllerBinding.AXIS_Z_POSITIVE: return Binding.GAMEPAD_RIGHT_THUMB_RIGHT;
            case ExternalControllerBinding.AXIS_RZ_POSITIVE: return Binding.GAMEPAD_RIGHT_THUMB_DOWN;
            case ExternalControllerBinding.AXIS_Z_NEGATIVE: return Binding.GAMEPAD_RIGHT_THUMB_LEFT;
            default: return null;
        }
    }

    /** What {@link #format} wrote; the rest of a text that cannot be read is left out. */
    static AgvnPadMap parse(String kept) {
        AgvnPadMap map = new AgvnPadMap();
        for (String part : kept != null ? kept.split(";") : new String[0]) {
            String[] pair = part.split("=");
            if (part.equals("flip=1")) map.flip = true;
            if (pair.length != 2) continue;
            Binding control = Binding.fromString(pair[0]), target = Binding.fromString(pair[1]);
            boolean known = target != Binding.NONE || pair[1].equals(Binding.NONE.name());
            if (control.isGamepad() && known) map.set(control, target);
        }
        return map;
    }

    /** The bindings given to {@code pad} in "Điều khiển": what has none there does nothing in the game, and here. */
    static AgvnPadMap of(ExternalController pad) {
        AgvnPadMap map = new AgvnPadMap();
        for (int i = 0; i < COUNT; i++) map.set(control(i), Binding.NONE);
        for (int i = 0; i < pad.getControllerBindingCount(); i++) {
            ExternalControllerBinding bound = pad.getControllerBindingAt(i);
            Binding control = of(bound.getKeyCode());
            if (control != null) map.set(control, bound.getBinding());
        }
        return map;
    }

    /** "" for a gamepad as it is. */
    String format() {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<Binding, Binding> e : targets.entrySet()) {
            text.append(e.getKey().name()).append('=').append(e.getValue().name()).append(';');
        }
        return flip ? text + "flip=1" : text.toString();
    }

    /** What {@code control} does; itself when it was not changed. */
    Binding target(Binding control) {
        return targets.getOrDefault(control, control);
    }

    void set(Binding control, Binding target) {
        if (control == target) targets.remove(control);
        else targets.put(control, target);
    }

    /** No control was changed. */
    boolean isEmpty() {
        return targets.isEmpty();
    }

    /** One of the four ways at {@code first} was changed. */
    boolean changes(int first) {
        for (Binding way : ways(first)) if (targets.containsKey(way)) return true;
        return false;
    }

    boolean changed(int control) {
        return targets.containsKey(control(control));
    }

    /** How far {@code control} is pushed, 0 to 1. */
    static float value(GamepadState s, Binding control) {
        int i = index(control);
        switch (i) {
            case L2: return s.triggerL;
            case R2: return s.triggerR;
            case LEFT: return Math.max(0, -s.thumbLY);
            case LEFT + 1: return Math.max(0, s.thumbLX);
            case LEFT + 2: return Math.max(0, s.thumbLY);
            case LEFT + 3: return Math.max(0, -s.thumbLX);
            case RIGHT: return Math.max(0, -s.thumbRY);
            case RIGHT + 1: return Math.max(0, s.thumbRX);
            case RIGHT + 2: return Math.max(0, s.thumbRY);
            case RIGHT + 3: return Math.max(0, -s.thumbRX);
            default: return i < BUTTONS ? s.isPressed(i) ? 1 : 0 : s.dpad[i - DPAD] ? 1 : 0;
        }
    }

    /** The player's dead zone and {@link #flip} on the sticks of {@code s}; one within it stands, and starts slowly past it. */
    void sticks(GamepadState s, float dead) {
        float left = still(s.thumbLX, s.thumbLY, dead), right = still(s.thumbRX, s.thumbRY, dead);
        s.thumbLX *= left;
        s.thumbLY *= left;
        s.thumbRX *= right;
        s.thumbRY *= flip ? -right : right;
    }

    private static float still(float x, float y, float dead) {
        if (!(dead > DEAD)) return 1;
        float far = Math.min(1, (float) Math.hypot(x, y));
        return far <= dead ? 0 : (far - dead) / (1 - dead) / far;
    }

    /**
     * The gamepad {@code in} (its sticks as {@link #sticks} left them) through the map: the one the game is given goes to
     * {@code out}, and the keys, mouse buttons and mouse moves held, each with how far it is pushed, to {@code keys}.
     * {@code held}: the controls that are down, from one call to the next.
     */
    void apply(GamepadState in, Set<Binding> held, GamepadState out, Map<Binding, Float> keys) {
        float[] to = new float[COUNT];
        for (int i = 0; i < COUNT; i++) {
            Binding control = control(i), target = target(control);
            float v = value(in, control);
            boolean down = v >= (held.contains(control) ? OFF : ON);
            if (down) held.add(control);
            else held.remove(control);
            if (target.isGamepad()) {
                int t = index(target);
                boolean pushed = t >= L2 && t < DPAD; // a trigger or a stick, which has more than down and up
                to[t] = Math.max(to[t], pushed ? v : down ? 1 : 0);
            } else if (target.isMouseMove() ? v > 0 : down && target != Binding.NONE) {
                keys.merge(target, target.isMouseMove() ? v : 1f, Math::max);
            }
        }
        for (int i = 0; i < L2; i++) out.setPressed(i, to[i] > 0);
        out.triggerL = to[L2];
        out.triggerR = to[R2];
        out.thumbLX = to[LEFT + 1] - to[LEFT + 3];
        out.thumbLY = to[LEFT + 2] - to[LEFT];
        out.thumbRX = to[RIGHT + 1] - to[RIGHT + 3];
        out.thumbRY = to[RIGHT + 2] - to[RIGHT];
        for (int i = 0; i < 4; i++) out.dpad[i] = to[DPAD + i] > 0;
    }
}
