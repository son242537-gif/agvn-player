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
    public void theBarsOfAnAdreno740() throws Exception {
        assertTrue(AgvnTurnipChips.on(AgvnTurnipChips.HINT, "Adreno (TM) 740"));
        for (String gpu : Arrays.asList("Adreno (TM) 735", "Adreno (TM) 750", "Adreno (TM) 7400", "Mali-G740", "", null))
            assertFalse(gpu, AgvnTurnipChips.on(AgvnTurnipChips.HINT, gpu));
        String on = "FD_DEV_FEATURES=enable_tp_ubwc_flag_hint=1";
        assertEquals(on, AgvnTurnipChips.withHint("", ""));
        assertEquals("once", on, AgvnTurnipChips.withHint(on, ""));
        assertEquals("the other features stay", "WINEESYNC=1 FD_DEV_FEATURES=storage_8bit=0:enable_tp_ubwc_flag_hint=1",
                AgvnTurnipChips.withHint("WINEESYNC=1 FD_DEV_FEATURES=enable_tp_ubwc_flag_hint=0:storage_8bit=0", "x=1"));
        assertEquals("the container's", "FD_DEV_FEATURES=storage_8bit=0:enable_tp_ubwc_flag_hint=1",
                AgvnTurnipChips.withHint("", "storage_8bit=0"));
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) // offered for that problem alone
            assertEquals(p.id, p.id.equals(AgvnTurnipChips.BARS), p.fixes.contains(AgvnTurnipChips.HINT));
        assertFalse(AgvnAutoRules.FIXES.contains(AgvnTurnipChips.HINT) || AgvnAutoRules.SLOWER.contains(AgvnTurnipChips.HINT));
        AgvnProblemCatalog.Problem bars = AgvnDoctorTest.catalog.byId(AgvnTurnipChips.BARS);
        assertTrue(AgvnTurnipChips.reported(bars, "Adreno (TM) 740"));
        assertFalse("not in the list, nor found in the guide", AgvnTurnipChips.reported(bars, "Adreno (TM) 830"));
        assertTrue(AgvnTurnipChips.reported(AgvnDoctorTest.catalog.byId("report-flicker"), "Mali-G57"));
        assertFalse("the app tells of it itself", AgvnTurnipChips.reported(AgvnDoctorTest.catalog.byId("gpu-lost"), "Adreno (TM) 740"));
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
