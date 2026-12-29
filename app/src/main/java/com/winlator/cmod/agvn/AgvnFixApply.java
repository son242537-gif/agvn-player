/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Does a fix of {@link AgvnFixes} on the game's own settings (its shortcut), or opens the Android setting it names. */
final class AgvnFixApply {
    private static final String TAG = "AGVN";
    private static Map<String, List<String>> components;

    private AgvnFixApply() {}

    /** True when the game's settings changed, so it should start again. */
    static boolean apply(Activity a, Shortcut s, AgvnFixes.Fix fix, Properties state) {
        Map<String, String> was = AgvnGoodConfig.snapshot(s);
        switch (fix.id) {
            case "send-logs":
                AgvnLogShare.share(a, s);
                return false;
            case "power-save-settings":
                open(a, new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS));
                return false;
            case "app-settings":
                open(a, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", a.getPackageName(), null)));
                return false;
            case AgvnWineRtp.FIX: // the game starts once it is there
                AgvnWineRtp.download(a, s, fix);
                return false;
            case AgvnHtmlPlugins.FIX: // the player picks which, and the game starts
                AgvnHtmlPlugins.open(a, new File(s.getExtra(AgvnHtmlGame.EXTRA_INDEX)), s.name, () -> AgvnRelaunch.start(a, s), null);
                return false;
            case AgvnStartHang.FIX: // no setting changes: the game only starts again
                if (AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) return true; // after closing other apps
                AgvnGoodConfig.addTried(state, fix.id); // once, until the game has run well
                AgvnGoodConfig.save(a, s, state);
                return true;
            case AgvnOldEntry.FIX: // the preview of "Thêm game": the player updates the entry there
                AgvnOldEntry.open(a, fix);
                return false;
            case AgvnProfileUpdate.FIX: // the settings from before the list's newer profile
                AgvnProfileUpdate.applyFix(a, s, state);
                return false;
            case "restore-good":
                AgvnGoodConfig.restore(s, AgvnGoodConfig.restored(AgvnGoodConfig.good(state), was));
                break;
            case AgvnGoodParts.FIX:
                AgvnGoodParts.apply(s, fix);
                break;
            case "reset":
                reset(a, s);
                break;
            case AgvnGameTwin.FIX:
                if (!AgvnGameTwin.apply(a, s, fix)) return false;
                break;
            case "quality-down":
            case "quality-up":
                AgvnQuality.apply(a, s, AgvnQuality.Level.valueOf(fix.to));
                break;
            case "dxvk-other":
            case "dxvk-old":
            case "dxvk-arm64ec":
            case AgvnDxvk3.ID: // as Sarek (AgvnDxvk3.prepare)
            case AgvnSarek.ID: // the start from the library downloads and installs it first (AgvnSarek.prepare)
                if (fix.id.equals(AgvnDxvk3.ID)) AgvnDxvk3.keepBefore(s);
                s.putExtra("dxwrapperConfig", AgvnFixEdits.withConfigValue(AgvnFixes.dxvkConfig(s), "version", fix.to, ','));
                AgvnBcnLayer.follow(s, AgvnDeviceFacts.gpu(a), fix.to); // on a Mali: what unpacks this one's textures
                break;
            case "driver-other":
                s.putExtra("graphicsDriverConfig", AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), "version", fix.to, ';'));
                break;
            case AgvnDriverFix.ID: // the start from the library downloads and installs it first (AgvnDriverFix.prepare)
                AgvnDriverFix.apply(s, fix);
                break;
            case AgvnGpuAlloc.FIX:
                s.putExtra("graphicsDriverConfig", AgvnGpuAlloc.withHidden(AgvnFixes.driverConfig(s)));
                break;
            case AgvnMemoryType.FIX_OPAQUE:
            case AgvnMemoryType.FIX_AHB:
                s.putExtra("graphicsDriverConfig", AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), AgvnMemoryType.KEY, fix.to, ';'));
                break;
            case "wined3d":
            case "dxvk-back":
                s.putExtra("dxwrapper", fix.to);
                break;
            case "ue-wait":
            case "unity-gfx-direct":
                s.putExtra("execArgs", AgvnFixEdits.withArgs(s.getExtra("execArgs"), fix.to));
                break;
            case "godot-renderer":
            case "godot-angle":
            case "godot-undo":
                AgvnGodotGame.apply(s, fix);
                break;
            case "wrapper-constants":
            case "wrapper-clip":
                s.putExtra("envVars", AgvnWrapperPasses.off(s.getExtra("envVars"), fix.to));
                break;
            case "render-gmem":
            case "render-auto":
                s.putExtra("envVars", AgvnFixEdits.withRenderMode(s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s), fix.to));
                break;
            case "emulator-stable":
            case "emulator-fast":
                s.putExtra("box64Preset", fix.to);
                s.putExtra("fexcorePreset", fix.to);
                break;
            case "wincomponent":
                s.putExtra("wincomponents", AgvnFixEdits.withComponent(AgvnFixes.winComponents(s), fix.to));
                break;
            case "wine-mono":
                s.putExtra(AgvnWineMono.EXTRA, fix.to); // the next start unpacks it (AgvnWineMono.prepare)
                break;
            case AgvnFexNew.FIX: // the next start from the library downloads and installs it first (AgvnFexNew.prepare)
                AgvnFexNew.apply(s, fix);
                break;
            case AgvnWine10Fix.ID: // to Proton 10 at the next start, unpacked first if it is not yet
                AgvnWine10Fix.apply(a, s);
                break;
            case AgvnWine11Fix.ID: // to Proton 11 at the next start, downloaded and unpacked first if it is not yet
                AgvnWine11Fix.apply(a, s);
                break;
            case "wine-old": {
                Container old = new ContainerManager(a).getContainerById(Integer.parseInt(fix.to));
                if (old == null) return false;
                boolean eleven = AgvnWine11.runs(s.container);
                AgvnGameMove.request(s, old); // the next start moves it back to the Wine it had
                // and the Wine it failed on is not offered to it again
                s.putExtra(eleven ? AgvnWine11.EXTRA_NOT : AgvnGameMove.EXTRA_NOT_TEN,
                        (eleven ? AgvnWine11.BUILDS : AgvnWine10.BUILDS).failedOn(s.container.getWineVersion()));
                break;
            }
            case "run-windows": // for a problem the game has on "Chạy nhẹ", which is then not offered back to it
                s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, fix.to);
                s.putExtra(AgvnPageSaveMove.EXTRA, "1");
                AgvnRunMode.markLightFailed(a, s);
                break;
            case "rgss-light":
            case "easyrpg-light":
                s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, fix.to); // the next start is mkxp-z's or EasyRPG's
                break;
            case AgvnLargeAddress.FIX: case AgvnLargeAddress.LESS: // among the game's own variables
                s.putExtra("envVars", AgvnLockFixes.withVar(s.getExtra("envVars"), AgvnLargeAddress.ENV, fix.to));
                break;
            case AgvnMediaFoundation.FIX: // WINE_OLD_MEDIA_SOURCE=1 among the game's own variables
                AgvnMediaFoundation.useOldSource(s);
                break;
            case "page-light": // the next start is the page's, in Chạy nhẹ (AgvnElectronGame)
                s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_HTML);
                s.putExtra(AgvnHtmlGame.EXTRA_INDEX, fix.to);
                s.putExtra(AgvnPageSaveMove.EXTRA, "1");
                break;
            case "rgss-frameskip":
                s.putExtra(AgvnRgssFiles.EXTRA_FRAME_SKIP, fix.to);
                break;
            case AgvnDllProxy.FIX:
                s.putExtra("envVars", AgvnDllProxy.apply(s.getExtra("envVars"), fix.to));
                break;
            case AgvnRenpyVolume.FIX:
                AgvnRenpyVolume.apply(s);
                break;
            default: // one "Tự sửa lỗi" tries for what the player reports, or a Godot game's "Chạy nhẹ"
                if (!AgvnRepairFixes.apply(s, fix) && !AgvnGodotGame.applyLight(s, fix) && !AgvnRenpyWine.apply(s, fix)
                        && !AgvnEngineRules.apply(s, fix))
                    return false;
                break;
        }
        s.saveData();
        // Going back keeps the fixes tried (only a good run forgets them, AgvnGoodConfig.setGood): one that did not help
        // was offered again. A fix is kept with what it set: not the player's change (AgvnGoodConfig.changedByPlayer).
        if (!fix.id.equals("restore-good") && !fix.id.equals("reset")) {
            AgvnGoodConfig.addTried(state, fix.id, was, AgvnGoodConfig.snapshot(s));
            AgvnFailedFix.putOn(state, fix, was, AgvnGoodConfig.snapshot(s));
        }
        AgvnGoodConfig.save(a, s, state);
        Log.i(TAG, "fix " + fix.id + (fix.to != null ? " -> " + fix.to : "") + " for " + s.name);
        return true;
    }

    /**
     * Back to what the import gave the game: no setting of its own besides the profile's settings, arguments,
     * environment and locale, and "Tự động" for Đồ họa. Its on-screen keys, HUD, cover and saves stay, and the way it
     * reads movies ({@link AgvnMediaFoundation#keepOldSource}).
     */
    static void reset(Context ctx, Shortcut s) {
        String env = s.getExtra("envVars");
        for (String key : AgvnGoodConfig.KEYS) s.putExtra(key, null);
        AgvnMemorySaver.clearRamShort(s); // found again should the game run out of RAM again
        AgvnProfile p = AgvnQuality.profileOf(s);
        s.putExtra("simTouchScreen", p.isSimulatedTouchscreen() ? "1" : "0");
        AgvnProfileSettings.apply(s, p); // they are among the keys just cleared
        File gameDir = new File(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR));
        File exe = new File(s.path.replace("\"", ""));
        String dlls = GameDllOverrides.build(GameDllOverrides.detect(exe.getParentFile()), p.dllOverrides);
        String args = AgvnProfileArgs.given(p);
        s.putExtra("execArgs", args);
        s.putExtra(AgvnProfileArgs.EXTRA, AgvnProfileArgs.record(args));
        String fresh = AgvnDotNetCore.env(AgvnGameImporter.buildEnvVars(p.env, dlls), exe);
        s.putExtra("envVars", AgvnMediaFoundation.keepOldSource(env, fresh));
        String given = AgvnProfileEnv.given(p);
        s.putExtra(AgvnProfileEnv.EXTRA, given.isEmpty() ? null : given);
        String prefix = gameDir.getPath() + "/", path = exe.getPath();
        String relative = path.startsWith(prefix) ? path.substring(prefix.length()) : exe.getName();
        s.putExtra("lc_all", AgvnLocale.forGame(p, engine(s), gameDir.getName(), relative, s.getExtra(AgvnExeLanguage.EXTRA)));
        s.putExtra(AgvnProfileLocale.EXTRA, AgvnProfileLocale.record(p.locale));
        AgvnQuality.apply(ctx, s, AgvnQuality.Level.AUTO); // screen size and FPS for this phone; saves the shortcut
    }

    private static GameExeResolver.Engine engine(Shortcut s) {
        try {
            return GameExeResolver.Engine.valueOf(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        } catch (IllegalArgumentException e) {
            return GameExeResolver.Engine.UNKNOWN;
        }
    }

    /** Component name → its DLLs (assets/wincomponents/wincomponents.json). */
    static synchronized Map<String, List<String>> components(Context ctx) {
        if (components != null) return components;
        Type type = new TypeToken<LinkedHashMap<String, List<String>>>() {}.getType();
        try (Reader in = new InputStreamReader(ctx.getAssets().open("wincomponents/wincomponents.json"), StandardCharsets.UTF_8)) {
            Map<String, List<String>> read = new Gson().fromJson(in, type);
            components = read != null ? read : Collections.emptyMap();
        } catch (Exception e) {
            Log.w(TAG, "wincomponents.json not read", e);
            components = Collections.emptyMap();
        }
        return components;
    }

    /** Opens an Android settings screen, or Settings itself when this phone has not that one. */
    static void open(Activity a, Intent intent) {
        try {
            a.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            a.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
