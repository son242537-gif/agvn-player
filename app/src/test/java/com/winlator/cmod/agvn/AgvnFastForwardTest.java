/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** "Tua nhanh": holding the key, locking it with two taps, and the speed kept for each game. */
public class AgvnFastForwardTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final AgvnFastForward.Lock lock = new AgvnFastForward.Lock();

    /** A press from {@code from} to {@code to} ms; whether the game runs fast after it. */
    private boolean press(long from, long to) {
        lock.key(true, from);
        lock.key(false, to);
        assertEquals("on without a finger only when locked", lock.locked(), lock.on());
        return lock.on();
    }

    @Test
    public void heldItRunsFastUntilItIsLetGo() {
        lock.key(true, 1000);
        assertTrue(lock.on());
        assertFalse(lock.locked());
        lock.key(false, 9000);
        assertFalse(lock.on());
    }

    @Test
    public void twoTapsLockItAndTheNextTapEndsIt() {
        assertFalse("one tap", press(1000, 1100));
        assertTrue("the second", press(1250, 1330));
        lock.key(true, 60_000);
        assertFalse("off as the finger lands", lock.on());
        lock.key(false, 60_080);
        assertFalse(lock.on());
        assertFalse("a player who taps twice to stop does not lock it again", press(60_200, 60_280));
        assertTrue("two taps after that do", press(60_400, 60_480));
    }

    @Test
    public void slowTapsAndLongPressesLockNothing() {
        assertFalse(press(1000, 1100));
        assertFalse("too late for a second tap", press(1100 + AgvnFastForward.Lock.TAP_MS + 1, 1500));
        assertFalse("a tap, then held", press(1600, 4000));
        assertFalse("held, then a tap", press(4100, 4200));
        assertTrue("which is the first of two", press(4300, 4400));
    }

    @Test
    public void stopEndsItHoweverItWasOn() {
        press(1000, 1100);
        press(1200, 1300);
        lock.stop(); // the game goes to the background, or a tap on the sign
        assertFalse(lock.on() || lock.locked());
        assertFalse("no first tap is left over", press(1400, 1500));
        lock.key(true, 1600);
        lock.stop(); // a page loaded anew under the finger
        lock.key(false, 1650);
        assertFalse(lock.on() || lock.locked());
    }

    @Test
    public void everyRunnerStartsWithASpeedItHas() {
        int[] easyRpg = {3, 10}; // AgvnEasyRpgHost: its two keys
        for (int[] speeds : new int[][]{AgvnFastForward.SPEEDS, easyRpg}) {
            assertEquals("not picked yet", 3, AgvnFastForward.speed(speeds, 0));
            int speed = AgvnFastForward.SPEED;
            for (int i = 0; i < speeds.length; i++) {
                speed = AgvnFastForward.next(speeds, speed);
                assertEquals("kept", speed, AgvnFastForward.speed(speeds, speed));
            }
            assertEquals("the menu comes round again", AgvnFastForward.SPEED, speed);
        }
        assertEquals(4, AgvnFastForward.next(AgvnFastForward.SPEEDS, 3));
        assertEquals(2, AgvnFastForward.next(AgvnFastForward.SPEEDS, 4));
        assertEquals("a speed of another runner", 3, AgvnFastForward.speed(AgvnFastForward.SPEEDS, 10));
    }

    @Test
    public void eachGameKeepsItsSpeed() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(folder.getRoot());
        assertEquals(0, prefs.fastSpeed("/sdcard/Games/A"));
        prefs.setFastOffered("/sdcard/Games/A");
        prefs.setFastSpeed("/sdcard/Games/A", 4);
        AgvnLightPrefs later = new AgvnLightPrefs(folder.getRoot()); // the next start, in another process
        assertEquals(4, later.fastSpeed("/sdcard/Games/A"));
        assertEquals(0, later.fastSpeed("/sdcard/Games/B"));
        assertTrue("the key stays offered", later.fastOffered("/sdcard/Games/A"));
    }
}
