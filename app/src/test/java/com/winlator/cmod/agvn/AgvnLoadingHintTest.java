/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Three small things of 01/12/2026: "Game đang nạp…" for a Windows game that shows no frame while it works, the
 * "Tua nhanh" key of an RPG Maker game, and the text of "Chia sẻ cấu hình".
 */
public class AgvnLoadingHintTest {
    @Test
    public void aGameThatWorksWithoutShowingAFrameIsLoading() {
        // Wizard School Exchange Student (Unity): one frame, then 46 s of loading on a black screen
        assertTrue(AgvnLoadingHint.loading(250, 3_000, 0.97, false, false));
        assertTrue(AgvnLoadingHint.loading(250, 46_000, 0.6, false, false));
        assertFalse("it drew a moment ago", AgvnLoadingHint.loading(250, 2_900, 0.97, false, false));
        assertFalse("its threads rest: frozen or waiting, not loading",
                AgvnLoadingHint.loading(250, 30_000, 0.1, false, false));
        assertFalse("the threads cannot be read", AgvnLoadingHint.loading(250, 30_000, -1, false, false));
        assertFalse("a game that draws only when its picture changes: a visual novel waiting for a tap",
                AgvnLoadingHint.loading(0, 600_000, 0.9, false, false));
        assertFalse("paused by the player", AgvnLoadingHint.loading(250, 30_000, 0.9, true, false));
        assertFalse("the app's own start line still shows", AgvnLoadingHint.loading(250, 30_000, 0.9, false, true));
        assertEquals("0:03", AgvnLoadingHint.clock(3_400));
        assertEquals("0:46", AgvnLoadingHint.clock(46_000));
        assertEquals("2:05", AgvnLoadingHint.clock(125_999));
    }

    @Test
    public void theFastKeyIsAddedOnceToKeysThePlayerArranged() {
        AgvnLightLayout layout = AgvnLightLayout.parse(AgvnLayouts.RPG, "{}", AgvnHtmlGame.RUNNER_RGSS);
        int before = layout.elements.size();
        assertTrue(AgvnFastForward.add(layout, "Tua nhanh"));
        assertFalse("there already", AgvnFastForward.add(layout, "Tua nhanh"));
        assertEquals(before + 1, layout.elements.size());
        AgvnLightLayout.Element key = layout.elements.get(before);
        assertEquals(Arrays.asList(AgvnFastForward.BINDING), Arrays.asList(key.bindings));
        assertEquals("no key of a keyboard: the toolkit takes it out before the runner's keys",
                AgvnLightActions.NONE, AgvnLightActions.of(AgvnFastForward.BINDING));
        // it survives being saved with the player's own keys
        AgvnLightLayout again = AgvnLightLayout.parse(AgvnLayouts.RPG, "{}", AgvnHtmlGame.RUNNER_RGSS);
        assertTrue(again.load(layout.toJson()));
        assertFalse(AgvnFastForward.add(again, "Tua nhanh"));

        assertTrue("the app's own key set: at every start", AgvnFastForward.adds(false, true));
        assertTrue("the player's own keys, first start with this version", AgvnFastForward.adds(true, false));
        assertFalse("offered before: a key the player took away stays away", AgvnFastForward.adds(true, true));
        assertEquals("a key set with it, given to a Windows game: a key that does nothing",
                com.winlator.cmod.inputcontrols.Binding.NONE,
                com.winlator.cmod.inputcontrols.Binding.fromString(AgvnFastForward.BINDING));
    }

    @Test
    public void theSharedConfigurationSaysWhatTheGameRunsWith() {
        Map<String, String> game = new LinkedHashMap<>(), container = new LinkedHashMap<>();
        game.put("screenSize", "960x544");
        game.put("envVars", "DXVK_FRAME_RATE=30\nWINEDEBUG=-all");
        container.put("wineVersion", "proton-9.0-arm64ec");
        container.put("screenSize", "1280x720");
        container.put("dxwrapper", "dxvk");
        container.put("audioDriver", "");
        String text = AgvnConfigShare.compose("Wizard School", "UNITY", "", game, container, null,
                "AGVN Player: thông tin máy\nGPU: Adreno (TM) 830\n");
        assertEquals("AGVN Player: cấu hình game\nGame: Wizard School\nEngine: UNITY\nChạy bằng: wine\n"
                + "Để dùng: trong thư viện AGVN Player, chạm ⋮ ở đúng game này rồi chọn \"Nhận cấu hình\".\n\n"
                + "[Cài đặt riêng của game]\nscreenSize=960x544\nenvVars=DXVK_FRAME_RATE=30 WINEDEBUG=-all\n\n"
                + "[Cài đặt của container, dùng khi game không đặt riêng]\n"
                + "wineVersion=proton-9.0-arm64ec\ndxwrapper=dxvk\n\n"
                + "[Máy]\nAGVN Player: thông tin máy\nGPU: Adreno (TM) 830\n", text);
        String plain = AgvnConfigShare.compose("Game", null, "renpy", new LinkedHashMap<>(), container, null, null);
        assertTrue(plain.contains("Chạy bằng: renpy\n"));
        assertTrue(plain.contains("(không có: game dùng cài đặt của container)\n"));
        assertTrue(plain.contains("screenSize=1280x720\n"));
    }
}
