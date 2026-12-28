/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.xserver.XKeycode;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class AgvnInputHoldTest {
    private static final long PRESS = 10_000, FRAMES = 500, DRAWING = 9_990, IDLE = 1_000;
    private static final int SHIFT = XKeycode.KEY_SHIFT_L.id, CTRL = XKeycode.KEY_CTRL_R.id, X = XKeycode.KEY_X.id,
            I = XKeycode.KEY_I.id, CLICK = -1;

    @Test
    public void aZeroMsTapIsHeldAtLeast60Ms() {
        // 01/10: adb's 0 ms tap never advanced a Unity visual novel, a 150 ms hold always did
        assertEquals(60, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS, FRAMES, DRAWING));
        assertEquals(53, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 7, FRAMES, DRAWING));
    }

    @Test
    public void andUntilTheGameHasDrawnTwoFrames() {
        assertEquals("one frame so far: look again soon", 8,
                AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 70, FRAMES + 1, PRESS + 60));
        assertEquals(0, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 70, FRAMES + 2, PRESS + 65));
        assertEquals("a slow game (10 FPS) gets its two frames", 8,
                AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 150, FRAMES + 1, PRESS + 100));
    }

    @Test
    public void aGameThatDrawsNothingWaitsOnlyForTheTime() {
        // loading, or a program that does not draw through the Present extension (the Wine desktop)
        assertEquals(0, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 60, FRAMES, IDLE));
        assertEquals(30, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 30, FRAMES, IDLE));
    }

    @Test
    public void neverLongerThan250Ms() {
        // a longer hold could read as a long press
        assertEquals(0, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 250, FRAMES + 1, PRESS + 240));
        assertEquals(0, AgvnInputHold.waitMs(PRESS, FRAMES, PRESS + 900, FRAMES, PRESS + 890));
    }

    @Test
    public void aModifierGoesUpBeforeTheNextPress() {
        // 29/12: "Xin" typed fast on a real keyboard came out as "XIn": Shift was still down as the i came
        List<String> sent = new ArrayList<>();
        AgvnInputHold hold = new AgvnInputHold(); // the stub's clock stands still: every release waits
        hold.pressing(SHIFT);
        hold.pressing(X);
        assertTrue(hold.deferRelease(SHIFT, () -> sent.add("Shift")));
        assertTrue(hold.deferRelease(X, () -> sent.add("X")));
        assertTrue("alone it stays down for the game's two frames", hold.isWaiting(SHIFT));
        hold.pressing(I);
        assertEquals("the X is held on, the game may not have seen it yet", List.of("Shift"), sent);
        assertFalse(hold.isWaiting(SHIFT));
        assertTrue(hold.isWaiting(X));
        assertFalse("it is up: a second release (the key's own, late) has nothing to wait for",
                hold.deferRelease(SHIFT, () -> sent.add("Shift again")));

        hold.pressing(CTRL);
        assertTrue(hold.deferRelease(CTRL, () -> sent.add("Ctrl")));
        hold.pressing(CLICK); // a click is no Ctrl + click either
        assertEquals(List.of("Shift", "Ctrl"), sent);
    }

    @Test
    public void aModifierHeldDownStaysDown() {
        AgvnInputHold hold = new AgvnInputHold();
        List<String> sent = new ArrayList<>();
        hold.pressing(SHIFT);
        hold.pressing(X);
        hold.pressing(I);
        assertEquals("both letters are capitals", List.of(), sent);
        assertTrue(hold.deferRelease(X, () -> sent.add("X")));
        hold.pressing(X);
        assertEquals("a key pressed again goes up first", List.of("X"), sent);
    }
}
