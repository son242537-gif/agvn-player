/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;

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
    }

    @Test
    public void aTrialThatHelpedIsKept() {
        assertArrayEquals(new String[]{"keep", "0", "1"}, AgvnSafeStart.next("keep", 0, false));
        assertArrayEquals("also after a start that did not come up", new String[]{"keep", "1", "1"}, AgvnSafeStart.next("keep", 0, true));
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
    }
}
