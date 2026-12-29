/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** The rules by the game's kind: each only where it changes something, and only as a fix the player picks. */
public class AgvnEngineRulesTest {
    @Test
    public void bothHeapVariablesAndTheRestKept() {
        String env = AgvnEngineRules.withSafeHeap("DXVK_HUD=fps WINEESYNC=0");
        EnvVars vars = new EnvVars(env);
        assertEquals("fps", vars.get("DXVK_HUD"));
        assertEquals("0", vars.get("WINEESYNC"));
        assertEquals("1", vars.get("WINE_HEAP_DELAY_FREE"));
        assertEquals("1", vars.get("WINE_HEAP_ZERO_MEMORY"));
        assertTrue(AgvnEngineRules.heapSafe(vars));
        assertFalse(AgvnEngineRules.heapSafe(new EnvVars("WINE_HEAP_DELAY_FREE=1")));
        assertFalse("turned off by the player", AgvnEngineRules.heapSafe(new EnvVars("WINE_HEAP_DELAY_FREE=0 WINE_HEAP_ZERO_MEMORY=1")));
        assertEquals("twice is once", env, AgvnEngineRules.withSafeHeap(env));
    }

    @Test
    public void directX11OnlyForAnUnrealGameLeftToPick() {
        for (String args : Arrays.asList(null, "", "-nothreadtimeout", "-windowed ResX=1280"))
            assertTrue(args, AgvnEngineRules.picksDirectX("UNREAL", args));
        for (String args : Arrays.asList("-dx11", "-nothreadtimeout -DX12", "-d3d11", "-d3d12", "-vulkan", "-opengl4", "-sm5"))
            assertFalse(args, AgvnEngineRules.picksDirectX("UNREAL", args));
        assertFalse(AgvnEngineRules.picksDirectX("UNITY", ""));
        assertFalse(AgvnEngineRules.picksDirectX("", ""));
    }

    @Test
    public void moviesInThePictureOnlyForAKiriKiriGameThatDoesNotSay() {
        assertTrue(AgvnEngineRules.moviesOver("KIRIKIRI", ""));
        assertTrue(AgvnEngineRules.moviesOver("KIRIKIRI", "-debugwin=no"));
        assertFalse("its profile picked one", AgvnEngineRules.moviesOver("KIRIKIRI", "-vomstyle=mixer"));
        assertFalse(AgvnEngineRules.moviesOver("KIRIKIRI", AgvnFixEdits.withArgs("-debugwin=no", AgvnEngineRules.LAYER)));
        assertFalse(AgvnEngineRules.moviesOver("TYRANO", ""));
    }

    @Test
    public void whereEachIsOffered() throws Exception {
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) {
            int dx11 = p.fixes.indexOf(AgvnEngineRules.UNREAL_11), vkd3d = p.fixes.indexOf(AgvnDx12.FIX);
            assertEquals(p.id + ": DirectX 11 right before VKD3D, which is heavier", vkd3d < 0 ? -1 : vkd3d - 1, dx11);
            int heap = p.fixes.indexOf(AgvnEngineRules.HEAP);
            assertTrue(p.id + ": after what costs nothing", heap < 0 || p.fixes.indexOf("emulator-stable") < heap);
        }
        List<String> crashes = Arrays.asList("crash", "unity-crash", "closed-on-start", "report-crash");
        for (String id : crashes) assertTrue(id, AgvnDoctorTest.catalog.byId(id).fixes.contains(AgvnEngineRules.HEAP));
        for (String id : Arrays.asList("movie-crash", "report-animation", "report-sound"))
            assertTrue(id, AgvnDoctorTest.catalog.byId(id).fixes.contains(AgvnEngineRules.MOVIE));
    }

    /** What they cost on a phone was never measured: the player decides, and only for a game that runs in Wine. */
    @Test
    public void neverByItselfNorOnChayNhe() {
        for (String id : AgvnEngineRules.IDS) {
            assertFalse(id, AgvnAutoRules.FIXES.contains(id) || AgvnAutoRules.SLOWER.contains(id));
            assertFalse(id, AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_KRKR2));
            assertTrue(id, AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_WINE));
        }
    }
}
