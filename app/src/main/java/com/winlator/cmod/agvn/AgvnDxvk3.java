/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.GPUInformation;
import com.winlator.cmod.core.KeyValueSet;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DXVK 3 with VKD3D-Proton 3 (both of December 2026), only for a game on Proton 11 whose graphics driver is new enough.
 * DXVK 3 asks for Vulkan 1.4 and Wine 10.1: on Proton 9 it crashed (gdi32 there lacks D3DKMTOpenResource2), and Proton
 * 10 is Wine 10.0. So the pair is locked ({@link #fits}) twice: when "Tự sửa lỗi" offers it, and at each start, where a
 * game set to it that has since moved to another Wine or driver gets the DXVK it had before again ({@link #atLaunch}).
 * <p>The two are parts the app downloads ({@link AgvnParts#DXVK3}, {@link AgvnParts#VKD3D3}); a game that uses no DirectX
 * 12 gets the first alone. Neither is offered, or in any list of versions, before it is published. The versions' names
 * hold "proton11", which tells them from a DXVK 3 the player installed: that one is never touched.
 */
public final class AgvnDxvk3 {
    static final String ID = "dxvk-3";
    /** The packages' version names (scripts/agvn/dxvk/make-dxvk-part.py). */
    static final String DXVK = "3.2.1-proton11", VKD3D = "3.2-proton11";
    /** What both need beyond Vulkan 1.4 (the projects' "Driver support" pages, 12/2026). */
    static final List<String> NEEDS =
            Arrays.asList("VK_EXT_robustness2", "VK_EXT_transform_feedback", "VK_EXT_depth_clip_enable");
    /** The DXVK the game had before the fix and, on a Mali, what unpacked its textures ({@link #kept}). */
    static final String EXTRA_BEFORE = "agvnDxvkBefore";
    private static final String OTHER = "dxvk-other", TYPE = "bcnEmulationType";
    private static final long UNPACKED_BYTES = 128L << 20;

    private AgvnDxvk3() {}

    /** Pure: the lock. {@code vulkan}: the driver's own ("1.4.335"). */
    static boolean fits(boolean proton11, String vulkan, List<String> extensions) {
        return proton11 && vulkan != null && vulkan.matches("(1\\.([4-9]|\\d\\d)|[2-9])\\..*") && extensions.containsAll(NEEDS);
    }

    private static boolean fits(Context ctx, Container c, String driver) {
        if (!AgvnWine11.runs(c)) return false; // the driver is only asked for a game on Proton 11
        try {
            return fits(true, GPUInformation.getVulkanVersion(driver, ctx),
                    Arrays.asList(GPUInformation.enumerateExtensions(driver, ctx)));
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Adds to {@code fixes} of a problem another DXVK may cure this one, or moves the way back from it first. */
    static void offer(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Set<String> tried,
            List<AgvnFixes.Fix> fixes) {
        if (!finding.fixes().contains(OTHER) || !AgvnFixes.dxvk(s)) return;
        if (DXVK.equals(AgvnFixes.dxvkVersion(s))) {
            String label = a.getString(R.string.agvn_fix_dxvk, AgvnDxvkPick.NEW);
            AgvnDriverFix.backFirst(fixes, new AgvnFixes.Fix(OTHER, label, AgvnDxvkPick.NEW), tried);
            return;
        }
        if (tried.contains(ID) || !AgvnParts.DXVK3.published() || !AgvnParts.VKD3D3.published()
                || !fits(a, s.container, AgvnOpenGlCheck.driver(a, s))) return;
        String size = Formatter.formatShortFileSize(a, AgvnParts.DXVK3.size); // VKD3D's own download says its size
        fixes.add(AgvnWineBuild.place(fixes),
                new AgvnFixes.Fix(ID, a.getString(R.string.agvn_nc_dxvk_sarek, AgvnParts.DXVK3.name(a), size), DXVK));
    }

    /** True for a game with a VKD3D, chosen by the player or given at each start ({@link AgvnVkd3d}). Reads files. */
    private static boolean dx12(Shortcut s) {
        if (!AgvnVkd3d.none(AgvnFixEdits.configValue(AgvnFixes.dxvkConfig(s), AgvnVkd3d.KEY, ','))) return true;
        String path = AgvnExeRedirect.toUnixPath(s.path, s.container);
        return AgvnVkd3d.why(s.getExtra(AgvnGameImporter.EXTRA_ENGINE), path == null ? null : new java.io.File(path)) != null;
    }

    /**
     * Before a library start (PreLaunchCheck): the DLLs for a game set to the pair, downloaded with the player's yes and
     * installed once. When they do not come the game goes back to the DXVK it had; the fix never ran.
     */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        if (AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER)) || !AgvnFixes.dxvk(s)
                || !DXVK.equals(AgvnFixes.dxvkVersion(s)) || !AgvnWine11.runs(s.container)) {
            next.run();
            return;
        }
        new Thread(() -> {
            boolean there = get(a, AgvnParts.DXVK3, "dxvk-", DXVK) && (!dx12(s) || get(a, AgvnParts.VKD3D3, "vkd3d-", VKD3D));
            a.runOnUiThread(() -> {
                if (!there) {
                    if (AgvnParts.DXVK3.published()) Toast.makeText(a, R.string.agvn_nc_dxvk_sarek_failed, Toast.LENGTH_LONG).show();
                    setBack(s);
                    s.saveData();
                    AgvnRepairCheck.notFetched(a, s, ID);
                }
                if (!a.isFinishing() && !a.isDestroyed()) next.run();
            });
        }, "AgvnDxvk3").start();
    }

    private static boolean get(Activity a, AgvnParts.Part part, String type, String version) {
        return AgvnSarek.installed(a, type + version) || part.published()
                && AgvnPartDialog.await(a, part, UNPACKED_BYTES) && AgvnSarek.install(a, part, type, version);
    }

    /** {@link AgvnFixApply}, before it sets the version ({@link #prepare} brings it): what {@link #setBack} needs. */
    static void keepBefore(Shortcut s) {
        s.putExtra(EXTRA_BEFORE, kept(AgvnFixes.dxvkConfig(s), AgvnFixes.driverConfig(s)));
    }

    /** Pure: "1.10.3;compute" of a game's DXVK and driver settings. */
    static String kept(String dxvkConfig, String driverConfig) {
        return AgvnFixEdits.configValue(dxvkConfig, "version", ',') + ";" + AgvnFixEdits.configValue(driverConfig, TYPE, ';');
    }

    /** Pure: the DXVK in {@code kept}, the app's own when none is known. */
    static String dxvkBefore(String kept) {
        String version = kept.split(";", -1)[0];
        return version.isEmpty() ? AgvnDxvkPick.NEW : version;
    }

    /** Pure: {@code driverConfig} with the unpacker in {@code kept}, unless the player chose another since the fix. */
    static String driverBefore(String driverConfig, String kept) {
        String type = kept.substring(kept.indexOf(';') + 1);
        boolean ours = AgvnBcnLayer.UNPACK.equals(AgvnFixEdits.configValue(driverConfig, TYPE, ';')); // AgvnBcnLayer.follow
        return type.isEmpty() || !ours ? driverConfig : AgvnFixEdits.withConfigValue(driverConfig, TYPE, type, ';');
    }

    private static void setBack(Shortcut s) {
        String kept = s.getExtra(EXTRA_BEFORE), driver = AgvnFixes.driverConfig(s), was = driverBefore(driver, kept);
        s.putExtra("dxwrapperConfig",
                AgvnFixEdits.withConfigValue(AgvnFixes.dxvkConfig(s), "version", dxvkBefore(kept), ','));
        if (!was.equals(driver)) s.putExtra("graphicsDriverConfig", was);
        s.putExtra(EXTRA_BEFORE, null);
    }

    /**
     * At a start, after {@link AgvnVkd3d#atLaunch}: the lock again, for a game set to one of the two. {@code driver}: the
     * settings of its graphics driver, which tell the wrapper to show Vulkan 1.4 when DXVK 3 stays (it shows 1.3 else).
     */
    public static void atLaunch(Context ctx, Shortcut s, Container c, ContentsManager contents, KeyValueSet config,
            Map<String, String> driver) {
        boolean dxvk = DXVK.equals(config.get("version"));
        if (!dxvk && !VKD3D.equals(config.get(AgvnVkd3d.KEY))) return;
        boolean fits = fits(ctx, c, DriverSafety.resolveUsable(ctx, driver.get("version")));
        fit(config, driver, dxvkBefore(s == null ? "" : s.getExtra(EXTRA_BEFORE)),
                fits && contents.getProfileByEntryName("dxvk-" + DXVK) != null,
                fits && contents.getProfileByEntryName("vkd3d-" + VKD3D) != null);
        String now = config.get("version");
        Log.i("AGVN", "DXVK 3 " + (fits ? "may run here" : "needs Proton 11 and a driver with Vulkan 1.4") + ": using "
                + now + ", VKD3D " + config.get(AgvnVkd3d.KEY));
        if (dxvk && !DXVK.equals(now) && s != null && !s.getExtra("dxwrapperConfig").isEmpty()) setBack(s);
    }

    /**
     * Pure: {@code config} and {@code driver} of a start on which DXVK 3 and VKD3D 3 may run and are there, or not:
     * then with the DXVK from {@code before}.
     */
    static void fit(KeyValueSet config, Map<String, String> driver, String before, boolean dxvk, boolean vkd3d) {
        boolean three = DXVK.equals(config.get("version"));
        if (three && !dxvk) config.put("version", before);
        if (three && dxvk) driver.put("vulkanVersion", "1.4");
        String twelve = config.get(AgvnVkd3d.KEY);
        if (VKD3D.equals(twelve) && !vkd3d) config.put(AgvnVkd3d.KEY, AgvnVkd3d.VERSION);
        else if (three && dxvk && vkd3d && AgvnVkd3d.VERSION.equals(twelve)) config.put(AgvnVkd3d.KEY, VKD3D);
    }
}
