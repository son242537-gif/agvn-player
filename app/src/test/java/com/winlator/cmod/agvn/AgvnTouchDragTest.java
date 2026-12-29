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

    /**
     * Two fingers far apart, the button down since the first one landed. A palm that lies there and a finger that holds
     * an item look the same; were it the first one that drags, no drag would work beside a palm.
     */
    @Test
    public void ofTwoFingersTheOneThatMovesDrags() {
        assertFalse("the first one rests", AgvnTouchDrag.begins(true, 1, TAP, 3000));
        assertTrue("the second one slides, though it pressed nothing", AgvnTouchDrag.begins(true, 40, TAP, 300));
    }

    @Test
    public void aTouchNearAFingerThatHoldsSomethingIsNoScroll() {
        AgvnTouchDrag drag = new AgvnTouchDrag();
        Object first = new Object(), second = new Object();
        drag.landed(null, 1);
        drag.landed(first, 2);
        assertFalse("both are down: they may scroll yet", drag.goesOn(first, 2));
        assertTrue("the second one lifted", drag.goesOn(first, 1));
        assertFalse("the first one lifted: its item does not jump to the second", drag.goesOn(second, 1));
    }

    @Test
    public void afterAScrollThePointerStaysWhereItIs() {
        AgvnTouchDrag drag = new AgvnTouchDrag();
        Object first = new Object();
        drag.landed(first, 2);
        drag.scrolled();
        assertFalse(drag.goesOn(first, 1));
        drag.landed(first, 2);
        assertTrue("another touch near it, no scroll this time", drag.goesOn(first, 1));
    }

    /** On the phone, 29/12/2026: the tap of four fingers that opens the app's menu also clicked right in the game. */
    @Test
    public void theTapOfFourFingersClicksNothingAsItsLastOnesLift() {
        AgvnTouchDrag touch = new AgvnTouchDrag();
        Object finger = new Object();
        touch.landed(null, 1);
        assertTrue("one finger is a tap", touch.clicks());
        touch.landed(finger, 2);
        assertTrue("two are the right click", touch.clicks());
        touch.landed(finger, 3);
        touch.landed(finger, 4);
        assertFalse(touch.clicks());
        touch.landed(finger, 3); // two lifted, one is back: the hand is still there
        assertFalse(touch.clicks());
        touch.landed(null, 1);
        assertTrue("the next touch starts anew", touch.clicks());
        touch.landed(finger, 2);
        assertTrue(touch.clicks());
    }
}
