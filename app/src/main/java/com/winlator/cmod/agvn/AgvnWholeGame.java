/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One game in a copy of the whole library ({@link AgvnWholeCopy}): what tells it from others, where the phone that opens
 * the copy may have it in another place, and what the player set for it. Pure Java.
 */
final class AgvnWholeGame {
    /**
     * Settings of {@link AgvnReimport#PLAYER} that are of the phone they were made on: its driver, how it draws, and what
     * its strength gave. Another phone has its own, as with a profile ({@link AgvnProfileSettings}).
     */
    static final Set<String> PHONE = new HashSet<>(Arrays.asList("screenSize", "graphicsDriver", "graphicsDriverConfig",
            "fexcoreVersion", "box64Version", "syncCpuTopology", "cpuList", "midiSoundFont", "autoMesaGlVersionOverride",
            "rendererNative", "useDisplayX", "trueDisplayX", "displayXPerformanceMode", "displayXPresentAtRefreshRate",
            "displayXBackPressure", "displayXPrecisePresentation", "rendererPresentMode", "rendererDriverId",
            "rendererFilterMode", "rendererSwapRB", "graphicsFpsPreset", "nativeFpsLimiterEnabled", "nativeFpsLimit",
            "agvnVsyncPacing", AgvnMainFirst.EXTRA, "agvnFrameLockFps", AgvnQuality.EXTRA_QUALITY, AgvnGameImporter.EXTRA_TIER,
            AgvnGameImporter.EXTRA_TEXTURE_POOL, AgvnGameImporter.EXTRA_TIER_RULES));
    /** The key set of the game is {@link #keys}, as its number is another one on another phone. */
    private static final List<String> KEYS = Arrays.asList(AgvnLayouts.EXTRA_PROFILE, AgvnLayouts.EXTRA_AUTO,
            AgvnLayouts.EXTRA_KIND, AgvnControlsFork.EXTRA_OWN);
    static final String FAVORITE = "favorite";
    private static final String SETTING = "set.";

    /** Its id in the library, "" for none; and its name there. */
    String id = "", name = "";
    /** The name of its folder ({@link AgvnGameTitle#folderName}), and its program in it, "" when it has none. */
    String folder = "", exe = "";
    String engine = "", runner = "";
    /** The key set the player picked for it, as {@link AgvnWholeCopy} names it, or "". */
    String keys = "";
    final Map<String, String> settings = new LinkedHashMap<>();

    /** Takes the player's settings of a card with these {@code extras}; {@link #keys} but for a game's own ones. */
    void take(Map<String, String> extras) {
        id = extras.getOrDefault("uuid", "");
        engine = extras.getOrDefault(AgvnGameImporter.EXTRA_ENGINE, "");
        runner = extras.getOrDefault(AgvnHtmlGame.EXTRA_RUNNER, "");
        for (String key : AgvnReimport.PLAYER) {
            String value = extras.getOrDefault(key, "");
            if (!value.isEmpty() && !KEYS.contains(key)) settings.put(key, value);
        }
        if (!extras.getOrDefault(FAVORITE, "").isEmpty()) settings.put(FAVORITE, extras.get(FAVORITE));
        int pick = AgvnLightPick.picked(extras.get(AgvnLayouts.EXTRA_PROFILE), extras.get(AgvnLayouts.EXTRA_AUTO));
        boolean everywhere = pick == AgvnLightPick.OFF || pick > 0 && AgvnControlsFork.isReservedId(pick);
        if (everywhere) settings.put(AgvnLayouts.EXTRA_PROFILE, extras.get(AgvnLayouts.EXTRA_PROFILE).trim());
        else if (pick > 0) keys = String.valueOf(pick);
    }

    /** What a card on this phone gets of the settings; "" for one that goes. {@code same}: they are of a phone like it. */
    Map<String, String> settings(boolean same) {
        Map<String, String> mine = new LinkedHashMap<>(settings);
        if (!same) mine.keySet().removeAll(PHONE);
        Map<String, String> out = AgvnReimport.kept(mine, new LinkedHashMap<>());
        if (mine.containsKey(FAVORITE)) out.put(FAVORITE, mine.get(FAVORITE));
        return out;
    }

    String text() {
        StringBuilder out = new StringBuilder();
        line(out, "id", id);
        line(out, "name", name);
        line(out, "folder", folder);
        line(out, "exe", exe);
        line(out, "engine", engine);
        line(out, "runner", runner);
        line(out, "keys", keys);
        for (Map.Entry<String, String> e : settings.entrySet()) line(out, SETTING + e.getKey(), e.getValue());
        return out.toString();
    }

    private static void line(StringBuilder out, String key, String value) {
        if (!value.isEmpty() && value.indexOf('\n') < 0) out.append(key).append('=').append(value).append('\n');
    }

    /** Of {@link #text}. Settings this app does not know are left out: the file may come from anywhere. */
    static AgvnWholeGame parse(String text) {
        AgvnWholeGame game = new AgvnWholeGame();
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq), value = line.substring(eq + 1);
            if (key.startsWith(SETTING)) {
                String name = key.substring(SETTING.length());
                if (AgvnReimport.PLAYER.contains(name) || name.equals(FAVORITE)) game.settings.put(name, value);
                continue;
            }
            switch (key) {
                case "id": game.id = value; break;
                case "name": game.name = AgvnProfile.cleanName(value); break;
                case "folder": game.folder = value; break;
                case "exe": game.exe = value; break;
                case "engine": game.engine = value; break;
                case "runner": game.runner = value; break;
                case "keys": game.keys = value; break;
                default: break;
            }
        }
        return game;
    }
}
