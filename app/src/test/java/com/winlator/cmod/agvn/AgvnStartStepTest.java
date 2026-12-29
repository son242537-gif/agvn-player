/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.R;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class AgvnStartStepTest {
    private static AgvnEvidence ended(long seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.seconds = seconds;
        return ev;
    }

    @Test
    public void theStepIsTheFurthestTheStartCame() {
        AgvnEvidence ev = ended(9);
        assertEquals(AgvnStartStep.WINE, AgvnStartStep.of(ev, false));
        assertEquals(AgvnStartStep.WINDOW, AgvnStartStep.of(ev, true));
        ev.crashed = true; // a program ran in Wine, whatever its desktop drew
        assertEquals(AgvnStartStep.WINDOW, AgvnStartStep.of(ev, false));
        ev.windowSeen = true;
        assertEquals(AgvnStartStep.PICTURE, AgvnStartStep.of(ev, true));
        ev.started = ev.bigWindowSeen = true;
        assertEquals(AgvnStartStep.SHOWN, AgvnStartStep.of(ev, true));
    }

    @Test
    public void aGameThatStartedWellHasNone() {
        AgvnEvidence ev = ended(600);
        ev.started = ev.bigWindowSeen = ev.windowSeen = true;
        assertNull(AgvnStartStep.of(ev, true));
        ev.crashed = true; // later than its start
        assertNull(AgvnStartStep.of(ev, true));
        AgvnEvidence left = new AgvnEvidence(); // the player left it with its picture there
        left.playerQuit = left.started = true;
        left.seconds = 20;
        assertNull(AgvnStartStep.of(left, true));
        AgvnEvidence old = ended(300); // an old game that draws little, played for five minutes
        old.windowSeen = true;
        assertNull(AgvnStartStep.of(old, true));
    }

    @Test
    public void nothingIsSaidOfWhatTheAppDidNotSee() {
        AgvnEvidence unseen = ended(5), killed = ended(5), light = ended(5);
        unseen.unseen = true;
        killed.killedReason = AgvnEvidence.REASON_LOW_MEMORY;
        light.runner = "html";
        assertNull(AgvnStartStep.of(unseen, true));
        assertNull(AgvnStartStep.of(killed, true));
        assertNull(AgvnStartStep.of(light, true));
    }

    @Test
    public void theLibraryAndTheLogNameIt() {
        AgvnEvidence ev = ended(9);
        AgvnStartStep.into(ev, true);
        assertEquals(R.string.agvn_nc_step_window, AgvnStartStep.text(ev.params));
        String note = AgvnStartStep.note(ev.params, "app chuẩn bị 3 ms");
        assertTrue(note, note.contains("giây 9") && note.contains("app chuẩn bị 3 ms"));
        Map<String, String> none = new HashMap<>();
        assertEquals(0, AgvnStartStep.text(none));
        assertEquals("", AgvnStartStep.note(none, "x"));
        assertNotEquals(0, AgvnStartStep.text(java.util.Collections.singletonMap(AgvnStartStep.STEP, AgvnStartStep.WINE)));
    }

    @Test
    public void theLogTellsHowFarItCame() {
        AgvnLaunchSteps.begin(1000);
        assertEquals("chưa chạy tới Wine", AgvnLaunchSteps.reached(0));
        AgvnLaunchSteps.wineRuns(4000);
        assertTrue(AgvnLaunchSteps.reached(0), AgvnLaunchSteps.reached(0).startsWith("app chuẩn bị 3000 ms"));
        AgvnLaunchSteps.window(6000);
        assertTrue(AgvnLaunchSteps.reached(9000), AgvnLaunchSteps.reached(9000)
                .endsWith("cửa sổ đầu tiên 2000 · khung hình đầu tiên 5000"));
    }
}
