/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Which finger drags, and so keeps the mouse to itself: distances on a 1280x720 game screen, whose tap moves 18 at most. */
public class AgvnTouchDragTest {
    private static final int TAP = 18;

    @Test
    public void aFingerPullingSomethingDrags() {
        assertTrue(AgvnTouchDrag.begins(true, 19, TAP, 201));
        assertTrue(AgvnTouchDrag.begins(true, 400, TAP, 5000));
    }

    @Test
    public void aFingerThatRestsLeavesTheSecondOneItsRightClick() {
        assertFalse(AgvnTouchDrag.begins(true, 0, TAP, 500));
        assertFalse("a held finger trembles", AgvnTouchDrag.begins(true, TAP, TAP, 5000));
    }

    @Test
    public void theFirstFingerOfAScrollIsNoDrag() {
        assertFalse("the second one lands 120 ms later", AgvnTouchDrag.begins(true, 26, TAP, 120));
        assertFalse(AgvnTouchDrag.begins(true, 90, TAP, 200));
    }

    @Test
    public void movingThePointerWithNoButtonDownIsNoDrag() {
        assertFalse(AgvnTouchDrag.begins(false, 400, TAP, 5000));
    }
}
