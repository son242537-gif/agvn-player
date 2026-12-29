/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.StringReader;
import java.util.Arrays;

public class AgvnDx12Test {
    @Test
    public void aLoadedD3d12IsSeenInTheProcess() throws Exception {
        String other = "7f00-7f01 r--p 00000000 fd:00 12  /data/x/.wine/drive_c/windows/system32/d3d11.dll\n"
                + "7f02-7f03 rw-p 00000000 00:00 0 \n";
        assertFalse(AgvnDx12.has(new StringReader(other)));
        assertTrue(AgvnDx12.has(new StringReader(other
                + "7f04-7f05 r--p 00000000 fd:00 13  /data/x/.wine/drive_c/windows/system32/d3d12.dll\n")));
        assertTrue("the game's own copy", AgvnDx12.has(new StringReader("7f04-7f05 r--p 0 fd:00 13 /sdcard/Game/D3D12/D3D12Core.dll")));
        assertFalse(AgvnDx12.has(new StringReader("7f04-7f05 r--p 0 fd:00 13 /data/x/vkd3d12.dll.bak")));
    }

    @Test
    public void vkd3dIsOfferedOnlyWhereItRuns() {
        String config = "version=2.3.1,framerate=0,vkd3dVersion=None";
        assertTrue(AgvnDx12.offered(config, "2.3.1", true));
        assertFalse("no Vulkan 1.3", AgvnDx12.offered(config, "2.3.1", false));
        assertFalse("its start uses the old DXVK", AgvnDx12.offered(config, "1.10.3", true));
        assertFalse("it has one", AgvnDx12.offered("version=2.3.1,vkd3dVersion=2.8", "2.3.1", true));
        assertEquals("version=2.3.1,framerate=0,vkd3dVersion=2.14.1", AgvnDx12.apply(config, AgvnVkd3d.VERSION));
    }

    /** A sample that shows a splash, loads d3d12.dll and leaves with code 1: nothing was offered (30/12/2026). */
    @Test
    public void aGameThatLeavesAfterItsSplashIsRecognised() throws Exception {
        AgvnDoctorTest.load();
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = ev.started = ev.windowSeen = ev.bigWindowSeen = ev.exitKnown = true;
        ev.seconds = 14;
        ev.shownS = 13;
        assertEquals("a game that ended for another reason", null, AgvnDoctorTest.catalog.find(ev));
        ev.dx12Ended = true;
        assertEquals("dx12-ended", AgvnDoctorTest.catalog.find(ev).id());
        assertTrue(AgvnDoctorTest.catalog.byId("dx12-ended").fixes.contains(AgvnDx12.FIX));
    }

    /** UE 5.8 games stopped with it as they started: the player decides. */
    @Test
    public void theAppNeverTurnsItOnByItself() throws Exception {
        assertFalse(AgvnAutoRules.FIXES.contains(AgvnDx12.FIX) || AgvnAutoRules.SLOWER.contains(AgvnDx12.FIX));
        AgvnDoctorTest.load();
        for (String id : Arrays.asList("no-start", "closed-on-start", "crash", "directx"))
            assertTrue(id, AgvnDoctorTest.catalog.byId(id).fixes.contains(AgvnDx12.FIX));
    }
}
