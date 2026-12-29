/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The game's exit code, as su-kien.txt says it and as the doctor reads it. */
public class AgvnGameEndTest {
    @Test
    public void crashCodesAreTheWindowsErrors() {
        assertTrue(AgvnGameEnd.crash(0xC0000005));
        assertTrue(AgvnGameEnd.crash(0xC0000409));
        assertFalse("told to end", AgvnGameEnd.crash(AgvnGameEnd.CONTROL_C));
        assertFalse(AgvnGameEnd.crash(0));
        assertFalse(AgvnGameEnd.crash(1));
        assertFalse("-1 from a program that could not start .NET", AgvnGameEnd.crash(0xFFFFFFFF));
    }

    @Test
    public void theDoctorGetsTheCrashCodeOfThisSession() {
        AgvnSessionTrack.start(1000L);
        assertEquals(0, AgvnGameEnd.crashCode());
        AgvnGameEnd.ended(0xC0000005);
        assertEquals(0xC0000005, AgvnGameEnd.crashCode());
        AgvnSessionTrack.start(2000L);
        assertEquals("a new session forgets it", 0, AgvnGameEnd.crashCode());
        AgvnGameEnd.ended(0);
        assertEquals(0, AgvnGameEnd.crashCode());
        assertEquals("0xC0000005 (lỗi truy cập bộ nhớ)", AgvnGameEnd.code(0xC0000005));
        assertEquals("exit(-1) is no crash", "0xFFFFFFFF", AgvnGameEnd.code(-1));
        assertEquals("0xC0000017 (game văng)", AgvnGameEnd.code(0xC0000017));
    }

    /** A game that ended by itself with 0xC0000005 after {@code seconds}, nothing in Wine's log. */
    private static AgvnEvidence crashedAfter(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = ev.exitKnown = ev.exitCrash = true;
        ev.params.put("crash", "mã thoát " + AgvnGameEnd.code(0xC0000005)); // AgvnMlangFix.evidence
        ev.seconds = seconds;
        return ev;
    }

    private static String found(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        return f == null ? null : f.id();
    }

    @Test
    public void aCrashCodeInTheFirstMinuteIsACrash() throws Exception {
        AgvnDoctorTest.load();
        AgvnEvidence ev = crashedAfter(5); // the samples on the POCO: 4 to 6 s, FEXCore, no line of Wine's
        assertEquals("crash", found(ev));
        String cause = AgvnDoctorTest.catalog.find(ev).cause();
        assertTrue(cause, cause.contains("mã thoát 0xC0000005 (lỗi truy cập bộ nhớ)"));
        ev.changed = true;
        assertEquals("crash-after-change", found(ev));
        ev = crashedAfter(40); // it showed its picture for a while
        ev.started = ev.bigWindowSeen = ev.windowSeen = true;
        assertEquals("crash", found(ev));
        ev.exitCrash = false;
        assertNull("a code of its own", found(ev));
    }

    @Test
    public void aGameThatCrashesOnlyAsItClosesDidNot() throws Exception {
        AgvnDoctorTest.load();
        AgvnEvidence ev = crashedAfter(40);
        ev.started = ev.bigWindowSeen = ev.windowSeen = true;
        ev.calmMs = 8_000; // "Exit" in its own menu, 3 s to close, 5 s until the app heard of it
        assertNull("left by its own menu", found(ev));
        ev.calmMs = 30_000;
        assertEquals("crash", found(ev));
        ev.seconds = 300;
        assertNull("it played well", found(ev));
        ev.seconds = 40;
        ev.stopped = true;
        assertNull("the app stopped it meanwhile", found(ev));
        ev.stopped = false;
        ev.endedByGame = false;
        ev.playerQuit = true;
        assertNull("the player closed it", found(ev));
        ev = crashedAfter(20);
        ev.calmMs = 1_000;
        assertEquals("taps on a black screen ask nothing", "crash", found(ev));
        ev.bigWindowSeen = ev.windowSeen = true;
        assertNull("nor did an old game that seldom draws, left the same way, fail to start", found(ev));
    }

    @Test
    public void whatTheListKnowsBetterStays() throws Exception {
        AgvnDoctorTest.load();
        AgvnEvidence ev = crashedAfter(5);
        ev.dotNet = true;
        ev.changed = true;
        assertEquals("dotnet-crash", found(ev));
        ev = crashedAfter(5);
        ev.chromium = true;
        assertEquals("chromium-closed", found(ev));
        ev = crashedAfter(5);
        ev.lowRamFreeMb = 300;
        assertEquals("low-ram-end", found(ev));
        ev = crashedAfter(5);
        ev.helperExe = true;
        assertEquals("not-a-game", found(ev));
        ev = crashedAfter(50);
        ev.started = ev.bigWindowSeen = ev.windowSeen = true;
        ev.stretchS = 2; // The Agnietta: 50 s of loading, its first frames, and the end
        assertEquals("closed-on-start", found(ev));
    }

    @Test
    public void theLastInputIsCountedToTheGamesEnd() {
        assertEquals("no input so far", Long.MAX_VALUE, AgvnMemoryWatch.sinceInput(0, 90_000, 500));
        assertEquals("pressed at 80 s, ended at 89.5 s, read at 90 s", 9_500, AgvnMemoryWatch.sinceInput(80_000, 90_000, 500));
    }
}
