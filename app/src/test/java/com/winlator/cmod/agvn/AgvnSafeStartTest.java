/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Unity games that no longer came up on OPPO and OnePlus phones while Winlator ran them (11-13/12/2026). */
public class AgvnSafeStartTest {
    @Test
    public void aGameThatComesUpIsNeverTouched() {
        assertArrayEquals(new String[]{"", "0", "0"}, AgvnSafeStart.next("", 0, false));
        assertArrayEquals(new String[]{"", "0", "0"}, AgvnSafeStart.next(null, 1, false)); // one miss, then it came up
    }

    @Test
    public void twoStartsInARowThatDidNotComeUpBringOneTrial() {
        assertArrayEquals("one may be a player who quit early", new String[]{"", "1", "0"}, AgvnSafeStart.next("", 0, true));
        assertArrayEquals(new String[]{"try", "2", "1"}, AgvnSafeStart.next("", 1, true));
    }

    @Test
    public void aTrialThatDidNotHelpIsNotMadeAgain() {
        assertArrayEquals(new String[]{"no", "3", "0"}, AgvnSafeStart.next("try", 2, true));
        assertArrayEquals(new String[]{"no", "9", "0"}, AgvnSafeStart.next("no", 8, true));
        assertArrayEquals(new String[]{"no", "0", "0"}, AgvnSafeStart.next("no", 4, false));
        assertArrayEquals(new String[]{"no:2", "9", "0"}, AgvnSafeStart.next("no:2", 8, true));
    }

    @Test
    public void aTrialThatHelpedIsKept() {
        assertArrayEquals(new String[]{"keep", "0", "1"}, AgvnSafeStart.next("keep", 0, false));
        assertArrayEquals("also after a start that did not come up", new String[]{"keep", "1", "1"}, AgvnSafeStart.next("keep", 0, true));
    }

    /** A phone whose Wine writes nothing while the library is in, or in any start; games are opened as the app does it. */
    private static final class Phone {
        private final boolean withLibrary, always;
        private boolean off; // PREF_PHONE

        Phone(boolean withLibrary, boolean always) {
            this.withLibrary = withLibrary;
            this.always = always;
        }

        /** The player opens the game once: its starts, those the app makes again by itself included. */
        String open(Game g) {
            String[] next = AgvnSafeStart.next(g.state, g.misses, g.pending);
            g.state = next[0];
            g.misses = Integer.parseInt(next[1]);
            g.pending = true;
            boolean library = !AgvnSafeStart.without(next, off);
            String start = library ? "with" : "without";
            if (!always && !(library && withLibrary)) { // it comes up
                if (AgvnSafeStart.trial(g.state)) {
                    off = true;
                    g.state = "keep";
                }
                g.pending = false;
                g.misses = 0;
                return start + " up";
            }
            String after = library ? AgvnSafeStart.afterHang(g.state) : null; // AgvnSilentStart: only with the library in
            if (after == null) return start + " hangs";
            g.state = after;
            g.pending = false;
            g.misses = 0;
            return start + " hangs, again " + open(g);
        }
    }

    private static final class Game {
        private String state = "";
        private int misses;
        private boolean pending;
    }

    /** OPPO CPH2699, OnePlus PKG110: no line of Wine's with the library in. The player opened a game three times. */
    @Test
    public void aWineThatHangsWithTheLibraryIsStartedAgainWithoutItAtTheFirstStart() {
        Phone phone = new Phone(true, false);
        Game first = new Game(), second = new Game();
        assertEquals("with hangs, again without up", phone.open(first));
        assertEquals("the phone is known now", "without up", phone.open(second));
        assertEquals("without up", phone.open(first));
        assertEquals("a phone without the trouble keeps the library", "with up", new Phone(false, false).open(new Game()));
    }

    @Test
    public void aWineThatHangsWithoutItTooIsNotStartedAgainOverAndOver() {
        Phone phone = new Phone(true, true);
        Game game = new Game();
        assertEquals("with hangs, again without hangs", phone.open(game));
        assertEquals("without hangs", phone.open(game));
        for (int i = 0; i < 5; i++) assertEquals("the library is not the cause", "with hangs", phone.open(game));
        assertFalse("nothing is kept for the phone: no start without it came up", phone.off);
    }

    /** Up to 0.1.147 one trial left early said "no" for good: each start hung, on a phone known for the library too. */
    @Test
    public void aGameAnOlderAppGaveUpOnIsStartedAgainWithoutItOnce() {
        for (boolean known : new boolean[]{false, true}) {
            Phone phone = new Phone(true, false);
            phone.off = known;
            Game game = new Game();
            game.state = "no";
            assertEquals("with hangs, again without up", phone.open(game));
            assertEquals("without up", phone.open(game));
        }
        Phone phone = new Phone(true, true);
        Game game = new Game();
        game.state = "no";
        assertEquals("with hangs, again without hangs", phone.open(game));
        assertEquals("without hangs", phone.open(game));
        for (int i = 0; i < 5; i++) assertEquals("now it is for good", "with hangs", phone.open(game));
    }

    @Test
    public void aTrialAfterAHangMayBeLeftEarlyOnce() {
        assertArrayEquals(new String[]{"silent", "0", "1"}, AgvnSafeStart.next("silent", 0, false));
        assertArrayEquals(new String[]{"silent", "1", "1"}, AgvnSafeStart.next("silent", 0, true));
        assertArrayEquals(new String[]{"no:2", "2", "0"}, AgvnSafeStart.next("silent", 1, true));
        assertNull("without the library it did not come up either", AgvnSafeStart.afterHang("no:2"));
    }

    /** The third start came up on those phones (14/12/2026): one game's trial that came up serves the whole phone. */
    @org.junit.Test
    public void aPhoneWhereATrialCameUpStartsEveryGameWithoutTheLibrary() {
        String[] first = AgvnSafeStart.next("", 0, false); // another game's first start on that phone
        org.junit.Assert.assertFalse(AgvnSafeStart.without(first, false));
        org.junit.Assert.assertTrue(AgvnSafeStart.without(first, true));
        org.junit.Assert.assertTrue(AgvnSafeStart.without(AgvnSafeStart.next("keep", 0, false), false));
        // a game whose own trial did not help keeps the library, whatever the phone says
        org.junit.Assert.assertFalse(AgvnSafeStart.without(AgvnSafeStart.next("no", 0, false), true));
        org.junit.Assert.assertFalse(AgvnSafeStart.without(AgvnSafeStart.next("try", 2, true), true));
        org.junit.Assert.assertFalse(AgvnSafeStart.without(AgvnSafeStart.next("silent", 1, true), true));
    }

    /** 0.1.140: the library made anew gets one start where the old one was turned off, and only one. */
    @org.junit.Test
    public void theNewLibraryGetsOneStartOnAPhoneTheOldOneWasTurnedOffFor() {
        assertArrayEquals("a phone that never had the trouble is not touched",
                new String[]{"", "0", ""}, AgvnSafeStart.retest("", false));
        assertArrayEquals(new String[]{"", "0", ""}, AgvnSafeStart.retest(null, false));
        assertArrayEquals("its one start, with the library", new String[]{"try:3", "1", "try"}, AgvnSafeStart.retest("", true));
        assertArrayEquals("that start did not come up: off again, for good",
                new String[]{"bad:3", "0", "bad"}, AgvnSafeStart.retest("try:3", true));
        assertArrayEquals("not offered again", new String[]{"bad:3", "0", ""}, AgvnSafeStart.retest("bad:3", true));
        assertArrayEquals("it came up: the library is back", new String[]{"ok:3", "1", "ok"}, AgvnSafeStart.retest("ok:3", true));
        assertArrayEquals("an older library's verdict does not count for this one",
                new String[]{"try:3", "1", "try"}, AgvnSafeStart.retest("bad:2", true));
    }

    /** POCO F8 Pro, 29/12/2026: a still title screen, left twice without a tap, turned the library off for the phone. */
    @org.junit.Test
    public void aGameThatShowedAFrameCameUp() {
        assertFalse("nothing shown yet", AgvnStartupProgress.showed(0, 5_000));
        assertFalse("the game before", AgvnStartupProgress.showed(4_000, 5_000));
        org.junit.Assert.assertTrue(AgvnStartupProgress.showed(5_870, 5_000));
    }

    /** The library itself: no pthread_once, no waiting lock, checked on a PC by scripts/agvn/fastdir/run-test.sh. */
    @org.junit.Test
    public void theLibraryHasNoPlaceToWait() throws Exception {
        java.io.File dir = new java.io.File("src/main/cpp/agvn");
        for (java.io.File f : dir.listFiles((d, n) -> n.startsWith("fast-dir") && n.endsWith(".c"))) {
            String c = new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8);
            org.junit.Assert.assertFalse(f.getName(), c.contains("pthread_once"));
            org.junit.Assert.assertFalse(f.getName(), c.contains("pthread_mutex_lock"));
            org.junit.Assert.assertFalse(f.getName(), c.contains("pthread_cond"));
        }
    }
}
