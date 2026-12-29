/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.ui.FpsLimiterControl;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A game added again keeps what the player set. "Thêm game" on a folder already in the library ("Cập nhật") wrote its
 * entry anew from the profile and the phone's tier, and kept only its id, favourite mark, last run, cover and runner:
 * the driver, screen, Đồ họa, DXVK, the driver's options (as "Tắt Present Wait"), keys and FPS the player had chosen
 * were gone (maintainer's report, 01/12/2026). Now each setting of {@link #PLAYER} stays as the player left it; what the
 * former profile or the phone's strength had given and the player never changed ({@link #given}) follows the new one: the
 * keys, screen and FPS of a corrected profile came only with removing the game and adding it again. The variables,
 * arguments and language stay with what the profile gave when they were written, so the next start follows a profile
 * edited since and keeps the player's own ({@link AgvnProfileEnv}). The folder's facts (its exe, engine, index) are found
 * again. Pure Java.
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
            "autoSaveBackup", AgvnAutoStart.EXTRA, AgvnNoNetwork.EXTRA, AgvnMainFirst.EXTRA,
            AgvnQuality.EXTRA_QUALITY, AgvnGameImporter.EXTRA_TIER, AgvnGameImporter.EXTRA_TEXTURE_POOL,
            AgvnGameImporter.EXTRA_TIER_RULES, // not a choice: goes with the tier (DeviceTierManager.forGame)
            "agvnCamera", "agvnControls", "agvnControlsAuto", "agvnControlsOwn", "agvnControlsHidden", AgvnPadPlay.EXTRA, AgvnSaveSpots.EXTRA, "agvnFit",
            "agvnFitWindow", "agvnSharp", "agvnUnityOwnQuality", "agvnRgssFrameSkip", "agvnFrameLockFps",
            AgvnMenuChoices.SOFT_STRETCH, AgvnTouchMode.EXTRA_POINT, AgvnTouchMode.EXTRA_HOLD,
            AgvnProfileArgs.EXTRA, AgvnProfileEnv.EXTRA, AgvnProfileLocale.EXTRA);

    /** The setting of a version the app downloaded, and where the game's own version from before it is. */
    private static final Map<String, String> BEFORE = Map.of("dxwrapperConfig", AgvnDxvk3.EXTRA_BEFORE,
            "graphicsDriverConfig", AgvnDriverFix.EXTRA_BEFORE, AgvnFexNew.EXTRA, AgvnFexNew.EXTRA_BEFORE);

    private AgvnReimport() {}

    /** The extras of a library entry's file ("[Extra Data]", key=value), in order; empty when it is not there. */
    static Map<String, String> extras(File desktopFile) {
        Map<String, String> out = new LinkedHashMap<>();
        if (desktopFile == null || !desktopFile.isFile()) return out;
        boolean extra = false;
        for (String line : AgvnLibraryFile.lines(desktopFile)) {
            if (line.startsWith("[")) extra = line.trim().equals("[Extra Data]");
            int eq = line.indexOf('=');
            if (extra && eq > 0) out.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return out;
    }

    /** The profile file the entry was written from (its copy in profiles/), or null without one. */
    static AgvnProfile profile(String profilePath) {
        try {
            if (profilePath == null || profilePath.isEmpty() || !new File(profilePath).isFile()) return null;
            return AgvnProfile.parse(FileUtils.readString(new File(profilePath)));
        } catch (AgvnProfileException | RuntimeException e) {
            return null;
        }
    }

    /**
     * The strength a game's preview starts from: the phone's, but for one in the library the one it was set up for. The
     * player may have picked that for this game alone ("Mức cấu hình cho game này"): "Cập nhật" at the phone's put its
     * own screen, FPS and texture pool over the game's, which are those of the strength, not the player's ({@link #given}).
     */
    static DeviceTier tier(AgvnLibraryIndex.Existing existing, DeviceTier phone) {
        return existing != null ? DeviceTier.fromName(existing.tier, phone) : phone;
    }

    /**
     * The engine whose keys a game added now gets: {@code now}, but what its card was added with ({@code was}, "" for
     * none; null for a new game) when only {@link AgvnNovelEngine} tells them apart. "Đổi file chạy" and "Cập nhật" on a
     * game that ran well gave it other keys, and {@link #locale} another language, which nobody had asked for.
     */
    static GameExeResolver.Engine keysOf(String was, GameExeResolver.Engine now) {
        return was != null && AgvnNovelEngine.is(now) && !AgvnNovelEngine.is(was) ? AgvnRunMode.engine(was) : now;
    }

    /**
     * {@link AgvnLocale#forGame} for a game added now; {@code had}: the LC_ALL of its card, "" for none, null for a new game.
     * One that runs without gets none for what its archives or its exe say: that is for games added since the app reads them.
     */
    static String locale(String had, AgvnProfile p, GameExeResolver.Engine engine, String folderName, String exe, String language) {
        if (had == null || !had.isEmpty()) return AgvnLocale.forGame(p, engine, folderName, exe, language);
        return AgvnLocale.forGame(p, AgvnNovelEngine.is(engine) ? GameExeResolver.Engine.UNKNOWN : engine, folderName, exe);
    }

    /**
     * What an entry with these {@code extras} gets from profile {@code p} on a phone of its strength, as
     * {@link AgvnGameImporter#applyProfile} writes it: a setting with the very value its former profile gives is not the
     * player's. Without the keys once the player picked them, without the screen, FPS and texture pool once they chose a
     * step of "Đồ họa", and without the variables, arguments and language, which have records of their own.
     */
    static Map<String, String> given(Map<String, String> extras, AgvnProfile p, DeviceTierRules rules) {
        Map<String, String> out = new LinkedHashMap<>();
        if (p.settings != null) out.putAll(p.settings);
        out.put("simTouchScreen", p.isSimulatedTouchscreen() ? "1" : "0");
        String engine = extras.get(AgvnGameImporter.EXTRA_ENGINE);
        if ("1".equals(extras.get(AgvnLayouts.EXTRA_AUTO))) {
            String kind = AgvnLayouts.kindFor(p, AgvnRunMode.engine(engine));
            out.put(AgvnLayouts.EXTRA_KIND, kind);
            out.put(AgvnLayouts.EXTRA_PROFILE, String.valueOf(AgvnLayouts.idFor(kind)));
            out.put(AgvnLayouts.EXTRA_AUTO, "1");
        }
        DeviceTier tier = DeviceTier.fromName(extras.get(AgvnGameImporter.EXTRA_TIER), null);
        if (tier == null || AgvnQuality.Level.of(extras.get(AgvnQuality.EXTRA_QUALITY)) != AgvnQuality.Level.AUTO) return out;
        LaunchPresetResolver.Effective eff = LaunchPresetResolver.resolve(p, tier, rules.preset(tier));
        out.put(AgvnGameImporter.EXTRA_TIER, tier.name());
        String screen = AgvnGameFrame.screen(engine, eff.resolution, extras.get(AgvnKirikiri.EXTRA_GAME_SIZE));
        if (screen != null) out.put("screenSize", screen);
        if (!extras.containsKey(FpsLimiterControl.EXTRA_ENABLED) && !extras.containsKey("graphicsFpsPreset")) // set in game
            out.put(FpsLimiterControl.EXTRA_LIMIT, String.valueOf(Math.max(0, AgvnFrameLock.fps(engine, eff.fps))));
        boolean unreal = GameExeResolver.Engine.UNREAL.name().equals(engine);
        out.put(AgvnGameImporter.EXTRA_TEXTURE_POOL, String.valueOf(unreal ? eff.texturePool : 0));
        return out;
    }

    /**
     * The settings of {@code extras} another profile changes ("" for one that goes): those that are still as the former
     * profile gave them ({@code gave}) and that the new one gives otherwise ({@code gives}).
     */
    static Map<String, String> changes(Map<String, String> extras, Map<String, String> gave, Map<String, String> gives) {
        Map<String, String> out = new LinkedHashMap<>(), all = new LinkedHashMap<>(gave);
        all.putAll(gives);
        for (String key : all.keySet()) {
            String now = extras.getOrDefault(key, ""), to = gives.getOrDefault(key, "");
            if (now.equals(gave.getOrDefault(key, "")) && !now.equals(to)) out.put(key, to);
        }
        return out;
    }

    /**
     * {@code fresh}, just written from the folder and its profile, with the player's settings of {@code old} (the
     * game's former entry); {@code gave}: what its profile gave {@code old} ({@link #given}). The caller saves.
     */
    static void keep(Shortcut fresh, Map<String, String> old, Map<String, String> gave) {
        for (Map.Entry<String, String> e : kept(old, gave).entrySet())
            fresh.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
    }

    /**
     * The settings of {@code old} that stay: each of {@link #PLAYER} it has, but one the player left as it was given
     * ({@code gave}), which takes the new entry's value.
     */
    static Map<String, String> kept(Map<String, String> old, Map<String, String> gave) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String key : PLAYER) {
            String was = old.get(key);
            if (was != null && !was.equals(gave.get(key))) out.put(key, was);
        }
        for (Map.Entry<String, String> e : BEFORE.entrySet()) // a downloaded version that stays knows what to go back to
            if (out.containsKey(e.getKey()) && old.containsKey(e.getValue())) out.put(e.getValue(), old.get(e.getValue()));
        // keys the player picked are not AGVN's pick: one of AGVN's own layouts, marked so, was changed at the next start
        if (old.containsKey(AgvnLayouts.EXTRA_PROFILE) && !old.containsKey(AgvnLayouts.EXTRA_AUTO))
            out.put(AgvnLayouts.EXTRA_AUTO, "");
        return out;
    }
}
