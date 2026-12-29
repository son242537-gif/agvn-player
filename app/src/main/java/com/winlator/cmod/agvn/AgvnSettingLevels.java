/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which settings of a game its settings screen shows (ui/shortcut/ShortcutEditorV2.kt). "Đơn giản" has the few a player
 * can judge by looking at the game; "Nâng cao" has all. One that differs from AGVN's recommendation is always there, or
 * a player would look for what they changed. A "Chạy nhẹ" game has only those that do something in it. Pure Java.
 */
public final class AgvnSettingLevels {
    /** Where the player's choice between the two is kept, for every game. */
    public static final String PREF_ALL = "agvn_settings_all";

    /** The screen's tabs, by its own key, with the settings of each. A new setting is entered here too. */
    static final Map<String, List<String>> TABS = new LinkedHashMap<>();

    static {
        TABS.put("Chung", Arrays.asList("name", "environment", "openEnvironment", "audio", "fullscreen", "noNetwork", "hud",
                "dxvkHud", "locale", "midi", "saves"));
        TABS.put("Hình ảnh", Arrays.asList("screen", "customScreen", "renderer", "surfaceFormat", "trueDisplayX",
                "displayXPerformance", "displayXRefresh", "displayXBuffers", "displayXPrecise", "presentMode", "rendererDriver", "filter",
                "graphicsDriver", "driverVersion", "extensions", "renderingMode", "vulkanVersion", "gpuName", "maxMemory",
                "driverPresentMode", "syncFrame", "presentWait", "resourceType", "bcn", "bcnType", "bcnCache"));
        TABS.put("Tương thích", Arrays.asList("wrapper", "dxvk", "vkd3d", "vkd3dLevel", "fpsLimit", "frameLatency", "async",
                "asyncCache", "ddraw", "csmt", "strictShader", "offscreen", "wineRenderer", "videoMemory", "emulator",
                "fexcore", "fexcorePreset", "box64", "box64Preset"));
        TABS.put("Điều khiển", Arrays.asList("controls", "exclusiveInput", "xinput", "dinput", "disableXinput",
                "relativeMouse", "disableMouse", "simulatedTouch"));
        TABS.put("Môi trường chạy", Collections.singletonList("variables"));
        TABS.put("Nâng cao", Arrays.asList("startup", "syncCpu", "cpu", "sharpness", "sharpnessLevel", "sharpnessDenoise",
                "arguments", "components"));
    }

    private static final List<String> SIMPLE = Arrays.asList("name", "environment", "fullscreen", "hud", "locale", "saves",
            "screen", "customScreen", "controls");
    /** Moving a "Chạy nhẹ" game to another environment moves its card, with the settings and the saves. */
    private static final List<String> LIGHT = Arrays.asList("name", "environment", "fullscreen", "saves", "controls");

    private AgvnSettingLevels() {}

    /** {@code changed}: the settings that differ from the recommendation. */
    public static boolean shown(String id, boolean light, boolean all, Collection<String> changed) {
        if (light) return LIGHT.contains(id);
        return all || SIMPLE.contains(id) || changed.contains(id);
    }

    /** False for a tab that would be empty. */
    public static boolean tabShown(String tab, boolean light, boolean all, Collection<String> changed) {
        for (String id : TABS.getOrDefault(tab, Collections.emptyList())) if (shown(id, light, all, changed)) return true;
        return false;
    }
}
