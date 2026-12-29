/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.ExternalControllerBinding;
import com.winlator.cmod.inputcontrols.GamepadState;

import org.junit.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** What a gamepad's buttons and sticks become in a game ("Tay cầm"). */
public class AgvnPadMapTest {
    private final Set<Binding> held = EnumSet.noneOf(Binding.class);
    private final GamepadState in = new GamepadState();
    private GamepadState out;

    private Map<Binding, Float> apply(AgvnPadMap map, float dead) {
        GamepadState s = new GamepadState();
        s.copy(in);
        map.sticks(s, dead);
        out = new GamepadState();
        Map<Binding, Float> keys = new EnumMap<>(Binding.class);
        map.apply(s, held, out, keys);
        return keys;
    }

    private static AgvnPadMap map(String text) {
        return AgvnPadMap.parse(text);
    }

    @Test
    public void nothingSetLeavesTheGamepadAsItIs() {
        for (int i = 0; i < 10; i += 3) in.setPressed(i, true);
        in.thumbLX = -0.4f;
        in.thumbLY = 1;
        in.thumbRX = 0.2f;
        in.thumbRY = -0.7f;
        in.triggerL = 0.1f;
        in.triggerR = 1;
        in.dpad[3] = true;
        assertTrue(apply(map(null), AgvnPadMap.DEAD).isEmpty());
        assertEquals(in.buttons, out.buttons);
        float[] was = {in.thumbLX, in.thumbLY, in.thumbRX, in.thumbRY, in.triggerL, in.triggerR};
        float[] is = {out.thumbLX, out.thumbLY, out.thumbRX, out.thumbRY, out.triggerL, out.triggerR};
        for (int i = 0; i < was.length; i++) assertEquals("axis " + i, was[i], is[i], 0);
        assertEquals(in.getDPadX(), out.getDPadX());
        assertEquals(in.getDPadY(), out.getDPadY());
    }

    @Test
    public void buttonsSwapAndBecomeKeysOrNothing() {
        AgvnPadMap map = map("GAMEPAD_BUTTON_A=GAMEPAD_BUTTON_B;GAMEPAD_BUTTON_B=GAMEPAD_BUTTON_A;"
                + "GAMEPAD_BUTTON_X=KEY_SPACE;GAMEPAD_BUTTON_Y=NONE;GAMEPAD_BUTTON_L1=GAMEPAD_BUTTON_L2");
        in.setPressed(ExternalController.IDX_BUTTON_A, true);
        assertTrue(apply(map, 0).isEmpty());
        assertTrue(out.isPressed(ExternalController.IDX_BUTTON_B));
        assertFalse(out.isPressed(ExternalController.IDX_BUTTON_A));
        in.setPressed(ExternalController.IDX_BUTTON_X, true);
        in.setPressed(ExternalController.IDX_BUTTON_Y, true);
        in.setPressed(ExternalController.IDX_BUTTON_L1, true);
        assertEquals(EnumSet.of(Binding.KEY_SPACE), apply(map, 0).keySet());
        assertEquals("only B, of A", 1 << ExternalController.IDX_BUTTON_B, out.buttons);
        assertEquals("L1 pulls L2 all the way", 1, out.triggerL, 0);
    }

    @Test
    public void aStickIsKeysPastHalfwayAndNotForItsTremor() {
        AgvnPadMap map = map("GAMEPAD_LEFT_THUMB_UP=KEY_W;GAMEPAD_LEFT_THUMB_RIGHT=KEY_D;GAMEPAD_LEFT_THUMB_DOWN=KEY_S;"
                + "GAMEPAD_LEFT_THUMB_LEFT=KEY_A");
        in.thumbLY = -0.45f;
        assertTrue(apply(map, 0).isEmpty());
        in.thumbLY = -0.55f;
        assertEquals(EnumSet.of(Binding.KEY_W), apply(map, 0).keySet());
        in.thumbLY = -0.4f;
        assertEquals("still down", EnumSet.of(Binding.KEY_W), apply(map, 0).keySet());
        in.thumbLX = 0.7f;
        in.thumbLY = -0.7f;
        assertEquals("aslant", EnumSet.of(Binding.KEY_W, Binding.KEY_D), apply(map, 0).keySet());
        assertEquals("the game's gamepad stands still", 0, out.thumbLX, 0);
        in.thumbLX = in.thumbLY = -0.2f;
        assertTrue(apply(map, 0).isEmpty());
    }

    @Test
    public void aStickMovesTheMouseAsFarAsItIsPushed() {
        AgvnPadMap map = map("GAMEPAD_RIGHT_THUMB_LEFT=MOUSE_MOVE_LEFT;GAMEPAD_RIGHT_THUMB_UP=MOUSE_MOVE_UP");
        in.thumbRX = -0.3f;
        assertEquals(0.3f, apply(map, 0).get(Binding.MOUSE_MOVE_LEFT), 0);
        in.thumbRX = 0;
        assertTrue(apply(map, 0).isEmpty());
    }

    @Test
    public void theDeadZoneHoldsAWornStickAndStartsSlowlyPastIt() {
        in.thumbLX = 0.28f;
        apply(map(null), 0.3f);
        assertEquals(0, out.thumbLX, 0);
        in.thumbLX = 0.31f;
        apply(map(null), 0.3f);
        assertTrue(out.thumbLX > 0 && out.thumbLX < 0.03f);
        in.thumbLX = 1;
        in.thumbLY = -1;
        apply(map(null), 0.3f);
        assertEquals("all the way is all the way", 1, out.thumbLX, 1e-6);
        assertEquals(-1, out.thumbLY, 1e-6);
    }

    @Test
    public void theRightStickLooksTheOtherWayUp() {
        in.thumbLY = in.thumbRY = -0.8f;
        apply(map("flip=1"), 0);
        assertEquals(0.8f, out.thumbRY, 0);
        assertEquals("not the one that walks", -0.8f, out.thumbLY, 0);
    }

    @Test
    public void whatIsKeptIsReadBack() {
        AgvnPadMap map = map(null);
        assertTrue(map.isEmpty());
        assertEquals("", map.format());
        map.set(Binding.GAMEPAD_BUTTON_A, Binding.KEY_ENTER);
        map.set(Binding.GAMEPAD_BUTTON_B, Binding.NONE);
        map.flip = true;
        AgvnPadMap back = map(map.format());
        assertEquals(Binding.KEY_ENTER, back.target(Binding.GAMEPAD_BUTTON_A));
        assertEquals(Binding.NONE, back.target(Binding.GAMEPAD_BUTTON_B));
        assertEquals(Binding.GAMEPAD_BUTTON_X, back.target(Binding.GAMEPAD_BUTTON_X));
        assertTrue(back.flip);
        back.set(Binding.GAMEPAD_BUTTON_A, Binding.GAMEPAD_BUTTON_A);
        back.set(Binding.GAMEPAD_BUTTON_B, Binding.GAMEPAD_BUTTON_B);
        assertTrue("as it was", back.isEmpty());
        assertTrue("a key a later version knows leaves its button as it is",
                map("GAMEPAD_BUTTON_A=KEY_LATER;KEY_A=KEY_B;;=;flip").isEmpty());
    }

    @Test
    public void whatDieuKhienGaveTheGamepadHoldsHereToo() {
        ExternalController pad = new ExternalController();
        bind(pad, KeyEvent.KEYCODE_BUTTON_A, Binding.KEY_SPACE);
        bind(pad, ExternalControllerBinding.AXIS_RZ_NEGATIVE, Binding.MOUSE_MOVE_UP);
        AgvnPadMap map = AgvnPadMap.of(pad);
        assertEquals(Binding.KEY_SPACE, map.target(Binding.GAMEPAD_BUTTON_A));
        assertEquals(Binding.MOUSE_MOVE_UP, map.target(Binding.GAMEPAD_RIGHT_THUMB_UP));
        assertEquals("nothing there is nothing in the game", Binding.NONE, map.target(Binding.GAMEPAD_BUTTON_B));
    }

    private static void bind(ExternalController pad, int keyCode, Binding binding) {
        ExternalControllerBinding b = new ExternalControllerBinding();
        b.setKeyCode(keyCode);
        b.setBinding(binding);
        pad.addControllerBinding(b);
    }

    @Test
    public void everyControlHasItsKeyCodeOrAxis() {
        Set<Binding> found = EnumSet.noneOf(Binding.class);
        for (int code = ExternalControllerBinding.AXIS_RZ_POSITIVE; code < 200; code++) {
            Binding b = AgvnPadMap.of(code);
            if (b != null) assertTrue(b.name(), found.add(b));
        }
        for (int i = 0; i < 24; i++) assertTrue(found.contains(AgvnPadMap.control(i)));
        assertNull(AgvnPadMap.of(KeyEvent.KEYCODE_BUTTON_MODE));
        assertEquals(Binding.GAMEPAD_BUTTON_R2, AgvnPadMap.control(AgvnPadMap.R2));
        assertEquals(Binding.GAMEPAD_LEFT_THUMB_UP, AgvnPadMap.control(AgvnPadMap.LEFT));
        assertEquals(Binding.GAMEPAD_RIGHT_THUMB_UP, AgvnPadMap.control(AgvnPadMap.RIGHT));
        assertEquals(Binding.GAMEPAD_DPAD_UP, AgvnPadMap.control(AgvnPadMap.DPAD));
    }
}
