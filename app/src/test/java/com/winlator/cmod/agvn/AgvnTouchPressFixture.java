/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A game touched through {@link AgvnTouchPress}, in a time of its own: what it gets, and never two buttons at once. */
public abstract class AgvnTouchPressFixture {
    final List<String> game = new ArrayList<>();
    /** What is still to be done, and when. */
    private final List<Object[]> timers = new ArrayList<>();
    private long now;
    boolean down, right;
    final AgvnTouchPress touch = new AgvnTouchPress(new AgvnTouchPress.Game() {
        @Override
        public void press(Object finger, int x, int y) {
            assertFalse("the last press is over", down || right);
            down = true;
            game.add(now + " down " + finger + " " + x + "," + y);
        }

        @Override
        public void point(Object finger, int x, int y) {
            assertFalse("the last press is over", down || right);
            game.add(now + " at " + finger + " " + x + "," + y);
        }

        @Override
        public void right(boolean pressed) {
            assertTrue("once down, once up, and not with the left one", pressed != right && !down);
            right = pressed;
            game.add(now + (pressed ? " right down" : " right up"));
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
    void after(long ms) {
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

    void saw(String... expected) {
        assertEquals(Arrays.asList(expected), game);
    }

    /** As {@link #saw}, a second after the finger lifted; the next touch starts at 0 again. */
    void sawInAll(String... expected) {
        after(1000);
        saw(expected);
        assertTrue("nothing to come", timers.isEmpty());
        game.clear();
        now = 0;
    }
}
