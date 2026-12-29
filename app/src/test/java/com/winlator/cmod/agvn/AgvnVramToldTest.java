/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;

/** A slow game that picks its graphics by video memory is told less of it: a fix, never by itself. */
public class AgvnVramToldTest {
    @Test
    public void lessForAWeakerPhoneNeverUnderTwoGigabytes() {
        assertEquals(4096, AgvnVramTold.megabytes(DeviceTier.FLAGSHIP));
        assertEquals(2048, AgvnVramTold.megabytes(DeviceTier.TRUNG_BINH));
        assertEquals(2048, AgvnVramTold.megabytes(DeviceTier.YEU));
        String config = "vulkanVersion=1.3;version=x;maxDeviceMemory=0;presentMode=mailbox";
        assertEquals("vulkanVersion=1.3;version=x;maxDeviceMemory=2048;presentMode=mailbox", AgvnVramTold.apply(config, "2048"));
        assertTrue(AgvnVramTold.asMeasured("0"));
        assertTrue(AgvnVramTold.asMeasured(""));
        assertFalse("the player's own number", AgvnVramTold.asMeasured("8192"));
    }

    @Test
    public void onlyForGamesThatMayPickAndNotDirectX9() {
        assertTrue(AgvnVramTold.picks(GameExeResolver.Engine.UNREAL));
        assertTrue(AgvnVramTold.picks(GameExeResolver.Engine.UNKNOWN));
        assertFalse(AgvnVramTold.picks(GameExeResolver.Engine.KIRIKIRI));
        assertFalse(AgvnVramTold.picks(GameExeResolver.Engine.RPGMAKER));
        assertTrue(AgvnVramTold.oldDirectX(Arrays.asList("d3d9", "kernel32")));
        assertFalse("DirectX 9 or 11", AgvnVramTold.oldDirectX(Arrays.asList("d3d11", "d3d9", "dxgi")));
        assertFalse(AgvnVramTold.oldDirectX(Collections.singletonList("kernel32")));
        assertFalse(AgvnVramTold.oldDirectX(null));
    }

    @Test
    public void offeredOnlyForAReportedSlowGame() throws IOException {
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all())
            assertEquals(p.id, p.id.equals("report-slow"), p.fixes.contains(AgvnVramTold.FIX));
        assertTrue(AgvnRepair.keys().contains("graphicsDriverConfig"));
        assertTrue(AgvnRepairFixes.IDS.contains(AgvnVramTold.FIX));
        assertFalse(AgvnFixes.fits(AgvnVramTold.FIX, AgvnHtmlGame.RUNNER_HTML));
    }
}
