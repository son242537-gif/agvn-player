/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A Unity 2022.3 game (D3D11, Adreno 830, 0.1.74, 03/11/2026) froze black at 0% CPU right after DXVK made its swap
 * chain again in FIFO: the end of its wine-cuoi.txt.
 */
public class AgvnSwapchainStuckTest {
    static final List<String> REPORT = Arrays.asList(
            "info:  Presenter: Actual swap chain properties:",
            "info:    Present mode: VK_PRESENT_MODE_IMMEDIATE_KHR (dynamic: yes)",
            "info:    Buffer size:  1280x720",
            "info:    Image count:  4",
            "info:    Exclusive FS: 1",
            "warn:  DXGI: MakeWindowAssociation: Ignoring flags",
            "warn:  DxgiSwapChain::GetFrameStatistics: Frame statistics may be inaccurate",
            "wine: setpriority 6 for pid -1 failed: 3",
            "info:  DXVK: Using 8 compiler threads",
            "info:  Presenter: Actual swap chain properties:",
            "info:    Present mode: VK_PRESENT_MODE_FIFO_KHR (dynamic: yes)",
            "info:    Buffer size:  1280x720",
            "info:    Image count:  4",
            "info:    Exclusive FS: 1");

    /**
     * Fuck Everything (Unity 6000.3, Adreno 825, 0.1.112, 30/11/2026): the end of its wine-cuoi.txt. It made its swap
     * chain twice at start, drew its logo, loaded steam_api64.dll and froze 1-2 s later; Present Wait and frame sync
     * changed nothing.
     */
    static final List<String> FUCK_EVERYTHING = Arrays.asList(
            "info:  Presenter: Actual swap chain properties:",
            "info:    Present mode: VK_PRESENT_MODE_IMMEDIATE_KHR (dynamic: yes)",
            "info:    Buffer size:  640x360",
            "info:    Exclusive FS: 1",
            "warn:  DXGI: MakeWindowAssociation: Ignoring flags",
            "info:  DXVK: Using 8 compiler threads",
            "info:  Presenter: Actual swap chain properties:",
            "info:    Present mode: VK_PRESENT_MODE_IMMEDIATE_KHR (dynamic: yes)",
            "info:    Buffer size:  640x360",
            "info:    Exclusive FS: 1",
            "[AGVN] ×7 nữa: wine: setpriority 6 for pid -1 failed: 3",
            "00e0:warn:module:find_builtin_dll cannot find builtin library for L\"\\\\??\\\\D:\\\\FUCK-EVERYTHING-AGVN-PLAYER"
                    + "\\\\Fuck Everything_Data\\\\Plugins\\\\x86_64\\\\steam_api64.dll\"",
            "00e0:warn:virtual:map_pe_header noexec file system, falling back to read",
            "00e0:warn:seh:dispatch_exception EXCEPTION_WINE_CXX_EXCEPTION exception (code=e06d7363) raised",
            "[AGVN] ×51 nữa: warn:seh:dispatch_exception EXCEPTION_WINE_CXX_EXCEPTION exception (code=e06d7363) raised",
            "00e4:warn:fshack:fs_hack_point_user_to_real (0,160) not transformed.",
            "00e0:warn:esync:get_object Failed to retrieve fd for handle 0x3d8, status 0xc0000002.");

    @Test
    public void notWhenTheGameLoadedADllAfterIt() {
        assertFalse("steam_api64.dll after the last swap chain: the game ran past it",
                AgvnSwapchainStuck.lastWords(FUCK_EVERYTHING));
        List<String> noise = new ArrayList<>(REPORT);
        noise.add("01f0:warn:winsock:try_send sendmsg: Operation not permitted");
        noise.add("00e4:warn:fshack:fs_hack_point_user_to_real (565,253) not transformed.");
        noise.add("[AGVN] ×9 nữa: warn:module:load_dll Failed to load module");
        assertTrue("a background thread's lines, input, and the app's counts are not the game going on",
                AgvnSwapchainStuck.lastWords(noise));
        List<String> before = new ArrayList<>(FUCK_EVERYTHING.subList(11, 12));
        before.addAll(REPORT);
        assertTrue("a DLL loaded before the last swap chain", AgvnSwapchainStuck.lastWords(before));
    }

    @Test
    public void madeAgainAndNothingAfter() {
        assertTrue(AgvnSwapchainStuck.lastWords(REPORT));
        List<String> wineAfter = new ArrayList<>(REPORT);
        wineAfter.add("err:module:import_dll Library foo.dll not found");
        wineAfter.add("[AGVN] ×3 dòng lặp lại");
        assertTrue("Wine's own lines and the app's notes are not DXVK's", AgvnSwapchainStuck.lastWords(wineAfter));
    }

    @Test
    public void notWhenDxvkWentOnOrMadeItOnce() {
        List<String> wentOn = new ArrayList<>(REPORT);
        wentOn.add("info:  D3D11CoreCreateDevice: Probing D3D_FEATURE_LEVEL_11_1");
        assertFalse(AgvnSwapchainStuck.lastWords(wentOn));
        List<String> wentOnWarn = new ArrayList<>(REPORT);
        wentOnWarn.add("warn:  DXGI: MakeWindowAssociation: Ignoring flags");
        assertFalse(AgvnSwapchainStuck.lastWords(wentOnWarn));
        assertFalse("its first swap chain only: a game that ran on, as most do",
                AgvnSwapchainStuck.lastWords(REPORT.subList(9, REPORT.size())));
        assertFalse("no DXVK at all", AgvnSwapchainStuck.lastWords(Arrays.asList("fixme:ntdll:foo", "err:x11:bar")));
    }
}
