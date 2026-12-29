/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** "Ưu tiên luồng chính của game": when the thread is raised, and the lines that compare a scene with it and without. */
public class AgvnMainFirstTest {
    @Test
    public void onlyABusyMainThreadAndOnlyOnce() {
        assertFalse("off by default", AgvnMainFirst.raises(false, false, 0, 1));
        assertTrue(AgvnMainFirst.raises(true, false, 0, 0.95));
        assertFalse("it waits most of the time", AgvnMainFirst.raises(true, false, 0, 0.1));
        assertFalse("its use is not known yet", AgvnMainFirst.raises(true, false, 0, -1));
        assertFalse("the game set another priority since, or the phone refused", AgvnMainFirst.raises(true, true, 0, 0.95));
        assertFalse("as high already", AgvnMainFirst.raises(true, false, -2, 0.95));
        assertFalse("higher, by the game itself", AgvnMainFirst.raises(true, false, -4, 0.95));
    }

    @Test
    public void theSameSceneBothWaysGivesTwoLines() {
        AgvnMainFirstLog log = new AgvnMainFirstLog();
        assertNull(log.add(false, 60, 0.2, 1, 0)); // the menu, more than 3 minutes before
        for (int i = 0; i < AgvnMainFirstLog.KEEP; i++) assertNull(log.add(false, 28, 0.96, i % 4 == 0 ? 7 : 5, 0));
        assertEquals("Ưu tiên luồng chính của game TẮT, 36 lần đo cuối: FPS 28; luồng chính 96% một nhân; chạy trên nhân"
                + " 5 (75%) 7 (25%); mức ưu tiên cao 0/36 lần", log.add(true, 28, 0.96, 5, 0));
        for (int i = 0; i < 9; i++) assertNull(log.add(true, 33, 0.95, 7, -2));
        assertEquals("Ưu tiên luồng chính của game BẬT, 10 lần đo cuối: FPS 33; luồng chính 95% một nhân; chạy trên nhân"
                + " 5 (10%) 7 (90%); mức ưu tiên cao 9/10 lần", log.end());
    }

    @Test
    public void aSessionThatNeverHadItOnSaysNothing() {
        AgvnMainFirstLog log = new AgvnMainFirstLog();
        assertNull(log.end());
        log.add(false, 60, 0.5, 4, 0);
        assertNull(log.end());
    }

    @Test
    public void thePriorityAndTheCoreFromProc() {
        // field 3 is the state; the name may hold spaces and parentheses
        String stat = "4242 (My Game (x).exe) S 1 4242 0 0 -1 4194560 1 0 0 0 500 100 0 0 10 -10 27 0 99 1 1 1 1 1 1 1 1 0 0"
                + " 0 0 0 0 0 17 6 0 0 0 0 0";
        assertEquals(-10, AgvnMainFirstLog.field(stat, AgvnMainFirstLog.NICE));
        assertEquals(6, AgvnMainFirstLog.field(stat, AgvnMainFirstLog.CORE));
        assertEquals("the thread is gone", AgvnMainFirstLog.UNKNOWN, AgvnMainFirstLog.field("", AgvnMainFirstLog.NICE));
        assertEquals(AgvnMainFirstLog.UNKNOWN, AgvnMainFirstLog.field("1 (a) S 2", AgvnMainFirstLog.CORE));
    }

    @Test
    public void theGameIsTheProcessThatWorkedTheMost() {
        Map<String, Long> ticks = new HashMap<>();
        assertNull(AgvnLoadProbe.game(ticks));
        ticks.put("70/70", 190L); // wineserver
        ticks.put("100/100", 150L);
        ticks.put("100/101", 60L);
        assertEquals("100", AgvnLoadProbe.game(ticks));
    }
}
