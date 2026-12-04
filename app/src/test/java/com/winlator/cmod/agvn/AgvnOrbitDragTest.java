/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AgvnOrbitDragTest {
    private static final float SLOP = 18;

    @Test
    public void aDragHoldsTheButtonAndTurnsByTheFingersMovement() {
        AgvnOrbitDrag d = new AgvnOrbitDrag();
        d.fingerDown();
        assertNull("the cursor is not at the finger yet: the move waits", d.move(30, 0, SLOP));
        d.arm();
        assertArrayEquals("with what waited", new float[]{40, 5}, d.move(10, 5, SLOP), 0f);
        assertTrue("the button goes down once, before the first turn", d.takePress());
        assertFalse(d.takePress());
        assertArrayEquals(new float[]{-300, 0}, d.move(-300, 0, SLOP), 0f); // any way, any far: it is a movement
        assertTrue(d.dragging());
        assertTrue("and comes up with the finger", d.end());
        assertFalse(d.end());
    }

    @Test
    public void aFingerThatStaysIsATap() {
        AgvnOrbitDrag d = new AgvnOrbitDrag();
        d.fingerDown();
        d.arm();
        assertNull(d.move(4, 3, SLOP));
        assertNull(d.move(-2, 1, SLOP));
        assertFalse(d.takePress());
        assertFalse("no button was held", d.end());
    }

    @Test
    public void aSecondFingerDoesNotStartTheDragAgain() {
        AgvnOrbitDrag d = new AgvnOrbitDrag();
        d.fingerDown();
        d.arm();
        d.move(100, 0, SLOP);
        d.takePress();
        d.fingerDown(); // another finger lands
        assertArrayEquals(new float[]{7, 0}, d.move(7, 0, SLOP), 0f);
        assertFalse("the button is not pressed twice", d.takePress());
        assertTrue(d.end());
        d.fingerDown(); // the next drag starts from nothing
        d.arm();
        assertNull(d.move(5, 0, SLOP));
    }

    @Test
    public void theChoiceIsKeptWithTheGamesCameraSettings() {
        AgvnCameraSettings s = AgvnCameraSettings.parse("speed=2;drag=2");
        assertEquals(2, s.drag);
        assertEquals("speed=2;drag=2", s.format());
        assertEquals(0, AgvnCameraSettings.parse("").drag);
        assertEquals(3, AgvnCameraSettings.parse("drag=9").drag);
        assertEquals("", AgvnCameraSettings.parse("drag=0").format());
    }
}
