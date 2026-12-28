/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The left button of the simulated touchscreen: whatever the fingers do, what went down comes up, and before the next press. */
public class AgvnTouchPressTest {
    private final List<String> game = new ArrayList<>();
    /** What is still to be done, and when. */
    private final List<Object[]> timers = new ArrayList<>();
    private long now;
    private boolean down;
    private final AgvnTouchPress touch = new AgvnTouchPress(new AgvnTouchPress.Game() {
        @Override
        public void press(Object finger, int x, int y) {
            assertFalse("the last press is over", down);
            down = true;
            game.add(now + " down " + finger + " " + x + "," + y);
        }

        @Override
        public void follow(Object finger) {
            game.add(now + " to " + finger);
        }

        @Override
        public void release(boolean lifted) {
            assertTrue(down);
            down = false;
            game.add(now + (lifted ? " up" : " cut"));
        }

        @Override
        public void later(Runnable action, long ms) {
            timers.add(new Object[]{now + ms, action});
        }
    });

    /** The time goes on by {@code ms}. */
    private void after(long ms) {
        long end = now + ms;
        while (true) {
            Object[] next = null;
            for (Object[] timer : timers) if ((long) timer[0] <= end && (next == null || (long) timer[0] < (long) next[0])) next = timer;
            if (next == null) break;
            timers.remove(next);
            now = (long) next[0];
            ((Runnable) next[1]).run();
        }
        now = end;
    }

    private void saw(String... expected) {
        assertEquals(Arrays.asList(expected), game);
    }

    @Test
    public void aTapPressesWhereItLanded() {
        touch.landed("A", 5, 6);
        after(60);
        touch.lifted();
        after(1000);
        saw("80 down A 5,6", "140 up");
    }

    @Test
    public void twoFingersTogetherPressNothing() {
        touch.landed("A", 5, 6);
        after(40);
        touch.joined();
        after(60);
        touch.lifted();
        after(1000);
        saw();
        touch.landed("A", 5, 6); // at 1100: the second one lands after the press
        after(100);
        touch.joined();
        after(200);
        touch.lifted();
        after(1000);
        saw("1180 down A 5,6", "1480 up");
    }

    /** 1,408 of these 3,200 left the button down: the second finger took back what the tap before had still to do. */
    @Test
    public void aTapThenTwoFingersLeavesNothingDown() {
        for (int tap : new int[]{40, 60, 100, 150, 300}) for (int pause : new int[]{30, 40, 50, 60, 70, 90, 120, 200})
            for (int second : new int[]{1, 9, 17, 25, 41}) for (int both : new int[]{40, 60, 90, 130}) for (int last : new int[]{1, 9, 17, 31}) {
                game.clear();
                touch.landed("A", 1, 1);
                after(tap);
                touch.lifted();
                after(pause);
                touch.landed("B", 2, 2);
                after(second);
                touch.joined();
                after(both + last);
                touch.lifted();
                after(1000);
                String what = tap + " " + pause + " " + second + " " + both + " " + last;
                assertFalse(what, down);
                assertEquals(what, 2, game.size()); // the tap's own
            }
    }

    @Test
    public void aTouchTakenAwayLetsGo() {
        touch.landed("A", 5, 6);
        after(40);
        touch.cancel();
        after(1000);
        saw();
        touch.landed("A", 5, 6); // at 1040
        after(300);
        touch.cancel();
        after(1000);
        saw("1120 down A 5,6", "1340 cut");
    }

    @Test
    public void twoQuickTapsPressEachWhereItLanded() {
        touch.landed("A", 1, 1);
        after(30);
        touch.lifted();
        after(30);
        touch.landed("B", 9, 9);
        after(30);
        touch.lifted();
        after(1000);
        saw("80 down A 1,1", "110 up", "140 down B 9,9", "170 up");
    }

    /** It started at the palm: the button was down there, and the pointer went over to the finger with it. */
    @Test
    public void theFirstDragBesideAPalmStartsAtItsFinger() {
        touch.landed("palm", 10, 10);
        after(1000);
        touch.joined();
        after(200);
        assertTrue(touch.leads("palm"));
        assertFalse("beside it a finger moves nothing yet", touch.leads("A"));
        touch.drags("A", 3, 3);
        touch.drags("A", 3, 3);
        saw("80 down palm 10,10", "1200 cut");
        assertTrue(touch.holds("A"));
        assertFalse("the game has not seen its press", touch.leads("A"));
        after(100);
        assertTrue(touch.leads("A"));
        after(400);
        touch.lifted();
        after(1000);
        saw("80 down palm 10,10", "1200 cut", "1280 down A 3,3", "1780 to A", "1780 up");
    }

    @Test
    public void aQuickDragBesideAPalmGoesAllItsWay() {
        touch.landed("palm", 10, 10);
        after(1000);
        touch.drags("A", 3, 3);
        after(20);
        touch.lifted(); // before its press is made
        after(1000);
        saw("80 down palm 10,10", "1000 cut", "1080 down A 3,3", "1160 to A", "1160 up");
        game.clear();
        touch.landed("palm", 10, 10); // at 2020
        after(1000);
        touch.drags("A", 3, 3);
        after(20);
        touch.lifted();
        after(10);
        touch.landed("B", 7, 7); // at 3050: the drag ends before this one presses
        after(300);
        touch.lifted();
        after(1000);
        saw("2100 down palm 10,10", "3020 cut", "3100 down A 3,3", "3130 to A", "3130 up", "3130 down B 7,7", "3430 up");
    }

    /** Which of the touchpad's fingers it is told of. */
    @Test
    public void theTouchpadTellsItOfEveryFinger() throws IOException {
        String view = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/widget/TouchpadView.java").toPath()), StandardCharsets.UTF_8);
        assertFalse("a finger numbered 2 or 3 pressed nothing", view.contains("pointerId == 0") || view.contains("pointerId == 1"));
        assertTrue(view.contains("if (numFingers > 1) agvnTouch.joined();"));
        assertTrue(view.contains("agvnTouch.drags(finger1, finger1.startX, finger1.startY);"));
        String drop = view.substring(view.indexOf("private void dropFinger("), view.indexOf("private byte countFingers()"));
        assertTrue("a touch taken away", drop.contains("if (countFingers() == 0) agvnTouch.cancel();"));
        String cancel = view.substring(view.indexOf("case MotionEvent.ACTION_CANCEL:"));
        assertTrue(cancel.substring(0, cancel.indexOf("break;")).contains("dropFinger(i);"));
    }
}
