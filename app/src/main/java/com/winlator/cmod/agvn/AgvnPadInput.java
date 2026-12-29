/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.hardware.input.InputManager;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.GamepadState;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The real gamepads of a game, whose events pass here first: as the player set them in "Tay cầm" ({@link AgvnPadMap}) once
 * something was set there, else untouched. The {@link Game} is one Windows runs ({@link AgvnWinPad}) or a "Chạy nhẹ" one
 * ({@link AgvnLightPad}). On the UI thread.
 */
public final class AgvnPadInput implements InputManager.InputDeviceListener {
    interface Game {
        /** False for a game that gets the gamepad's events, without what the map took. */
        boolean takesPad();

        /** Gets the gamepad as the map leaves it, when {@link #takesPad}. */
        void pad(int device, GamepadState state);

        /** A key, a mouse button or a mouse move ({@code tilt}: how far) of the map, down or let go. */
        void key(Binding key, boolean down, float tilt);

        boolean offers(Binding target);

        /** What the gamepad was given in "Điều khiển"; null for none. */
        ExternalController bound(int device);

        void keep(String map);
    }

    static final class Pad {
        final ExternalController now = new ExternalController();
        final Set<Binding> held = EnumSet.noneOf(Binding.class);
        Map<Binding, Float> keys = new EnumMap<>(Binding.class);
    }

    /** What Android makes of a stick or d-pad no page and no engine takes. */
    private static final Binding[] ARROWS = {Binding.KEY_UP, Binding.KEY_RIGHT, Binding.KEY_DOWN, Binding.KEY_LEFT};

    final Game game;
    private final AgvnLightPrefs prefs;
    private final Map<Integer, Pad> pads = new HashMap<>();
    private AgvnPadMap map;
    private float dead;

    AgvnPadInput(Game game, AgvnLightPrefs prefs, String kept) {
        this.game = game;
        this.prefs = prefs;
        map = AgvnPadMap.parse(kept);
        dead = prefs.padDead();
    }

    /** No key stays down once the game's screen is behind another or a gamepad is unplugged. */
    AgvnPadInput watch(Activity activity) {
        InputManager devices = activity.getSystemService(InputManager.class);
        View screen = activity.getWindow().getDecorView();
        if (screen.hasWindowFocus()) devices.registerInputDeviceListener(this, null);
        screen.getViewTreeObserver().addOnWindowFocusChangeListener(front -> {
            devices.unregisterInputDeviceListener(this);
            if (front) devices.registerInputDeviceListener(this, null);
            else release();
        });
        return this;
    }

    /** The map as "Tay cầm" shows it: this game's own, else what "Điều khiển" gave a gamepad that is plugged in. */
    AgvnPadMap map() {
        if (!map.isEmpty()) return map;
        for (ExternalController pad : ExternalController.getControllers()) {
            if (game.bound(pad.getDeviceId()) != null) return map(pad.getDeviceId());
        }
        return map;
    }

    private AgvnPadMap map(int device) {
        ExternalController bound = map.isEmpty() ? game.bound(device) : null;
        if (bound == null || bound.getControllerBindingCount() == 0) return map;
        AgvnPadMap given = AgvnPadMap.of(bound);
        given.flip = map.flip;
        return given;
    }

    /** {@code changed}: as {@link #map} is to be in this game from now on. */
    void set(AgvnPadMap changed) {
        release();
        map = changed;
        game.keep(changed.format());
    }

    float dead() {
        return dead;
    }

    /** The dead zone is the gamepad's, not the game's: kept for every game. */
    void setDead(float dead) {
        this.dead = dead;
        prefs.setPadDead(dead);
    }

    private boolean idle() {
        return map.isEmpty() && !map.flip && !(dead > AgvnPadMap.DEAD);
    }

    /** A key event of the game's screen: true when it was a changed gamepad's, and is dealt with. */
    public boolean key(KeyEvent event) {
        Binding control = AgvnPadMap.of(event.getKeyCode());
        if (idle() || control == null || !AgvnInputDevices.gamepadKey(event)) return false;
        Pad pad = pads.computeIfAbsent(event.getDeviceId(), id -> new Pad());
        AgvnPadMap now = map(event.getDeviceId());
        if (event.getRepeatCount() == 0) {
            pad.now.updateStateFromKeyEvent(event);
            Map<Binding, Float> keys = new EnumMap<>(Binding.class);
            GamepadState out = through(now, pad, keys);
            if (game.takesPad()) game.pad(event.getDeviceId(), out);
            press(pad, keys);
        }
        return game.takesPad() || now.target(control) != control;
    }

    /** A joystick event of the game's screen; {@code rest}: the way it goes without a map. */
    public boolean motion(MotionEvent event, Predicate<MotionEvent> rest) {
        if (idle() || !ExternalController.isJoystickDevice(event) || !ExternalController.isGameController(event.getDevice()))
            return rest.test(event);
        Pad pad = pads.computeIfAbsent(event.getDeviceId(), id -> new Pad());
        AgvnPadMap now = map(event.getDeviceId());
        pad.now.updateStateFromMotionEvent(event);
        Map<Binding, Float> keys = new EnumMap<>(Binding.class);
        GamepadState out = through(now, pad, keys);
        boolean handled = game.takesPad();
        if (handled) {
            game.pad(event.getDeviceId(), out);
        } else {
            MotionEvent left = AgvnPadEvent.without(event, now, dead, out);
            handled = rest.test(left);
            left.recycle();
            if (now.changes(AgvnPadMap.LEFT) || now.changes(AgvnPadMap.DPAD)) {
                if (!handled) arrows(now, pad, keys);
                handled = true; // or Android makes arrows of what the map took too
            }
        }
        press(pad, keys);
        return handled;
    }

    private GamepadState through(AgvnPadMap now, Pad pad, Map<Binding, Float> keys) {
        GamepadState in = new GamepadState(), out = new GamepadState();
        in.copy(pad.now.state);
        now.sticks(in, dead);
        now.apply(in, pad.held, out, keys);
        return out;
    }

    /** A page that takes no gamepad: the d-pad and the left stick are arrows still, where the map left them alone. */
    private static void arrows(AgvnPadMap now, Pad pad, Map<Binding, Float> keys) {
        for (int first : new int[] {AgvnPadMap.LEFT, AgvnPadMap.DPAD}) {
            if (now.changes(first)) continue;
            for (int i = 0; i < 4; i++) if (pad.held.contains(AgvnPadMap.control(first + i))) keys.put(ARROWS[i], 1f);
        }
    }

    /** From the keys that were down to {@code now}: first what is let go, so that a mouse move turns round. */
    void press(Pad pad, Map<Binding, Float> now) {
        for (Binding key : pad.keys.keySet()) if (!now.containsKey(key)) game.key(key, false, 0);
        for (Map.Entry<Binding, Float> e : now.entrySet()) {
            if (!e.getValue().equals(pad.keys.get(e.getKey()))) game.key(e.getKey(), true, e.getValue());
        }
        pad.keys = now;
    }

    /** Lets go of every key a gamepad holds. */
    void release() {
        for (Pad pad : pads.values()) press(pad, new EnumMap<>(Binding.class));
        pads.clear();
    }

    @Override
    public void onInputDeviceRemoved(int device) {
        Pad pad = pads.remove(device);
        if (pad != null) press(pad, new EnumMap<>(Binding.class));
    }

    @Override
    public void onInputDeviceAdded(int device) {}

    @Override
    public void onInputDeviceChanged(int device) {}
}
