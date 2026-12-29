/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The RAM Android 17 lets one app hold: what is left of it, and a game's process ended for it. */
public class AgvnRamLimitTest {
    private static final String STATUS = "Name:\tm.agvn.player\nVmRSS:\t  614400 kB\nRssAnon:\t  262144 kB\nRssFile:\t  350000 kB\n";
    private static final String EVENTS = "low 0\nhigh 5231\nmax 12\noom 1\noom_kill 0\noom_group_kill 7\n";

    @Test
    public void whatTheAppHoldsItselfIsTakenOff() {
        assertEquals("only what the kernel cannot drop", 5120 - 256, AgvnRamLimit.leftMb(5120, STATUS));
        assertEquals("a status that cannot be read", 5120, AgvnRamLimit.leftMb(5120, ""));
        assertEquals(0, AgvnRamLimit.leftMb(100, STATUS));
    }

    @Test
    public void anAndroidThatHasNoLimitToAskForHasNone() {
        assertEquals(-1, AgvnRamLimit.limitMb(null)); // no android.app.MemoryBudgetManager here, as before 17 QPR2
    }

    @Test
    public void aProcessEndedWhileTheGamePlayed() {
        assertEquals("/apps/uid_10123/pid_3919", AgvnRamLimit.group("5:cpuset:/top-app\n0::/apps/uid_10123/pid_3919\n"));
        assertEquals("a phone with the old cgroups only", "", AgvnRamLimit.group("5:cpuset:/top-app\n4:memory:/\n"));
        assertEquals("", AgvnRamLimit.group(""));
        assertEquals(0, AgvnRamLimit.ended(EVENTS));
        assertEquals(1, AgvnRamLimit.ended(EVENTS.replace("oom_kill 0", "oom_kill 1")));
        assertEquals("not readable", -1, AgvnRamLimit.ended(""));
        assertTrue(AgvnRamLimit.more(0, 1));
        assertFalse("ended before this game", AgvnRamLimit.more(1, 1));
        assertFalse("not known when it started", AgvnRamLimit.more(-1, 1));
        assertFalse(AgvnRamLimit.more(0, -1));
    }
}
