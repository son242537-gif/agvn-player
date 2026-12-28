/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A game added again keeps what the player set. "Thêm game" on a folder already in the library ("Cập nhật") wrote its
 * entry anew from the profile and the phone's tier, and kept only its id, favourite mark, last run, cover and runner:
 * the driver, screen, Đồ họa, DXVK, the driver's options (as "Tắt Present Wait"), keys and FPS the player had chosen
 * were gone (maintainer's report, 01/12/2026). Now each setting of {@link #PLAYER} stays as the player left it; only a
 * profile "settings" value the player never changed follows a new profile ({@link #keep}). The variables, arguments and
 * language stay with what the profile gave when they were written, so the next start follows a profile edited since and
 * keeps the player's own ({@link AgvnProfileEnv}). The folder's facts (its exe, engine, index) are found again.
 * Pure Java.
 */
final class AgvnReimport {
    /** What the player sets for a game: the settings page, the in-game menu, "Đồ họa", keys, camera, FPS. */
    static final List<String> PLAYER = Arrays.asList("screenSize", "graphicsDriver", "graphicsDriverConfig", "dxwrapper",
            "dxwrapperConfig", "audioDriver", "emulator", "fexcoreVersion", "box64Version", "fexcorePreset",
            "box64Preset", "controlsProfile", "fullscreenStretched", "inputType", "exclusiveXInput", "disableXinput",
            "enableRelativeMouse", "disableMouse", "simTouchScreen", "syncCpuTopology", "cpuList", "startupSelection",
            "sharpnessEffect", "sharpnessLevel", "sharpnessDenoise", "midiSoundFont", "lc_all", "hudMode", "execArgs",
            "envVars", "wincomponents", "autoMesaGlVersionOverride", "rendererNative", "useDisplayX", "trueDisplayX",
            "surfaceFormat", "displayXPerformanceMode", "displayXPresentAtRefreshRate", "displayXBackPressure",
            "displayXPrecisePresentation", "rendererPresentMode", "rendererDriverId", "rendererFilterMode",
            "rendererSwapRB", "graphicsColorMode", "graphicsFilterMode", "graphicsFpsPreset", "graphicsPostFXMode",
            "graphicsSharpness", "nativeFpsLimiterEnabled", "nativeFpsLimit", "agvnVsyncPacing", "gameSavesEnabled",
            "autoSaveBackup", AgvnQuality.EXTRA_QUALITY, AgvnGameImporter.EXTRA_TIER, AgvnGameImporter.EXTRA_TEXTURE_POOL,
            "agvnCamera", "agvnControls", "agvnControlsAuto", "agvnControlsOwn", "agvnControlsHidden", AgvnPadPlay.EXTRA, "agvnFit",
            "agvnFitWindow", "agvnSharp", "agvnUnityOwnQuality", "agvnRgssFrameSkip", "agvnFrameLockFps",
            AgvnMenuChoices.SOFT_STRETCH,
            AgvnProfileArgs.EXTRA, AgvnProfileEnv.EXTRA, AgvnProfileLocale.EXTRA);

    private AgvnReimport() {}

    /** The extras of a library entry's file ("[Extra Data]", key=value), in order; empty when it is not there. */
    static Map<String, String> extras(File desktopFile) {
        Map<String, String> out = new LinkedHashMap<>();
        if (desktopFile == null || !desktopFile.isFile()) return out;
        boolean extra = false;
        for (String line : FileUtils.readLines(desktopFile)) {
            if (line.startsWith("[")) extra = line.trim().equals("[Extra Data]");
            int eq = line.indexOf('=');
            if (extra && eq > 0) out.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return out;
    }

    /** The "settings" of the profile file the entry was written from (its copy in profiles/), empty without one. */
    static Map<String, String> profileSettings(String profilePath) {
        try {
            if (profilePath == null || profilePath.isEmpty() || !new File(profilePath).isFile()) return Collections.emptyMap();
            AgvnProfile p = AgvnProfile.parse(FileUtils.readString(new File(profilePath)));
            return p.settings != null ? p.settings : Collections.emptyMap();
        } catch (AgvnProfileException | RuntimeException e) {
            return Collections.emptyMap();
        }
    }

    /**
     * {@code fresh}, just written from the folder and its profile, with the player's settings of {@code old} (the
     * game's former entry); {@code gave}: the "settings" the profile gave {@code old}. The caller saves.
     */
    static void keep(Shortcut fresh, Map<String, String> old, Map<String, String> gave) {
        for (Map.Entry<String, String> e : kept(old, gave).entrySet())
            fresh.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
    }

    /**
     * The settings of {@code old} that stay: each of {@link #PLAYER} it has, but a profile setting the player left as
     * the profile gave it ({@code gave}), which takes the new profile's value.
     */
    static Map<String, String> kept(Map<String, String> old, Map<String, String> gave) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String key : PLAYER) {
            String was = old.get(key);
            if (was == null) continue;
            if (AgvnProfileSettings.KEYS.contains(key) && was.equals(gave.get(key))) continue; // the profile's, unchanged
            out.put(key, was);
        }
        return out;
    }
}
