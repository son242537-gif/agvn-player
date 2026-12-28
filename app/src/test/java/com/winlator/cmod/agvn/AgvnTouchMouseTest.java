/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import android.view.MotionEvent;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The report of 05/12/2026: a tap on the picture of an RPG Maker VX Ace game with a mouse script did nothing. */
public class AgvnTouchMouseTest {
    private static final int DOWN = MotionEvent.ACTION_DOWN, UP = MotionEvent.ACTION_UP, MOVE = MotionEvent.ACTION_MOVE,
            MORE = MotionEvent.ACTION_POINTER_DOWN, LESS = MotionEvent.ACTION_POINTER_UP;
    private final List<String> game = new ArrayList<>();
    /** The time to the release still to come, or -1. */
    private long waiting;
    private AgvnTouchMouse mouse;

    @Before
    public void start() {
        waiting = -1;
        mouse = new AgvnTouchMouse(new AgvnTouchMouse.Out() {
            @Override
            public void mouse(int action, float x, float y) {
                game.add((action == DOWN ? "down" : action == UP ? "up" : "move") + " " + (int) x + "," + (int) y);
            }

            @Override
            public void releaseIn(long ms) {
                waiting = ms;
            }
        });
    }

    @Test
    public void aQuickTapStaysDownLongEnoughToBeSeen() {
        mouse.touch(DOWN, 0, 300, 200, 1000);
        mouse.touch(UP, 0, 301, 202, 1030);
        saw("down 300,200"); // the game reads the button once a frame: not up again yet
        assertEquals(AgvnTouchMouse.HOLD - 30, waiting);
        mouse.release();
        saw("down 300,200", "up 301,202");
        mouse.release();
        assertEquals("one press, one release", 2, game.size());
    }

    @Test
    public void aDragIsFollowedAndEndsAtOnce() {
        mouse.touch(DOWN, 0, 10, 10, 0);
        mouse.touch(MOVE, 0, 40, 10, 50);
        mouse.touch(MOVE, 0, 90, 20, 300);
        mouse.touch(UP, 0, 95, 20, 320);
        saw("down 10,10", "move 40,10", "move 90,20", "up 95,20");
        assertEquals(-1, waiting);
    }

    @Test
    public void aSecondFingerLeavesTheMouseWhereItIs() {
        mouse.touch(DOWN, 0, 10, 10, 0);
        mouse.touch(MORE, 1, 900, 500, 200);
        mouse.touch(MOVE, 0, 20, 10, 210); // a move comes with every finger
        mouse.touch(MOVE, 1, 910, 500, 210);
        mouse.touch(LESS, 1, 910, 500, 220);
        saw("down 10,10", "move 20,10");
        mouse.touch(UP, 0, 20, 10, 230);
        saw("down 10,10", "move 20,10", "up 20,10");
    }

    @Test
    public void theFingerLeftOverIsNoMouseAndTheNextToLandIs() {
        mouse.touch(DOWN, 0, 10, 10, 0);
        mouse.touch(MORE, 1, 900, 500, 200);
        mouse.touch(LESS, 0, 10, 10, 300);
        mouse.touch(MOVE, 1, 800, 400, 310);
        saw("down 10,10", "up 10,10");
        mouse.touch(MORE, 0, 50, 60, 400);
        mouse.touch(UP, 1, 800, 400, 600); // the other finger's
        saw("down 10,10", "up 10,10", "down 50,60");
    }

    @Test
    public void twoQuickTapsAreTwoPresses() {
        mouse.touch(DOWN, 0, 10, 10, 0);
        mouse.touch(UP, 0, 10, 10, 20);
        mouse.touch(DOWN, 0, 30, 10, 60);
        mouse.release(); // the first tap's, come due under the second finger
        saw("down 10,10", "up 10,10", "down 30,10");
        mouse.touch(UP, 0, 30, 10, 70);
        assertEquals(AgvnTouchMouse.HOLD - 10, waiting);
    }

    /** A finger on a key keeps its id: the game's own is then 1 ({@link AgvnTouchGroups}). */
    @Test
    public void aFingerOnTheGameWhileAKeyIsHeld() {
        mouse.touch(DOWN, 1, 10, 10, 0);
        mouse.touch(UP, 1, 10, 10, 500);
        saw("down 10,10", "up 10,10");
    }

    @Test
    public void theButtonNeverStaysDown() {
        mouse.touch(DOWN, 0, 10, 10, 0);
        mouse.touch(MotionEvent.ACTION_CANCEL, 0, 10, 10, 400); // the phone took the gesture
        saw("down 10,10", "up 10,10");
        mouse.touch(DOWN, 0, 20, 20, 500);
        mouse.touch(DOWN, 0, 30, 30, 900); // the lift got lost
        saw("down 10,10", "up 10,10", "down 20,20", "up 20,20", "down 30,30");
    }

    private void saw(String... events) {
        assertEquals(List.of(events), game);
    }
}
