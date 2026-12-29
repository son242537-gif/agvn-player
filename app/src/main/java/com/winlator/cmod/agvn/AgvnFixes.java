/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.box64.Box64Preset;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.DefaultVersion;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.OpenGLDriverDefaults;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * The buttons of a problem ({@link AgvnProblemCatalog.Finding#fixes}): each only when it changes something for this
 * game, and not again once tried since the game last ran well. A fix knows its target (the DXVK version, the driver,
 * the Đồ họa step), so the label says what it does; {@link AgvnFixApply} does it.
 */
final class AgvnFixes {
    /** Fixes that change no game setting: offered every time. */
    private static final List<String> ALWAYS = Arrays.asList("send-logs", "power-save-settings", "app-settings",
            AgvnOldEntry.FIX, AgvnProfileUpdate.FIX, AgvnWineRtp.FIX, AgvnHtmlPlugins.FIX);
    /** Fixes of Wine's settings: none of them changes a "Chạy nhẹ" game. */
    private static final List<String> WINE_ONLY = Arrays.asList("restore-good", "reset", "dxvk-other", "dxvk-old", "dxvk-arm64ec",
            "driver-other", "wined3d", "godot-renderer", "godot-angle", "godot-undo", "render-gmem", "render-auto",
            AgvnUnityGc.FIX, AgvnGoodParts.FIX,
            "emulator-stable", "emulator-fast", AgvnBox64Spin.FIX, "wincomponent", "wrapper-constants", "wrapper-clip", "wine-mono",
            AgvnWineRtp.FIX, "wine-old", "dxvk-back", "render-sysmem", "turnip-nolrz", "turnip-noubwc", "async-off", "present-sync",
            "bcn-full", AgvnBcnLayer.FIX, "bcn-cpu", "unity-quality-own", "audio-other", "locale-ja", "locale-zh", "mods-off", "raw-mouse", "ue-wait",
            AgvnExe64.FIX, AgvnExeMain.FIX, AgvnDllProxy.FIX, AgvnLockFixes.ORDER, AgvnLockFixes.ESYNC, AgvnEmulatorNoExec.FIX,
            AgvnMediaFoundation.FIX, AgvnWine10Fix.ID, AgvnWine11Fix.ID, AgvnGpuAlloc.FIX, AgvnPresentSync.FIX_NO_WAIT,
            AgvnMlangFix.FIX, AgvnRenpyWine.LIGHT, AgvnRenpyWine.ANGLE, AgvnLargeAddress.FIX, AgvnLargeAddress.LESS,
            AgvnTurnipChips.EARLY, AgvnTurnipChips.FLUSH, AgvnTurnipChips.HINT, AgvnSmcFix.OFF, AgvnSmcFix.FULL,
            "unity-gfx-direct", AgvnFexNew.FIX, AgvnMemoryType.FIX_OPAQUE, AgvnMemoryType.FIX_AHB, AgvnSarek.ID, AgvnDriverFix.ID, AgvnDxvk3.ID,
            AgvnDx12.FIX, AgvnDirectDraw.CNC, AgvnDirectDraw.D7VK, "runtime-mfc", "runtime-openal", "runtime-physx", AgvnFontConfig.FIX, AgvnVramTold.FIX,
            AgvnDirectAudio.FIX, AgvnMidiFix.FIX, AgvnEngineRules.HEAP, AgvnEngineRules.UNREAL_11, AgvnEngineRules.MOVIE);
    /** Fixes that put a game on Windows on "Chạy nhẹ": not when its profile says Windows, and no settings of Wine's. */
    static final List<String> TO_LIGHT = Arrays.asList(
            "rgss-light", "easyrpg-light", "page-light", "godot-light", AgvnRenpyWine.LIGHT);
    static final String SYSTEM = "System";

    /** A button: its fix id, its words, and what it sets ({@code to}). */
    static final class Fix {
        final String id, label, to;
        /** "twin-config": the other entry of the same game, as read when the button was made ({@link AgvnGameTwin}). */
        Shortcut twin;

        Fix(String id, String label, String to) {
            this.id = id;
            this.label = label;
            this.to = to;
        }

        /** True when the game must start again for the fix to work. */
        boolean changesGame() {
            return !ALWAYS.contains(id);
        }
    }

    private AgvnFixes() {}

    /** The buttons of a warning (a slow, frozen or crashed game): not one the app saw failing ({@link AgvnFailedFix}). */
    static List<Fix> applicable(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Properties state) {
        List<Fix> fixes = applicable(a, s, finding, AgvnGoodConfig.tried(state), state);
        long app = AgvnUpdater.installedCode(a);
        fixes.removeIf(fix -> AgvnFailedFix.failed(state, fix, app));
        return fixes;
    }

    /** The buttons of {@code finding} but those in {@code tried}; the ones that change no setting are always there. */
    static List<Fix> applicable(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Set<String> tried,
            Properties state) {
        List<Fix> fixes = new ArrayList<>();
        for (String id : AgvnGpuLost.order(a, s, finding, AgvnTurnipTiles.order(a, s, finding))) {
            if (tried.contains(id) && !ALWAYS.contains(id)) continue;
            Fix fix = make(a, s, finding, state, id);
            if (fix != null) fixes.add(fix);
        }
        AgvnFixMemory.order(a, finding.id(), fixes); // what ended this problem on this phone before comes first
        // the settings of the same game's other entry (AgvnGameTwin), for a problem settings may fix: first when that
        // entry ran well with them, else before "send-logs"
        boolean windows = !AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER));
        if (windows) AgvnDriverFix.offer(a, s, finding, tried, fixes); // a driver to download, or the way back from one
        if (windows) AgvnDxvk3.offer(a, s, finding, tried, fixes); // DXVK 3 for a game on Proton 11, or the way back from it
        if (windows) AgvnWineBuild.offer(a, s, finding, fixes); // a newer build of the Proton 10 or 11 it runs on
        else AgvnHtmlPlugins.offer(a, s, finding, fixes); // an RPG Maker MV/MZ game without one of its plugins
        Fix twin = windows && !fixes.isEmpty() && !tried.contains(AgvnGameTwin.FIX) && changesSettings(finding.fixes())
                ? AgvnGameTwin.fix(a, s) : null;
        if (twin != null) fixes.add(AgvnGameTwin.ranWell(a, twin.twin) ? 0 : end(fixes), twin);
        // an entry without the settings the app gives a game of its kind: these first (AgvnOldEntry)
        Fix update = windows && changesSettings(finding.fixes()) ? AgvnOldEntry.fix(a, s) : null;
        if (update != null) fixes.add(0, update);
        // the list's newer profile was taken: the settings from before it (AgvnProfileUpdate), first only until the game
        // has run well with the new ones: a problem that comes later is not theirs
        Fix undo = changesSettings(finding.fixes()) ? AgvnProfileUpdate.fix(a, state) : null;
        if (undo != null) fixes.add(AgvnProfileSwitch.ranWell(state) ? end(fixes) : 0, undo);
        // the app was updated since the game ran well: the parts from before it first (AgvnGoodParts), whatever it shows
        Fix parts = windows && !tried.contains(AgvnGoodParts.FIX) && changesSettings(finding.fixes())
                && !finding.fixes().contains(AgvnGoodParts.FIX) ? AgvnGoodParts.fix(a, s, state) : null;
        if (parts != null) fixes.add(0, parts);
        return fixes;
    }

    /** Where a fix goes to come after the others: before "send-logs", when that is the last. */
    static int end(List<Fix> fixes) {
        int last = fixes.size() - 1;
        return last >= 0 && fixes.get(last).id.equals("send-logs") ? last : last + 1;
    }

    /**
     * True when a problem names a fix of the game's settings among {@code ids}: one that names none (a missing Steam,
     * a broken file: "Gửi nhật ký" alone, or "Chạy nhẹ") is not one another entry's settings fix (audit of 20/11/2026).
     */
    static boolean changesSettings(List<String> ids) {
        for (String id : ids) if (!ALWAYS.contains(id) && !TO_LIGHT.contains(id) && !id.equals(AgvnStartHang.FIX)) return true;
        return false;
    }

    /**
     * The way back to an older Wine for a game on Proton 10 or 11 that has not tried it yet, or null: the black-screen bar
     * offers it once "Đồng bộ khung hình" did not help ({@link AgvnBlackScreen}).
     */
    static Fix wineOld(Activity a, Shortcut s, Properties state) {
        return AgvnGoodConfig.tried(state).contains("wine-old") ? null : make(a, s, null, state, "wine-old");
    }

    /**
     * "Chạy nhẹ" for a game on Windows that has one and has not tried it yet, or null: for the black-screen bar
     * ({@link AgvnBlackScreen}). Off the UI thread: it reads the game's folder.
     */
    static Fix light(Activity a, Shortcut s, Properties state) {
        Set<String> tried = AgvnGoodConfig.tried(state);
        for (String id : TO_LIGHT) {
            Fix fix = tried.contains(id) ? null : make(a, s, null, state, id);
            if (fix != null) return fix;
        }
        return null;
    }

    /** Pure: fix {@code id} can change a game that runs with {@code runner}: "Chạy nhẹ" reads no setting of Wine's. */
    static boolean fits(String id, String runner) {
        return !AgvnHtmlGame.isLight(runner)
                || !WINE_ONLY.contains(id) && (!id.startsWith("quality-") || AgvnHtmlGame.RUNNER_RENPY.equals(runner));
    }

    static Fix make(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Properties state, String id) {
        String runner = s.getExtra(AgvnHtmlGame.EXTRA_RUNNER);
        boolean light = AgvnHtmlGame.isLight(runner);
        if (!fits(id, runner)) return null;
        if (TO_LIGHT.contains(id) && (light || AgvnRunMode.saysWindows(AgvnRenpyWine.profile(s)))) return null;
        if (TO_LIGHT.contains(id) && AgvnRunMode.lightFailed(a, s)) return null; // it left there over an error
        switch (id) {
            case AgvnDllProxy.FIX: // the game's own copy of the DLL Wine named, a cheat's or a mod's
                return AgvnDllProxy.fix(a, s, finding);
            case AgvnDx12.FIX: // the game loaded DirectX 12 as it started
                return AgvnDx12.fix(a, s, finding);
            case AgvnEngineRules.HEAP: case AgvnEngineRules.UNREAL_11: case AgvnEngineRules.MOVIE: // rules by the game's kind
                return AgvnEngineRules.make(a, s, finding, id);
            case "runtime-mfc": case "runtime-openal": case "runtime-physx": // from an installer in the game's folder
                return AgvnRuntimeFiles.fix(a, finding, id);
            case "run-windows":
                return light && AgvnHtmlGame.exeExists(s.file) ? new Fix(id, a.getString(R.string.agvn_html_use_windows), AgvnHtmlGame.RUNNER_WINE) : null;
            case "rgss-frameskip":
                return AgvnHtmlGame.RUNNER_RGSS.equals(runner) && !AgvnRgssFiles.frameSkip(a, s)
                        ? new Fix(id, a.getString(R.string.agvn_fix_rgss_frameskip), "1") : null;
            case AgvnLargeAddress.FIX: case AgvnLargeAddress.LESS: // a 32-bit game's addresses: 4 GB again, or 2 GB
                return AgvnLargeAddress.fix(a, s, id);
            case AgvnMediaFoundation.FIX: // a movie that needs Steam's converter: Wine's old media source plays it
                return AgvnMediaFoundation.fix(a, s);
            case AgvnGpuAlloc.FIX: // the driver refused memory it could export: DXVK makes shared textures plain ones
                return AgvnGpuAlloc.fix(a, s);
            case AgvnWineRtp.FIX: // an RPG Maker game whose RTP the phone lacks: from its maker
                return AgvnWineRtp.fix(a, s);
            case AgvnMemoryType.FIX_OPAQUE: // a 32-bit game's memory, asked of the driver in another way
            case AgvnMemoryType.FIX_AHB:
                return AgvnMemoryType.fix(a, s, finding, id);
            case "page-light": { // a web game on Windows, its page in Android's own browser (AgvnElectronGame)
                GameExeResolver.Engine engine = AgvnRunMode.engine(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
                File page = AgvnElectronGame.pageOf(AgvnEngineLogs.gameDir(s), engine);
                // RPG Maker MV and MZ keep the same save files both ways (AgvnHtmlSaves); the other pages do not
                int label = engine == GameExeResolver.Engine.RPGMAKER_MV
                        ? R.string.agvn_fix_rgss_light : R.string.agvn_fix_page_light;
                return page != null ? new Fix(id, a.getString(label), page.getPath()) : null;
            }
            case "rgss-light": { // an RPG Maker XP/VX/VX Ace game on Windows, back on mkxp-z (Chạy nhẹ needs no Wine)
                String dir = s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
                return !light && !dir.isEmpty() && AgvnRgssGame.canRun(new File(dir))
                        ? new Fix(id, a.getString(R.string.agvn_fix_rgss_light), AgvnHtmlGame.RUNNER_RGSS) : null;
            }
            case "easyrpg-light": { // an RPG Maker 2000/2003 game on Windows, on EasyRPG Player (AgvnEasyRpgGame)
                String dir = s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
                return !light && !dir.isEmpty() && AgvnEasyRpgGame.canRun(new File(dir))
                        ? new Fix(id, a.getString(R.string.agvn_fix_rgss_light), AgvnHtmlGame.RUNNER_EASYRPG) : null;
            }
            case AgvnRenpyVolume.FIX: // a Ren'Py game in "Chạy nhẹ" silent from the sound levels it keeps
                return AgvnRenpyVolume.fix(a, s);
            case AgvnRenpyWine.LIGHT: // a Ren'Py 6 or 7 game tried on "Chạy nhẹ" (AgvnRenpyPy2)
            case AgvnRenpyWine.ANGLE: // Ren'Py through ANGLE for a black game
                return AgvnRenpyWine.fix(a, s, id);
            case "restore-good": {
                Map<String, String> now = AgvnGoodConfig.snapshot(s);
                return AgvnGoodConfig.hasGood(state) && !AgvnGoodConfig.changed(
                        AgvnGoodConfig.asRun(AgvnGoodConfig.restored(AgvnGoodConfig.good(state), now), s.container),
                        AgvnGoodConfig.asRun(now, s.container)).isEmpty()
                        ? new Fix(id, a.getString(R.string.agvn_fix_restore_good), null) : null;
            }
            case AgvnGoodParts.FIX:
                return AgvnGoodParts.fix(a, s, state);
            case "reset":
                return s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR).isEmpty() ? null : new Fix(id, a.getString(R.string.agvn_fix_reset), null);
            case "quality-down":
            case "quality-up":
                return quality(a, s, state, id);
            case "dxvk-other": { // not one the start trades back for the one it runs now (DXVK 2.x needs Vulkan 1.3)
                String now = dxvkVersion(s), to = AgvnFixEdits.otherDxvk(now);
                return !dxvk(s) || AgvnDxvkPick.sameAtStart(now, to, AgvnOpenGlCheck.driver(a, s), AgvnDxvkPick.systemVulkan(a))
                        ? null : fix(a, id, R.string.agvn_fix_dxvk, to);
            }
            case "dxvk-old": { // DXVK 2.x back to 1.10.3 of its kind, whatever was tried before: for what only 2.x does
                String now = dxvkVersion(s), to = AgvnFixEdits.otherDxvk(now);
                return !dxvk(s) || now.startsWith("1.")
                        || AgvnDxvkPick.sameAtStart(now, to, AgvnOpenGlCheck.driver(a, s), AgvnDxvkPick.systemVulkan(a))
                        ? null : fix(a, id, R.string.agvn_fix_dxvk, to);
            }
            case "dxvk-arm64ec": {
                String to = dxvk(s) && s.container.getWineVersion().contains("arm64ec") ? AgvnFixEdits.arm64ecDxvk(dxvkVersion(s)) : null;
                return to == null ? null : fix(a, id, R.string.agvn_fix_dxvk_arm64ec, to);
            }
            case AgvnSarek.ID: // DXVK 1.10.3's own line, kept up by others: a part to download
                return AgvnSarek.make(a, s);
            case "driver-other": {
                if (AgvnDriverFix.on(a, s) != null) return AgvnDriverFix.back(a, s);
                String to = turnip(a, s) ? SYSTEM : DefaultVersion.WRAPPER_ADRENO;
                if (!DriverSafety.isUsable(a, to)) return null;
                return new Fix(id, a.getString(R.string.agvn_fix_driver, SYSTEM.equals(to) ? a.getString(R.string.agvn_fix_driver_system) : "Turnip"), to);
            }
            case "wined3d": // WineD3D draws with OpenGL: not once OpenGL did not start with this driver, nor for a game
                // whose DirectX 11 level it did not reach with it
                return dxvk(s) && !AgvnOpenGlCheck.failedBefore(a, s) && !AgvnOpenGlCheck.shortBefore(a, s, state)
                        ? new Fix(id, a.getString(R.string.agvn_fix_wined3d), "wined3d") : null;
            case "dxvk-back":
                return AgvnOpenGlCheck.wined3d(s)
                        ? new Fix(id, a.getString(R.string.agvn_fix_dxvk_back), AgvnOpenGlCheck.dxvkBack(s)) : null;
            case "ue-wait":
                return s.getExtra("execArgs").contains(AgvnFixEdits.UE_NO_TIMEOUT)
                        ? null : new Fix(id, a.getString(R.string.agvn_fix_ue_wait), AgvnFixEdits.UE_NO_TIMEOUT);
            case "unity-gfx-direct":
                return AgvnFixEdits.unityDrawsBeside(s.getExtra(AgvnGameImporter.EXTRA_ENGINE), s.getExtra("execArgs"))
                        ? new Fix(id, a.getString(R.string.agvn_nc_fix_unity_one_thread), AgvnFixEdits.UNITY_ONE_THREAD) : null;
            case "godot-renderer":
            case "godot-angle":
            case "godot-undo":
            case "godot-light":
            case "godot-light-renderer":
                return AgvnGodotGame.fix(a, s, finding, id);
            case "wrapper-constants":
            case "wrapper-clip":
                return wrapperPass(a, s, finding, id);
            case "render-gmem":
                return turnip(a, s) && !renderFlags(s).contains("gmem") ? new Fix(id, a.getString(R.string.agvn_fix_render_gmem), "gmem") : null;
            case "render-auto": {
                List<String> flags = renderFlags(s);
                boolean forced = flags.contains("gmem") || flags.contains("sysmem") || new EnvVars(s.getExtra("envVars")).has("TU_AUTOTUNE_ALGO");
                return turnip(a, s) && forced ? new Fix(id, a.getString(R.string.agvn_fix_render_auto), "") : null;
            }
            case "emulator-stable":
                return presets(s, Box64Preset.STABILITY) ? null : new Fix(id, a.getString(R.string.agvn_fix_emulator_stable), Box64Preset.STABILITY);
            case "emulator-fast":
                return presets(s, Box64Preset.PERFORMANCE) ? null : new Fix(id, a.getString(R.string.agvn_fix_emulator_fast), Box64Preset.PERFORMANCE);
            case "wincomponent": {
                String dll = finding.params.get("1");
                String component = dll == null ? null : AgvnFixEdits.componentFor(dll, AgvnFixApply.components(a));
                if (component == null || AgvnFixEdits.withComponent(winComponents(s), component) == null) return null;
                return fix(a, id, R.string.agvn_fix_wincomponent, component);
            }
            case "wine-mono":
                return AgvnWineMono.offered(a, s) ? new Fix(id, a.getString(R.string.agvn_fix_wine_mono), "1") : null;
            case AgvnFexNew.FIX: // a newer FEX for the game's x86 code: a part to download
                return AgvnFexNew.fix(a, s);
            case AgvnWine10Fix.ID: // an Electron or NW.js game that froze on Proton 9, or Wine that did not start
                return AgvnWine10Fix.make(a, s, finding);
            case AgvnWine11Fix.ID: // Proton 10 did not cure it, or the player reports the game's sound
                return AgvnWine11Fix.make(a, s, finding);
            case "wine-old": { // a game that fails on Proton 10 or 11 goes back to where it came from (AgvnWineBuild)
                if (!AgvnWine10.newer(s.container)) return null;
                boolean eleven = AgvnWine11.runs(s.container);
                Container old = (eleven ? AgvnWine11.BUILDS : AgvnWine10.BUILDS).back(new ContainerManager(a).getContainers(),
                        s.getExtra(eleven ? AgvnWine11.EXTRA_FROM : AgvnWine10.EXTRA_FROM), s.container);
                int label = eleven || AgvnWine10.runs(old) ? R.string.agvn_fix_wine_before : R.string.agvn_fix_wine_old;
                return old != null ? new Fix(id, a.getString(label), String.valueOf(old.id)) : null;
            }
            case "power-save-settings":
                return AgvnPowerSave.on(a) ? new Fix(id, a.getString(R.string.agvn_fix_power_save), null) : null;
            case "app-settings":
                return new Fix(id, a.getString(R.string.agvn_fix_app_settings), null);
            case "send-logs":
                return new Fix(id, a.getString(R.string.agvn_fix_send_logs), null);
            default:
                return AgvnRepairFixes.make(a, s, id); // one "Tự sửa lỗi" tries, else a fix a newer catalog names
        }
    }

    private static Fix fix(Activity a, String id, int label, String to) {
        return new Fix(id, a.getString(label, to), to);
    }

    /**
     * The next Đồ họa step down (never to a screen the game refused) or up; null when there is none. Up from "Tự động"
     * is its own step for this phone, written out: it replaces a screen size the player typed in.
     */
    private static Fix quality(Activity a, Shortcut s, Properties state, String id) {
        AgvnQuality.Level now = AgvnQuality.current(s);
        boolean auto = now == AgvnQuality.Level.AUTO;
        int step = (auto ? AgvnQuality.recommended(a, s) : now).step();
        int to = id.equals("quality-down") ? step - 1 : auto ? step : step + 1;
        if (to < 0 || to > 4) return null;
        AgvnQuality.Level level = AgvnQuality.Level.atStep(to);
        String screen = AgvnKirikiriScreen.screenFor(s, level.resolution);
        if (id.equals("quality-down") && AgvnGoodConfig.refused(state, screen)) return null;
        return new Fix(id, a.getString(R.string.agvn_fix_quality, AgvnQualityDialog.name(a, level),
                screen.replace('x', '×')), level.name());
    }

    /** One of the wrapper's shader rewrites off ({@link AgvnWrapperPasses}): on Mali, for a crash creating a shader. */
    private static Fix wrapperPass(Activity a, Shortcut s, AgvnProblemCatalog.Finding f, String id) {
        if (!AgvnWrapperPasses.creatingShader(f.params.get("1")) || !AgvnWrapperPasses.mali(AgvnDeviceFacts.gpu(a))) return null;
        boolean constants = id.equals("wrapper-constants");
        String name = constants ? AgvnWrapperPasses.CONSTANTS : AgvnWrapperPasses.CLIP;
        boolean sarek = dxvk(s) && AgvnDxvkPick.isSarek(dxvkVersion(s));
        if (!AgvnWrapperPasses.runs(s.container.getEnvVars(), s.getExtra("envVars"), name, sarek)) return null;
        return new Fix(id, a.getString(constants ? R.string.agvn_fix_wrapper_constants : R.string.agvn_fix_wrapper_clip), name);
    }

    /** The game's Direct3D goes through DXVK: DXVK is its wrapper and it does not draw with OpenGL alone (AgvnGlGame). */
    static boolean dxvk(Shortcut s) {
        return s.getExtra("dxwrapper", s.container.getDXWrapper()).contains("dxvk") && !AgvnGlGame.openGlOnly(s);
    }

    static String dxvkConfig(Shortcut s) {
        return s.getExtra("dxwrapperConfig", s.container.getDXWrapperConfig());
    }

    static String dxvkVersion(Shortcut s) {
        return AgvnFixEdits.configValue(dxvkConfig(s), "version", ',');
    }

    static String driverConfig(Shortcut s) {
        return s.getExtra("graphicsDriverConfig", s.container.getGraphicsDriverConfig());
    }

    /** True when the game's Vulkan driver, as it will really start, is Turnip. */
    static boolean turnip(Context a, Shortcut s) {
        String chosen = AgvnFixEdits.configValue(driverConfig(s), "version", ';');
        return OpenGLDriverDefaults.isTurnipDriver(DriverSafety.resolveUsable(a, chosen.isEmpty() ? SYSTEM : chosen));
    }

    static String inheritedTuDebug(Shortcut s) {
        return new EnvVars(s.container.getEnvVars()).get("TU_DEBUG");
    }

    private static List<String> renderFlags(Shortcut s) {
        return AgvnFixEdits.renderFlags(s.getExtra("envVars"), inheritedTuDebug(s));
    }

    static String winComponents(Shortcut s) {
        return s.getExtra("wincomponents", s.container.getWinComponents());
    }

    /** True when both CPU emulators already use {@code preset}. */
    private static boolean presets(Shortcut s, String preset) {
        return preset.equals(s.getExtra("box64Preset", s.container.getBox64Preset()))
                && preset.equals(s.getExtra("fexcorePreset", s.container.getFEXCorePreset()));
    }
}
