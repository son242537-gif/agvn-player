/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A phone that turns down the first asks for the mouse still hands it over to the game. */
public class AgvnMouseHoldTest {
    private boolean windowFocus, held;
    private int asked, turnsDown;
    private Runnable later;

    private AgvnMouseHold mouse(boolean on) {
        return new AgvnMouseHold(on, () -> windowFocus, () -> held, () -> {
            asked++;
            if (turnsDown-- <= 0) held = true;
        }, () -> held = false, again -> later = again);
    }

    @Test
    public void askedAgainWhenTheFirstAskWasTurnedDown() {
        AgvnMouseHold mouse = mouse(true);
        assertEquals("the window has no focus yet", 0, asked);
        turnsDown = 1;
        windowFocus = true;
        mouse.windowFocus(true);
        assertFalse(held);
        later.run();
        assertTrue(held);
    }

    @Test
    public void askedWhenTheMouseComesInAsAPointer() {
        windowFocus = true;
        turnsDown = 3;
        AgvnMouseHold mouse = mouse(true); // a game played upright: the focus came before its views
        mouse.windowFocus(true);
        later.run();
        assertFalse(held);
        mouse.ask();
        assertTrue(held);
        assertEquals(4, asked);
        mouse.ask();
        assertEquals("held: not asked again", 4, asked);
    }

    @Test
    public void letGoWithTheFocusAndNeverHeldWithTheSettingOff() {
        windowFocus = true;
        AgvnMouseHold mouse = mouse(true);
        assertTrue(held);
        windowFocus = false;
        mouse.windowFocus(false);
        assertFalse(held);
        mouse.ask();
        assertFalse("another window has the focus", held);

        windowFocus = true;
        mouse = mouse(false);
        mouse.windowFocus(true);
        mouse.ask();
        assertFalse(held);
    }
}
