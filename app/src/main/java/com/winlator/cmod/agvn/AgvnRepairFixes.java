/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The fixes "Tự sửa lỗi" tries for what the player reports ({@link AgvnRepair}), besides those of {@link AgvnFixes}.
 * Each changes one setting of the game's own, and each is made only where it changes something:
 * <ul>
 *   <li>render-sysmem, turnip-nolrz, turnip-noubwc: Turnip draws whole frames in memory, without LRZ (its early depth
 *   test) or without UBWC (its compressed images), known causes of flicker, black spots and wrong colours on Adreno
 *   (TU_DEBUG);</li>
 *   <li>async-off: DXVK makes a pipeline before it draws with it, so nothing shows half made (async=0);</li>
 *   <li>present-sync: "Đồng bộ khung hình" and "Tắt Present Wait" ({@link AgvnPresentSync}); present-wait-off: the
 *   second alone, for a game that froze right after DXVK made its swap chain again ({@link AgvnSwapchainStuck});</li>
 *   <li>bcn-full: the wrapper unpacks every BCn texture, for a driver that reads none (Turnip reads them);</li>
 *   <li>bcn-astc: the textures packed again as a Mali reads them, in less RAM ({@link AgvnBcnLayer});</li>
 *   <li>bcn-cpu: they are unpacked on the CPU, for a game a Mali phone ran out of RAM with
 *   ({@link AgvnBcn#cpuHelps});</li>
 *   <li>unity-quality-own: a Unity game keeps its own quality where Đồ họa Thấp or Siêu nhẹ set its lowest
 *   ({@link AgvnUnityQuality});</li>
 *   <li>audio-other: PulseAudio or ALSA; audio-direct: neither, where Wine has a way of its own
 *   ({@link AgvnDirectAudio}); midi-on: the app's MIDI player for a game with MIDI files ({@link AgvnMidiFix});</li>
 *   <li>locale-ja, locale-zh: the language Windows runs the game in, which its text needs (LC_ALL);</li>
 *   <li>mods-off: the game without its mod loader, through Wine's own copy of the loader's DLL ({@link AgvnMods});</li>
 *   <li>raw-mouse: touches as a real mouse, raw input included, or back to the X server's pointer events for a game
 *   that has them so ({@link AgvnRawMouse});</li>
 *   <li>exe-64: the game's 64-bit exe instead of its 32-bit one ({@link AgvnExe64});</li>
 *   <li>emulator-order, esync-off: for a game stuck on a lock ({@link AgvnLockFixes});</li>
 *   <li>emulator-wowbox64: WOWBox64 instead of FEX for the 32-bit code ({@link AgvnEmulatorNoExec}); emulator-fexcore:
 *   the other way round ({@link AgvnBox64Spin});</li>
 *   <li>exe-main: the engine's own exe instead of a .NET launcher beside it ({@link AgvnExeMain});</li>
 *   <li>ddraw-cnc, ddraw-d7vk: another DirectDraw than Wine's for an old game ({@link AgvnDirectDraw});</li>
 *   <li>font-config: the app's fonts and smoothing for a game whose text is missing ({@link AgvnFontConfig});</li>
 *   <li>vram-told: a game that picks its graphics by video memory is told less of it ({@link AgvnVramTold});</li>
 *   <li>gdiplus-text: AGVN's mlang.dll beside a .NET game's exe, for Vietnamese text GDI+ crashed on
 *   ({@link AgvnMlangFix}).</li>
 * </ul>
 * Pure Java except {@link #make}.
 */
final class AgvnRepairFixes {
    static final List<String> IDS = Arrays.asList("render-sysmem", "turnip-nolrz", "turnip-noubwc", "async-off",
            "present-sync", AgvnPresentSync.FIX_NO_WAIT, "bcn-full", AgvnBcnLayer.FIX, "bcn-cpu", "unity-quality-own",
            "audio-other", "locale-ja", "locale-zh", "mods-off", "raw-mouse", AgvnExe64.FIX, AgvnLockFixes.ORDER,
            AgvnLockFixes.ESYNC, AgvnEmulatorNoExec.FIX,
            AgvnExeMain.FIX, AgvnMlangFix.FIX, AgvnBox64Spin.FIX, AgvnDirectDraw.CNC, AgvnDirectDraw.D7VK,
            AgvnFontConfig.FIX, AgvnVramTold.FIX, AgvnDirectAudio.FIX, AgvnMidiFix.FIX);
    static final String CHINESE = "zh_CN.UTF-8", PULSE = "pulse-audio-gn", ALSA = "alsa";

    private AgvnRepairFixes() {}

    /** The fix {@code id} for {@code s}, or null when it is not one of {@link #IDS} or would change nothing. */
    static AgvnFixes.Fix make(Context a, Shortcut s, String id) {
        switch (id) {
            case "render-sysmem":
            case "turnip-nolrz":
            case "turnip-noubwc": {
                String flag = flag(id);
                boolean on = AgvnFixEdits.renderFlags(s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s))
                        .contains(flag);
                return AgvnFixes.turnip(a, s) && !on ? fix(a, id, label(id), flag) : null;
            }
            case "async-off":
                return AgvnFixes.dxvk(s) && "1".equals(AgvnFixEdits.configValue(AgvnFixes.dxvkConfig(s), "async", ','))
                        ? fix(a, id, R.string.agvn_fix_async_off, "0") : null;
            case "present-sync":
                return AgvnPresentSync.offerable(s) ? fix(a, id, R.string.agvn_black_sync, "1") : null;
            case AgvnPresentSync.FIX_NO_WAIT:
                return AgvnPresentSync.noWaitOfferable(s) ? fix(a, id, R.string.agvn_fix_present_wait_off, "1") : null;
            case "bcn-full":
                return AgvnFixes.dxvk(s) && !AgvnFixes.turnip(a, s)
                        && !"full".equals(AgvnFixEdits.configValue(AgvnFixes.driverConfig(s), "bcnEmulation", ';'))
                        ? fix(a, id, R.string.agvn_fix_bcn_full, "full") : null;
            case AgvnBcnLayer.FIX:
                return AgvnFixes.dxvk(s) && AgvnBcnLayer.helps(AgvnFixes.driverConfig(s), AgvnDeviceFacts.gpu(a))
                        ? fix(a, id, R.string.agvn_nc_bcn_astc, AgvnBcnLayer.PACK) : null;
            case "bcn-cpu":
                return AgvnFixes.dxvk(s) && AgvnBcn.cpuHelps(AgvnFixes.driverConfig(s), AgvnDeviceFacts.gpu(a),
                        AgvnDxvkPick.forLaunch(AgvnFixes.dxvkVersion(s), AgvnOpenGlCheck.driver(a, s),
                                AgvnDxvkPick.systemVulkan(a)))
                        ? fix(a, id, R.string.agvn_nc_bcn_cpu, "software") : null;
            case "unity-quality-own":
                return AgvnUnityQuality.forced(s) ? fix(a, id, R.string.agvn_fix_unity_quality_own, "1") : null;
            case "audio-other": {
                String to = otherAudio(s.getExtra("audioDriver", s.container.getAudioDriver()));
                String name = ALSA.equals(to) ? "ALSA" : "PulseAudio";
                return new AgvnFixes.Fix(id, a.getString(R.string.agvn_fix_audio, name), to);
            }
            case "locale-ja":
            case "locale-zh": {
                String to = id.equals("locale-ja") ? AgvnLocale.JAPANESE : CHINESE;
                if (AgvnWine10.ignoresLanguage(s.container.getWineVersion())) return null; // it would change nothing
                return to.equals(s.getExtra("lc_all")) ? null : fix(a, id, label(id), to);
            }
            case "mods-off": {
                Map<String, List<String>> mods = AgvnMods.found(AgvnEngineLogs.exe(s).getParentFile());
                if (mods.isEmpty() || AgvnMods.off(s.getExtra("envVars"), AgvnMods.proxies(mods))) return null;
                String names = String.join(", ", mods.keySet());
                return new AgvnFixes.Fix(id, a.getString(R.string.agvn_fix_mods_off, names), names);
            }
            case "raw-mouse": {
                String extra = s.getExtra(AgvnRawMouse.EXTRA);
                boolean on = AgvnRawMouse.wanted(extra, extra.isEmpty() && AgvnRawMouse.inputSystem(s));
                return on ? fix(a, id, R.string.agvn_fix_raw_mouse_off, "0")
                        : fix(a, id, R.string.agvn_fix_raw_mouse, "1");
            }
            case AgvnExe64.FIX:
                return AgvnExe64.fix(a, s);
            case AgvnExeMain.FIX:
                return AgvnExeMain.fix(a, s);
            case AgvnMlangFix.FIX:
                return AgvnMlangFix.fix(a, s);
            case AgvnEmulatorNoExec.FIX:
                return AgvnEmulatorNoExec.fix(a, s);
            case AgvnBox64Spin.FIX:
                return AgvnBox64Spin.fix(a, s);
            case AgvnDirectDraw.CNC:
            case AgvnDirectDraw.D7VK:
                return AgvnDirectDraw.fix(a, s, id);
            case AgvnFontConfig.FIX:
                return AgvnFontConfig.fix(a, s);
            case AgvnVramTold.FIX:
                return AgvnVramTold.fix(a, s);
            case AgvnDirectAudio.FIX:
                return AgvnDirectAudio.fix(a, s);
            case AgvnMidiFix.FIX:
                return AgvnMidiFix.fix(a, s);
            default:
                return AgvnLockFixes.make(a, s, id); // a game stuck on a lock: FEX's order, esync
        }
    }

    /** Does {@code fix} on the game's settings; false when it is not one of {@link #IDS}. The caller saves. */
    static boolean apply(Shortcut s, AgvnFixes.Fix fix) {
        switch (fix.id) {
            case "render-sysmem":
                s.putExtra("envVars",
                        AgvnFixEdits.withRenderMode(s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s), fix.to));
                return true;
            case "turnip-nolrz":
            case "turnip-noubwc":
                s.putExtra("envVars", withTuFlag(s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s), fix.to));
                return true;
            case "async-off":
                s.putExtra("dxwrapperConfig",
                        AgvnFixEdits.withConfigValue(AgvnFixes.dxvkConfig(s), "async", fix.to, ','));
                return true;
            case "present-sync":
                s.putExtra("graphicsDriverConfig", AgvnPresentSync.withBoth(AgvnFixes.driverConfig(s)));
                return true;
            case AgvnPresentSync.FIX_NO_WAIT:
                s.putExtra("graphicsDriverConfig", AgvnPresentSync.withNoWait(AgvnFixes.driverConfig(s)));
                return true;
            case "bcn-full":
                s.putExtra("graphicsDriverConfig",
                        AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), "bcnEmulation", fix.to, ';'));
                return true;
            case AgvnBcnLayer.FIX:
            case "bcn-cpu":
                s.putExtra("graphicsDriverConfig",
                        AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), "bcnEmulationType", fix.to, ';'));
                return true;
            case "unity-quality-own":
                s.putExtra(AgvnUnityQuality.EXTRA_OWN, fix.to);
                return true;
            case "audio-other":
            case AgvnDirectAudio.FIX:
                s.putExtra("audioDriver", fix.to);
                return true;
            case AgvnMidiFix.FIX:
                s.putExtra(AgvnMidiFix.EXTRA, fix.to);
                return true;
            case "locale-ja":
            case "locale-zh":
                s.putExtra("lc_all", fix.to);
                return true;
            case "mods-off":
                s.putExtra("envVars", AgvnMods.withBuiltin(s.getExtra("envVars"),
                        AgvnMods.proxies(AgvnMods.found(AgvnEngineLogs.exe(s).getParentFile()))));
                return true;
            case "raw-mouse":
                s.putExtra(AgvnRawMouse.EXTRA, fix.to);
                return true;
            case AgvnExe64.FIX:
                s.putExtra(AgvnExe64.EXTRA, fix.to);
                return true;
            case AgvnExeMain.FIX:
                s.putExtra(AgvnExeMain.EXTRA, fix.to);
                return true;
            case AgvnMlangFix.FIX:
                s.putExtra(AgvnMlangFix.EXTRA, fix.to);
                return true;
            case AgvnEmulatorNoExec.FIX:
            case AgvnBox64Spin.FIX: // both set the 32-bit emulator
                s.putExtra("emulator", fix.to);
                return true;
            case AgvnDirectDraw.CNC:
            case AgvnDirectDraw.D7VK:
                s.putExtra("dxwrapperConfig", AgvnDirectDraw.apply(AgvnFixes.dxvkConfig(s), fix.to));
                return true;
            case "runtime-mfc": case "runtime-openal": case "runtime-physx": // the next start unpacks it
                s.putExtra(AgvnRuntimeFiles.EXTRA, AgvnRuntimeFiles.with(s.getExtra(AgvnRuntimeFiles.EXTRA), fix.to));
                return true;
            case AgvnFontConfig.FIX:
                s.putExtra(AgvnFontConfig.EXTRA, fix.to);
                return true;
            case AgvnVramTold.FIX:
                s.putExtra("graphicsDriverConfig", AgvnVramTold.apply(AgvnFixes.driverConfig(s), fix.to));
                return true;
            case AgvnDx12.FIX:
                s.putExtra("dxwrapperConfig", AgvnDx12.apply(AgvnFixes.dxvkConfig(s), fix.to));
                return true;
            default:
                return AgvnLockFixes.apply(s, fix);
        }
    }

    /** The game's environment with Turnip's {@code flag} on (TU_DEBUG), its other flags kept. */
    static String withTuFlag(String env, String inherited, String flag) {
        EnvVars vars = new EnvVars(env == null ? "" : env);
        List<String> flags = AgvnFixEdits.renderFlags(env, inherited);
        if (!flags.contains(flag)) flags.add(flag);
        vars.put("TU_DEBUG", String.join(",", flags));
        return vars.toString();
    }

    /** PulseAudio for a game on ALSA, else ALSA. */
    static String otherAudio(String now) {
        return ALSA.equals(now) ? PULSE : ALSA;
    }

    private static String flag(String id) {
        return id.equals("render-sysmem") ? "sysmem" : id.equals("turnip-nolrz") ? "nolrz" : "noubwc";
    }

    private static int label(String id) {
        switch (id) {
            case "render-sysmem": return R.string.agvn_fix_render_sysmem;
            case "turnip-nolrz": return R.string.agvn_fix_turnip_nolrz;
            case "turnip-noubwc": return R.string.agvn_fix_turnip_noubwc;
            case "locale-ja": return R.string.agvn_fix_locale_ja;
            default: return R.string.agvn_fix_locale_zh;
        }
    }

    private static AgvnFixes.Fix fix(Context a, String id, int label, String to) {
        return new AgvnFixes.Fix(id, a.getString(label), to);
    }
}
