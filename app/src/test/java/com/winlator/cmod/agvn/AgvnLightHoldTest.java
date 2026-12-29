/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A key of a "Chạy nhẹ" game tapped between two frames: EasyRPG Player reads the keys once a frame and never saw it. */
public class AgvnLightHoldTest {
    private static final String[] NONE = {}, Z = {"KEY_Z"}, UP = {"KEY_UP"}, RIGHT = {"KEY_RIGHT"};
    private final List<String> game = new ArrayList<>();
    /** What is still to be done, and when. */
    private final List<Object[]> timers = new ArrayList<>();
    private long now;
    private final AgvnLightHold keys = new AgvnLightHold((key, down) -> game.add(now + (down ? " down " : " up ") + key.substring(4)),
            (action, ms) -> timers.add(new Object[]{now + ms, action}), () -> now);

    /** The time goes on to {@code time}. */
    private void at(long time) {
        for (Object[] timer : new ArrayList<>(timers)) {
            if ((long) timer[0] > time) continue;
            timers.remove(timer);
            now = (long) timer[0];
            ((Runnable) timer[1]).run();
        }
        now = time;
    }

    private void saw(String... expected) {
        assertEquals(Arrays.asList(expected), game);
    }

    /** A finger on key 4, which presses Z and has "Giữ" ticked, from {@code from} to {@code to}. */
    private void press(long from, long to) {
        at(from);
        keys.change(NONE, Z, false);
        at(to);
        keys.latch(4, Z);
        keys.change(Z, NONE, true);
    }

    @Test
    public void aKeyWithHoldStaysDownFromOneTapToTheNext() {
        press(0, 60);
        at(60_000);
        saw("0 down Z"); // a reader's "Tua": the finger is long gone
        assertArrayEquals("and is drawn so", Z, keys.latched(4));
        press(60_000, 60_080);
        saw("0 down Z", "60080 up Z");
        assertEquals(0, keys.latched(4).length);
        press(61_000, 61_050);
        saw("0 down Z", "60080 up Z", "61000 down Z");
    }

    /** As it was before: "Tua" under the thumb, the story stops with the finger. */
    @Test
    public void heldForLongerItGoesUpWithTheFinger() {
        press(0, 3000);
        saw("0 down Z", "3000 up Z");
        assertEquals(0, keys.latched(4).length);
        press(4000, 4050);
        press(5000, 9000); // the next press ends it, however long
        saw("0 down Z", "3000 up Z", "4000 down Z", "9000 up Z");
    }

    @Test
    public void whatATapLeftDownGoesUpWithTheGame() {
        press(0, 60);
        at(500);
        keys.unlatch(); // the menu opens, the app is left, the keys are hidden
        saw("0 down Z", "500 up Z");
        keys.unlatch();
        press(1000, 1060);
        at(1500);
        keys.change(NONE, Z, false); // the finger is on the key as a dialog comes
        keys.unlatch();
        at(1600);
        keys.latch(4, Z);
        keys.change(Z, NONE, true);
        saw("0 down Z", "500 up Z", "1000 down Z", "1600 up Z");
    }

    @Test
    public void anotherKeyOfTheSameBindingDoesNotLetItGo() {
        press(0, 60);
        at(1000);
        keys.change(NONE, Z, false);
        at(1200);
        keys.change(Z, NONE, true);
        saw("0 down Z");
        press(2000, 2050);
        saw("0 down Z", "2050 up Z");
    }

    @Test
    public void aKeyThatPressesNothingIsNothingToHold() {
        keys.latch(1, NONE);
        assertEquals(0, keys.latched(1).length);
        saw();
    }

    @Test
    public void aShortTapStaysDown() {
        keys.change(NONE, Z, false);
        keys.change(Z, NONE, true); // adb's tap: down and up at once
        saw("0 down Z");
        at(99);
        saw("0 down Z");
        at(1000);
        saw("0 down Z", "100 up Z");
    }

    @Test
    public void aKeyHeldLongerGoesUpWithTheFinger() {
        keys.change(NONE, Z, false);
        at(400);
        keys.change(Z, NONE, true);
        saw("0 down Z", "400 up Z");
    }

    /** Whenever a game of 20 frames a second reads the keys, it finds a tap twice, however short. */
    @Test
    public void aSlowGameSeesEveryTap() {
        for (int tap = 0; tap <= 120; tap += 5) {
            game.clear();
            now = 0;
            keys.change(NONE, Z, false);
            at(tap);
            keys.change(Z, NONE, true);
            at(1000);
            int up = Integer.parseInt(game.get(1).split(" ")[0]);
            for (int first = 0; first < 50; first++) {
                int seen = 0;
                for (int read = first; read < up; read += 50) seen++;
                assertTrue("a tap of " + tap + " ms, read from " + first, seen >= 2);
            }
        }
    }

    @Test
    public void twoQuickTapsAreTwoPresses() {
        keys.change(NONE, Z, false);
        at(20);
        keys.change(Z, NONE, true);
        at(70);
        keys.change(NONE, Z, false);
        at(90);
        keys.change(Z, NONE, true);
        at(1000);
        saw("0 down Z", "70 up Z", "70 down Z", "170 up Z"); // the first tap's own time to go up, 100, is nobody's now
    }

    @Test
    public void aPadTurnsAtOnceAndAMoveOnItIsNoNewPress() {
        keys.change(NONE, UP, false);
        at(30);
        keys.change(UP, RIGHT, false);
        saw("0 down UP", "30 up UP", "30 down RIGHT");
        for (int t = 40; t <= 400; t += 8) { // it was let go and pressed again at every move of the finger
            at(t);
            keys.change(RIGHT, RIGHT, false);
        }
        saw("0 down UP", "30 up UP", "30 down RIGHT");
        keys.change(RIGHT, NONE, true);
        assertEquals("held for long: no waiting, the player has stopped walking", now + " up RIGHT", game.get(3));
    }

    @Test
    public void twoFingersOnOneKeyAreOnePress() {
        keys.change(NONE, Z, false);
        at(200);
        keys.change(NONE, Z, false);
        at(300);
        keys.change(Z, NONE, true);
        saw("0 down Z");
        at(400);
        keys.change(Z, NONE, true);
        saw("0 down Z", "400 up Z");
    }

    /** Two directions of a pad set to one key. */
    @Test
    public void aKeyPressedTwiceByOneFingerIsLetGoWithIt() {
        String[] both = {"KEY_Z", "KEY_Z"};
        keys.change(NONE, both, false);
        at(200);
        keys.change(both, Z, false);
        at(300);
        keys.change(Z, NONE, true);
        saw("0 down Z", "300 up Z");
    }

    @Test
    public void nothingStaysDownWhenTheGameIsLeft() {
        keys.change(NONE, Z, false);
        at(10);
        keys.change(Z, NONE, true);
        keys.flush();
        saw("0 down Z", "10 up Z");
        at(1000);
        saw("0 down Z", "10 up Z");
    }
}
