/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

/** "Rê chuột" and "Nhấn giữ là chuột phải": the press waits to see what the finger does. */
public class AgvnTouchWaitTest extends AgvnTouchPressFixture {
    /** "Rê chuột": a game tells what an item is while the mouse rests on it, and a finger could only press it. */
    @Test
    public void aPointingFingerClicksOnlyWithATap() {
        touch.waits("A", 5, 6, true, false);
        after(60);
        touch.lifted();
        sawInAll("80 down A 5,6", "140 up");
        touch.waits("A", 5, 6, true, false);
        after(300);
        assertTrue("the pointer goes with it", touch.leads("A") && touch.moves("A"));
        touch.lifted();
        sawInAll("80 at A 5,6", "300 down A 5,6", "380 up");
        touch.waits("A", 5, 6, true, false);
        after(100);
        touch.slides("A");
        after(100);
        touch.lifted();
        sawInAll("80 at A 5,6");
        touch.waits("A", 5, 6, true, false);
        after(700); // it stays to read what the item is
        touch.lifted();
        sawInAll("80 at A 5,6");
        touch.landed("palm", 10, 10);
        after(100);
        touch.drags("A", 3, 3, true);
        after(300);
        assertTrue(touch.moves("A"));
        touch.lifted();
        sawInAll("80 down palm 10,10", "100 cut", "180 at A 3,3", "480 to A");
    }

    /** "Nhấn giữ là chuột phải": it takes the place of the left button only for a finger that stays. */
    @Test
    public void aFingerThatStaysHoldsTheRightButton() {
        for (boolean points : new boolean[]{false, true}) {
            touch.waits("A", 5, 6, points, true);
            after(700);
            touch.slides("A"); // it may drag with it
            assertTrue(touch.moves("A"));
            after(100);
            touch.lifted();
            sawInAll("80 at A 5,6", "500 right down", "880 right up");
            touch.waits("A", 5, 6, points, true);
            after(700);
            touch.cancel();
            sawInAll("80 at A 5,6", "500 right down", "700 right up");
            touch.waits("A", 5, 6, points, true);
            after(300);
            touch.lifted();
            sawInAll("80 at A 5,6", "300 down A 5,6", "380 up");
            touch.waits("A", 5, 6, points, true);
            after(200);
            touch.joined(); // two fingers are a right click or a scroll, as ever
            after(600);
            touch.lifted();
            sawInAll("80 at A 5,6");
        }
        touch.waits("A", 5, 6, false, true);
        after(200);
        touch.slides("A"); // it drags from where it landed
        assertFalse(touch.moves("A"));
        after(800);
        touch.lifted();
        sawInAll("80 at A 5,6", "200 down A 5,6", "1080 up");
        touch.waits("A", 5, 6, false, true);
        after(30);
        touch.slides("A");
        after(800);
        touch.lifted();
        sawInAll("80 down A 5,6", "910 up");
    }

    /** Whatever the fingers do in whatever way of touching, no button stays down and the two are never down together. */
    @Test
    public void nothingStaysDown() {
        Random random = new Random(11);
        for (int i = 0; i < 20000; i++) {
            StringBuilder what = new StringBuilder();
            for (int touches = 1 + random.nextInt(3); touches > 0; touches--) {
                boolean points = random.nextBoolean(), hold = random.nextBoolean();
                what.append(points ? " points" : "").append(hold ? " hold" : "");
                if (points || hold) touch.waits("A" + touches, 1, 1, points, hold);
                else touch.landed("A" + touches, 1, 1);
                for (int steps = random.nextInt(5); steps > 0; steps--) {
                    int ms = random.nextInt(random.nextBoolean() ? 100 : 700), step = random.nextInt(4);
                    after(ms);
                    what.append(' ').append(ms).append("sjdh".charAt(step));
                    if (step == 0) touch.slides("A" + touches);
                    if (step == 1) touch.joined();
                    if (step == 2) touch.drags("B" + random.nextInt(2), 2, 2, points);
                }
                after(random.nextInt(200));
                boolean lifted = random.nextInt(4) > 0;
                what.append(lifted ? " up" : " away");
                if (lifted) touch.lifted();
                else touch.cancel();
                after(random.nextInt(200));
            }
            after(1000);
            assertFalse(what.toString(), down || right);
        }
    }
}
