/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** Turnip's faults of some chips: their fixes come early or late in the list, and on those chips only. */
public class AgvnTurnipChipsTest {
    @Test
    public void onlyTheChipsThatHaveTheFault() {
        for (String gpu : Arrays.asList("Adreno (TM) 725", "Adreno (TM) 730", "Turnip Adreno (TM) 730"))
            assertTrue(gpu, AgvnTurnipChips.on(AgvnTurnipChips.EARLY, gpu) && AgvnTurnipChips.on(AgvnTurnipChips.FLUSH, gpu));
        assertFalse(AgvnTurnipChips.on(AgvnTurnipChips.EARLY, "Adreno (TM) 750"));
        assertTrue(AgvnTurnipChips.on(AgvnTurnipChips.FLUSH, "Adreno (TM) 750"));
        for (String gpu : Arrays.asList("Adreno (TM) 619", "Adreno (TM) 710", "Adreno (TM) 740", "Adreno (TM) 830",
                "Mali-G725", "PowerVR B-Series BXM-8-256", "", null)) {
            assertFalse(gpu, AgvnTurnipChips.on(AgvnTurnipChips.EARLY, gpu));
            assertFalse(gpu, AgvnTurnipChips.on(AgvnTurnipChips.FLUSH, gpu));
        }
    }

    @Test
    public void theOtherFlagsOfTheGameStay() {
        assertEquals("IR3_SHADER_DEBUG=noearlypreamble", AgvnTurnipChips.withShaderFlag("", "", "noearlypreamble"));
        assertEquals("WINEESYNC=1 IR3_SHADER_DEBUG=nofp16,noearlypreamble",
                AgvnTurnipChips.withShaderFlag("WINEESYNC=1 IR3_SHADER_DEBUG=nofp16", "nocache", "noearlypreamble"));
        assertEquals("the container's", "IR3_SHADER_DEBUG=nocache,noearlypreamble",
                AgvnTurnipChips.withShaderFlag("", "nocache", "noearlypreamble"));
    }

    @Test
    public void theCheapFixIsFirstAndTheSlowOneLast() throws Exception {
        AgvnDoctorTest.load();
        for (String id : Arrays.asList("report-artifacts", "gpu-lost"))
            assertEquals(id, AgvnTurnipChips.EARLY, AgvnDoctorTest.catalog.byId(id).fixes.get(0));
        for (String id : Arrays.asList("report-artifacts", "report-flicker")) {
            List<String> fixes = AgvnDoctorTest.catalog.byId(id).fixes;
            for (String before : Arrays.asList(AgvnTurnipChips.EARLY, "turnip-nolrz", "render-sysmem", "dxvk-other", "driver-other"))
                assertTrue(id + ": " + before, fixes.indexOf(before) >= 0 && fixes.indexOf(before) < fixes.indexOf(AgvnTurnipChips.FLUSH));
        }
        assertFalse("the app never slows a game down that much by itself",
                AgvnAutoRules.FIXES.contains(AgvnTurnipChips.FLUSH) || AgvnAutoRules.SLOWER.contains(AgvnTurnipChips.FLUSH));
    }
}
