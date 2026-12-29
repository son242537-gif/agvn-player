/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** A key of a "Chạy nhẹ" game with "Giữ": a tap leaves it down until the next one. */
public class AgvnLightLatchTest extends AgvnLightHoldFixture {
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
}
