/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.inputcontrols;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** L2 and R2 of a gamepad, whether it sends them as axes or as keys. */
public class ExternalControllerTest {
    private static final int L2 = ExternalController.IDX_BUTTON_L2, R2 = ExternalController.IDX_BUTTON_R2;

    private final ExternalController pad = new ExternalController();

    @Test
    public void triggersSentAsKeysStayHeldWhileAStickMoves() {
        pad.triggerKey(L2, true, false);
        assertEquals(1.0f, pad.state.triggerL, 0f);
        assertTrue(pad.state.isPressed(L2));
        assertEquals("the other one is its own", 0f, pad.state.triggerR, 0f);

        pad.triggerAxes(0f, 0f); // a stick event of a gamepad without trigger axes
        assertEquals(1.0f, pad.state.triggerL, 0f);
        assertTrue(pad.state.isPressed(L2));

        pad.triggerKey(R2, true, false);
        pad.triggerKey(L2, false, false);
        pad.triggerAxes(0f, 0f);
        assertEquals(0f, pad.state.triggerL, 0f);
        assertFalse(pad.state.isPressed(L2));
        assertEquals(1.0f, pad.state.triggerR, 0f);
        assertTrue(pad.state.isPressed(R2));

        pad.triggerKey(R2, false, false);
        assertEquals(0f, pad.state.triggerR, 0f);
        assertFalse(pad.state.isPressed(R2));
    }

    @Test
    public void aGamepadWithTriggerAxesIsReadFromThemAlone() {
        pad.triggerAxes(0.4f, 0f);
        pad.triggerKey(L2, true, true); // the key such a gamepad sends as well
        assertEquals("half pressed stays half pressed", 0.4f, pad.state.triggerL, 0f);
        assertFalse(pad.state.isPressed(L2));

        pad.triggerAxes(1.0f, 0f);
        assertTrue("pressed all the way", pad.state.isPressed(L2));

        pad.triggerAxes(0f, 0f);
        assertEquals("let go by the axis, before its key says so", 0f, pad.state.triggerL, 0f);
        assertFalse(pad.state.isPressed(L2));
        pad.triggerKey(L2, false, true);
        assertEquals(0f, pad.state.triggerL, 0f);
    }
}
