/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnOwnWindowTest.START;
import static com.winlator.cmod.agvn.AgvnOwnWindowTest.desktop;
import static com.winlator.cmod.agvn.AgvnOwnWindowTest.ended;
import static com.winlator.cmod.agvn.AgvnOwnWindowTest.evidence;
import static com.winlator.cmod.agvn.AgvnOwnWindowTest.found;
import static com.winlator.cmod.agvn.AgvnOwnWindowTest.game;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.File;

/** How a session ended, told from the windows of the game's own ({@link AgvnOwnWindow}). */
public class AgvnOwnWindowEndTest {
    @Before
    public void aNewGame() throws Exception {
        AgvnDoctorTest.load();
        AgvnSessionTrack.start(START);
    }

    @Test
    public void aSmallStartWindowThePlayerClosedIsNoFailedStart() {
        // an old Unity game's resolution window, a visual novel's launcher: "Quit" pressed in it
        desktop(31);
        game(400, 480, 6);
        AgvnSessionTrack.onPress();
        AgvnGameEnd.ended(0);
        AgvnEvidence ev = ended(12);
        ev.calmMs = 6_000;
        assertFalse(ev.bigWindowSeen);
        assertNull(found(ev));
        assertFalse("nor is a fix on trial put back for it", AgvnRepairEnd.endedTooSoon(ev, false));
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"Something new\"");
        assertEquals("a message box says why the game does not open", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
        ev.lines.clear();
        ev.calmMs = Long.MAX_VALUE;
        assertEquals("nobody pressed anything", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
        ev.calmMs = 6_000;
        ev.exitClean = false; // "Play!" pressed, and the game did not come up
        assertEquals("no-start", found(ev));
        ev.exitClean = true;
        ev.windowSeen = false;
        assertEquals("it had nothing to press", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
    }

    @Test
    public void aSmallWindowIsTheGameOnceItKeepsDrawing() {
        desktop(31);
        game(320, 240, 50); // an error box, a launcher, or a small game that has not drawn much yet
        assertFalse(AgvnSessionTrack.bigWindowSeen());
        AgvnSessionTrack.noteEnd(START + 20_000);
        assertEquals("its few updates are no frames", -1, AgvnSessionTrack.frozenSecondsAtEnd());
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = evidence(20);
        assertNull("a launcher the player left", found(ev));
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"Something new\"");
        assertEquals("only an error box for 20 s", "no-start", found(ev));
        ev.frozenCpu = 0.9;
        assertNull("a thread of it still worked", found(ev));
        game(320, 240, 100);
        assertTrue(AgvnSessionTrack.started());
    }

    @Test
    public void aGameThatShowedNothingIsJudgedFromWinesStart() {
        desktop(31);
        AgvnSessionTrack.noteEnd(START + 40_000);
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = evidence(40);
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.shownS = AgvnSessionTrack.shownSecondsAtEnd();
        ev.frozenCpu = 0.02;
        assertEquals(40, ev.frozenS);
        assertEquals(0, ev.shownS);
        assertEquals("its threads wait, and nothing it drew waits for the player", "froze-waiting", found(ev));
        ev.filesOpened = 2_000;
        assertEquals("it needed more time", "froze-loading", found(ev));
        ev.filesOpened = -1;
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"File not found.\"");
        assertEquals("the program that opens the game says why", "file-not-found", found(ev));
        ev.lines.clear();
        ev.playerQuit = false;
        ev.endedByGame = ev.exitKnown = true;
        assertEquals("it closed by itself: it did not freeze", "no-start", found(ev));
    }

    @Test
    public void theGapBeforeTheFirstFrameCountsFromWinesStart() {
        // The Agnietta without the loading window: 57 s of nothing but Wine's desktop, its first frames, and the end
        desktop(31);
        AgvnSessionTrack.onPress();
        for (int i = 0; i < 19; i++) AgvnSessionTrack.onFrame(START + 57_000 + i * 50);
        AgvnSessionTrack.noteEnd(START + 59_000);
        AgvnEvidence ev = ended(59);
        ev.stretchS = AgvnSessionTrack.lastStretchSecondsAtEnd();
        ev.stretchPresses = AgvnSessionTrack.pressesInLastStretch();
        assertEquals(2, ev.stretchS);
        assertTrue(ev.closedOnStart());
        AgvnSessionTrack.start(START); // up within 10 s: nothing says it failed as it came up
        desktop(31);
        for (int i = 0; i < 30; i++) AgvnSessionTrack.onFrame(START + 4_000 + i * 100);
        AgvnSessionTrack.noteEnd(START + 8_000);
        assertEquals(-1, AgvnSessionTrack.lastStretchSecondsAtEnd());
    }
}
