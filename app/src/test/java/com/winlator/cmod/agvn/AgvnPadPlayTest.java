/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A gamepad's first button takes the on-screen keys away, unplugging it brings them back, and [👁] goes first. */
public class AgvnPadPlayTest {
    private static final int PAD = 7;

    /** A game's on-screen keys, as the bar of a Windows game or the tools of a "Chạy nhẹ" one keep them. */
    private static final class Screen implements AgvnPadPlay.Keys {
        AgvnPadPlay pad = new AgvnPadPlay(this, false);
        boolean visible = true, remembered;
        int calls;

        @Override
        public boolean shown() {
            return visible;
        }

        @Override
        public void away(boolean away, int device) {
            assertEquals("the gamepad that plays", away ? PAD : -1, device);
            visible = !away;
            calls++;
        }

        @Override
        public void keep(boolean keep) {
            remembered = keep;
        }

        /** [👁]. */
        void eye(boolean show, boolean plugged) {
            visible = show;
            pad.picked(show, plugged);
        }
    }

    private final Screen screen = new Screen();

    @Test
    public void theFirstButtonTakesTheKeysAwayAndUnpluggingBringsThemBack() {
        assertTrue(screen.pad.button(PAD));
        assertFalse(screen.visible);
        assertTrue(screen.pad.away());
        assertFalse("told once, not at every button", screen.pad.button(PAD));
        screen.pad.unplugged(false);
        assertTrue(screen.visible);
        assertFalse(screen.pad.away());
        assertTrue("plugged in again", screen.pad.button(PAD));
    }

    @Test
    public void theyStayAwayWhileAnotherGamepadIsPluggedIn() {
        screen.pad.button(PAD);
        screen.pad.unplugged(true);
        assertFalse(screen.visible);
        screen.pad.unplugged(false);
        assertTrue(screen.visible);
    }

    @Test
    public void keysThePlayerHidStayHidden() {
        screen.eye(false, true);
        assertFalse(screen.pad.button(PAD));
        screen.pad.unplugged(false);
        assertFalse(screen.visible);
        assertEquals("nothing was done to them", 0, screen.calls);
    }

    @Test
    public void keysBroughtBackStayWithTheGamepadUntilThePlayerHidesThem() {
        screen.pad.button(PAD);
        screen.eye(true, true);
        assertFalse(screen.pad.button(PAD));
        assertTrue("for the next start too", screen.remembered);
        assertFalse(new AgvnPadPlay(screen, true).button(PAD));
        screen.eye(false, true);
        assertFalse(screen.remembered);
        screen.eye(true, false); // shown again without a gamepad: the next one takes them away
        assertTrue(screen.pad.button(PAD));
    }

    @Test
    public void anotherSetShowsUntilTheNextButton() {
        screen.pad.button(PAD);
        screen.visible = true;
        screen.pad.over();
        screen.pad.unplugged(false);
        assertEquals("shown already", 1, screen.calls);
        assertTrue(screen.pad.button(PAD));
    }
}
