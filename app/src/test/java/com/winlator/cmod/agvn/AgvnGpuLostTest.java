/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** A game that lost the GPU and stands black: found when the player leaves it, the older DXVK first on Adreno 6xx. */
public class AgvnGpuLostTest {
    private static final String LOST = "err:   DxvkSubmissionQueue: Command submission failed: VK_ERROR_DEVICE_LOST";

    @BeforeClass
    public static void load() throws Exception {
        AgvnDoctorTest.load();
    }

    /** The player left the game after {@code seconds}; it had a window. */
    private static AgvnEvidence left(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.playerQuit = ev.windowSeen = ev.bigWindowSeen = true;
        ev.seconds = seconds;
        ev.lines.add(LOST);
        return ev;
    }

    private static String found(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        return f != null ? f.id() : null;
    }

    @Test
    public void aGameThatStoodBlackIsFound() {
        AgvnEvidence ev = left(40);
        AgvnGpuLost.into(ev, true);
        assertEquals("gpu-lost", found(ev));
        assertEquals("the library knows it had no picture", "1", AgvnDoctorTest.catalog.find(ev).params.get(AgvnGpuLost.BLANK));
        assertTrue("a start that failed: the next one may try a fix by itself", AgvnAutoRules.atStart(ev));

        ev = left(40); // black frames came for a moment, then none
        ev.started = true;
        AgvnGpuLost.into(ev, true);
        assertEquals("gpu-lost", found(ev));

        ev = left(600); // it played, then stood still
        ev.started = true;
        ev.frozenS = 25;
        ev.shownS = 560;
        AgvnGpuLost.into(ev, false);
        assertEquals("gpu-lost", found(ev));
        assertFalse("it had a picture", ev.params.containsKey(AgvnGpuLost.BLANK));
        assertFalse(AgvnGpuLost.atStart(ev));
    }

    @Test
    public void notAGameThatPlayedOn() {
        AgvnEvidence ev = left(600);
        ev.started = true;
        ev.frozenS = 1;
        ev.shownS = 599;
        AgvnGpuLost.into(ev, false);
        assertFalse("left while it drew", "gpu-lost".equals(found(ev)));

        ev = left(40);
        ev.unseen = true;
        AgvnGpuLost.into(ev, true);
        assertFalse("its frames go past the app", "gpu-lost".equals(found(ev)) || AgvnGpuLost.atStart(ev));

        ev = left(40);
        ev.lines.clear();
        AgvnGpuLost.into(ev, true);
        assertFalse("nothing said of the GPU", "gpu-lost".equals(found(ev)) || ev.params.containsKey(AgvnGpuLost.BLANK));

        ev = left(2);
        AgvnGpuLost.into(ev, false);
        assertFalse("left at once", "gpu-lost".equals(found(ev)));
    }

    @Test
    public void theOlderDxvkFirstOnlyThere() {
        List<String> ids = AgvnDoctorTest.catalog.byId(AgvnGpuLost.PROBLEM).fixes;
        assertTrue(ids.indexOf(AgvnGpuLost.FIX) > 0);
        for (String gpu : Arrays.asList("Adreno (TM) 619", "Turnip Adreno (TM) 640", "Adreno (TM) 660")) {
            List<String> order = AgvnGpuLost.order(ids, gpu, "2.3.1");
            assertEquals(gpu, AgvnGpuLost.FIX, order.get(0));
            assertEquals("none lost, none twice", ids.size(), order.size());
            assertTrue(order.containsAll(ids));
        }
        assertEquals("on the older one already", ids, AgvnGpuLost.order(ids, "Adreno (TM) 619", "1.10.3"));
        for (String gpu : Arrays.asList("Adreno (TM) 740", "Adreno (TM) 506", "Mali-G615 MC2", "Adreno (TM) 6190"))
            assertEquals(gpu, ids, AgvnGpuLost.order(ids, gpu, "2.3.1"));
        assertEquals(ids, AgvnGpuLost.order(ids, null, "2.3.1"));
    }
}
