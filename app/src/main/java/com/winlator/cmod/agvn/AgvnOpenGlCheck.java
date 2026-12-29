/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.xenvironment.ImageFs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Whether OpenGL starts on this phone with a Vulkan driver. AGVN draws OpenGL with Mesa's Zink on the game's Vulkan
 * driver, and WineD3D draws DirectX with OpenGL, so when Zink does not start ("failed to load driver: zink", the
 * problem {@value #PROBLEM}) WineD3D cannot help a game DXVK fails on. Thorn Sin (06/10, PowerVR BXM-8-256, Vulkan 1.1)
 * ran on WineD3D five times and failed each time, with nothing left to try: Zink did not start on that driver, and
 * DXVK's DirectX 11 needs features it lacks. Once Zink failed, no game is offered WineD3D with that driver
 * ({@link AgvnFixes}), and a game on WineD3D is offered DXVK back. Kept per driver and app version, as
 * {@link DriverSafety} keeps its probes: another driver or a newer Mesa may start. A game whose DirectX 11 level
 * WineD3D did not reach with a driver (Zink started, without features the game needs) is not offered WineD3D again
 * with it.
 * <p>With Turnip, OpenGL is freedreno's own driver (kgsl). Its Mesa did not know an Adreno 825: "MESA-LOADER: failed
 * to retrieve device information", "failed to load driver: kgsl", then no GLX, and Kim Dung Quần Hiệp Truyện 5 (RPG
 * Maker in Wine, drawing with OpenGL) closed after 9 s, four times (Xiaomi 25053RT47C, 0.1.110, 27/11/2026). Once
 * freedreno failed so on a phone, OpenGL there goes through Zink on Turnip ({@link #freedrenoUnusable}), for every
 * game: freedreno draws nothing on it. Kept per bundled freedreno ({@link #FREEDRENO_BUILD}), as a newer one may know
 * the GPU; it was kept per app version, which made such a phone fail once more after every update.
 * <p>A phone with a GPU that report named need not fail once first (maintainer's rule, 01/12/2026): the bundled
 * freedreno does not hold that GPU at all ({@link #NOT_KNOWN}), so OpenGL goes through Zink there from the first game.
 */
public final class AgvnOpenGlCheck {
    static final String PROBLEM = "opengl-unavailable", PREFS = "agvn_opengl", ZINK_FAILED = "failed to load driver: zink";
    /** A game's DirectX 11 level was not reached ("d3d11-level"); the doctor-state key of a WineD3D that fell short. */
    static final String LEVEL_PROBLEM = "d3d11-level", SHORT = "wined3dShort";
    /** freedreno did not open the GPU, and the app may not start the game again itself: the library says what changed. */
    static final String SWITCHED = "opengl-switched";
    /** freedreno's OpenGL (the "freedreno" driver's kgsl) could not open the GPU. */
    static final String KGSL_FAILED = "failed to load driver: kgsl";
    private static final String FREEDRENO = "freedreno-gl";
    /** Set once {@link #forgetMixedUp} looked: the mark of the installed driver is beside its files from here on. */
    private static final String MARK_SHARED = "markBesideFiles";
    /**
     * The bundled freedreno OpenGL (assets/graphics_driver/opengl_freedreno.tzst). Bump when that file changes, and
     * look through {@link #NOT_KNOWN} again. 1 = Mesa 26.3.0-devel (git-3ba8711559).
     */
    static final int FREEDRENO_BUILD = 1;
    /**
     * GPUs build {@link #FREEDRENO_BUILD} does not know, each from a phone's report: Adreno 825 (Xiaomi 25053RT47C,
     * 0.1.110, 27/11/2026, "failed to load driver: kgsl"; the build's own list of GPUs has 810, 829, 830 and 840, and
     * no 825). Adreno 845 and 850 (Snapdragon 8 Elite Gen 6, asked for on 22/12/2026) are not in that list either; it
     * matters there with a Turnip the player installed. A phone's own failure ({@link #freedrenoFailed(Context)}) finds any other.
     */
    private static final String[] NOT_KNOWN = {"Adreno (TM) 825", "Adreno (TM) 845", "Adreno (TM) 850"};
    private static final String TAG = "AGVN";

    private AgvnOpenGlCheck() {}

    /** The Vulkan driver {@code s} starts with, as DriverSafety resolves it ("System", "turnip26.2.0"). */
    static String driver(Context ctx, Shortcut s) {
        String chosen = AgvnFixEdits.configValue(AgvnFixes.driverConfig(s), "version", ';');
        return DriverSafety.resolveUsable(ctx, chosen.isEmpty() ? AgvnFixes.SYSTEM : chosen);
    }

    static String key(String driver, long appVersionCode) {
        return driver + "@" + appVersionCode;
    }

    /** True when Wine's lines say Zink did not start ("failed to load driver: zink"), however the game ended. */
    static boolean zinkFailed(java.util.List<String> lines) {
        for (String line : lines) if (line != null && line.contains(ZINK_FAILED)) return true;
        return false;
    }

    /** True when Wine's lines say freedreno's OpenGL did not open the GPU ({@link #KGSL_FAILED}). */
    static boolean freedrenoFailed(java.util.List<String> lines) {
        for (String line : lines) if (line != null && line.contains(KGSL_FAILED)) return true;
        return false;
    }

    /** True when the bundled freedreno is known not to hold {@code gpuRenderer} ("Adreno (TM) 825"). */
    static boolean notKnown(String gpuRenderer) {
        String gpu = gpuRenderer == null ? "" : gpuRenderer.trim();
        for (String name : NOT_KNOWN) if (name.equalsIgnoreCase(gpu)) return true;
        return false;
    }

    /** The key freedreno's failure on this phone is kept under: per bundled build. */
    static String freedrenoKey(int build) {
        return FREEDRENO + "#" + build;
    }

    /** True when {@code keys} hold a failure kept per app version ("freedreno-gl@118"): all were of build 1. */
    static boolean failedBefore(java.util.Set<String> keys, int build) {
        if (build != 1) return false;
        for (String key : keys) if (key.startsWith(FREEDRENO + "@")) return true;
        return false;
    }

    /** freedreno's OpenGL did not open this phone's GPU: from now on Zink. True when it was not known before. */
    static boolean freedrenoFailed(Context ctx) {
        String installed = AgvnGlDriver.installed(ImageFs.find(ctx).getRootDir());
        if (AgvnGlPair.failed(ctx, installed)) return true; // a downloaded driver's: says nothing of the bundled one
        if (freedrenoUnusable(ctx)) return false;
        // with another driver's files there, or none, "kgsl" fails whatever the GPU is (AgvnGlDriver)
        if (!"freedreno".equals(installed)) return false;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(freedrenoKey(FREEDRENO_BUILD), true).apply();
        Log.i(TAG, "freedreno's OpenGL does not open this GPU: OpenGL goes through Zink from now on");
        return true;
    }

    /**
     * Once on a phone, before a game's OpenGL driver is chosen: a failure an older app kept is forgotten where freedreno
     * may have started on Zink's files ({@link AgvnGlDriver#mayHaveMixed}), so it is tried again there.
     */
    public static void forgetMixedUp(Context ctx, List<Container> containers) {
        android.content.SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(MARK_SHARED, false)) return;
        android.content.SharedPreferences.Editor edit = prefs.edit().putBoolean(MARK_SHARED, true);
        List<String> marks = new ArrayList<>();
        for (Container c : containers) marks.add(c.getExtra(AgvnGlDriver.OLD_MARK));
        if (AgvnGlDriver.mayHaveMixed(marks))
            for (String key : prefs.getAll().keySet()) if (key.startsWith(FREEDRENO)) edit.remove(key);
        edit.apply();
    }

    /** True when the bundled freedreno's OpenGL did not open this phone's GPU: OpenGL goes through Zink. */
    private static boolean failedHere(Context ctx) {
        android.content.SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getBoolean(freedrenoKey(FREEDRENO_BUILD), false)
                || failedBefore(prefs.getAll().keySet(), FREEDRENO_BUILD);
    }

    /** True when freedreno's OpenGL does not open this phone's GPU: it failed here, or does not know the GPU. */
    public static boolean freedrenoUnusable(Context ctx) {
        return failedHere(ctx) || notKnown(DriverSafety.getGpuRenderer(ctx));
    }

    /** The same for a game on {@code vulkanDriver}, which may have brought a freedreno of its own ({@link AgvnGlPair}). */
    public static String openGl(Context ctx, String graphicsDriver, String vulkanDriver) {
        return AgvnGlPair.of(ctx, graphicsDriver, vulkanDriver) != null ? "freedreno" : openGl(ctx, graphicsDriver);
    }

    /** The OpenGL driver for {@code graphicsDriver}: "freedreno" with Turnip unless it failed, else "zink". */
    private static String openGl(Context ctx, String graphicsDriver) {
        return "freedreno".equalsIgnoreCase(graphicsDriver) && !freedrenoUnusable(ctx) ? "freedreno" : "zink";
    }

    /** At the start of a session: why a Turnip game's OpenGL goes through Zink, when it does. */
    public static void noteAtStart(Context ctx, String graphicsDriver, String vulkanDriver) {
        if (AgvnGlPair.of(ctx, graphicsDriver, vulkanDriver) != null) {
            AgvnSessionLog.event("OpenGL: freedreno đi cùng driver " + vulkanDriver);
            return;
        }
        if (!"freedreno".equalsIgnoreCase(graphicsDriver) || !freedrenoUnusable(ctx)) return;
        if (failedHere(ctx)) {
            AgvnSessionLog.event("OpenGL chạy qua Vulkan (Zink): driver OpenGL freedreno không mở được GPU của máy này"
                    + " (\"" + KGSL_FAILED + "\")");
        } else {
            AgvnSessionLog.event("OpenGL chạy qua Vulkan (Zink): driver OpenGL freedreno của bản này chưa biết GPU "
                    + DriverSafety.getGpuRenderer(ctx));
        }
    }

    /** {@code s} ended with Zink not starting: OpenGL does not work with its driver. */
    static void failed(Context ctx, Shortcut s) {
        String driver = driver(ctx, s);
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(key(driver, DriverSafety.appVersionCode(ctx)), true).apply();
        Log.i(TAG, "OpenGL (Zink) does not start with the " + driver + " driver: WineD3D is not offered with it");
    }

    /** True when Zink did not start with {@code s}'s driver, in this app version. */
    static boolean failedBefore(Context ctx, Shortcut s) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(key(driver(ctx, s), DriverSafety.appVersionCode(ctx)), false);
    }

    /** True when {@code s} draws DirectX with WineD3D (the fix "wined3d" sets it). */
    static boolean wined3d(Shortcut s) {
        return "wined3d".equals(s.getExtra("dxwrapper", s.container.getDXWrapper()));
    }

    /** The DXVK {@code s} goes back to: its container's, else the default one. */
    static String dxvkBack(Shortcut s) {
        String own = s.container.getDXWrapper();
        return own != null && own.contains("dxvk") ? own : Container.DEFAULT_DXWRAPPER;
    }

    /**
     * True when a game that ended with {@code problem} while drawing with {@code dxwrapper} needs more DirectX 11 than
     * WineD3D gives: Zink started, but without features the game's level needs (MK Days, Mali-G610, 10/10/2026).
     */
    static boolean fellShort(String problem, String dxwrapper) {
        return LEVEL_PROBLEM.equals(problem) && "wined3d".equals(dxwrapper);
    }

    /**
     * {@code s} ended with {@code problem}, drawing as {@code ran} says (its container's DirectX when not its own):
     * when WineD3D fell short of it ({@link #fellShort}), WineD3D is not offered to it again with its driver, in this
     * app version. Kept in its doctor {@code state}; true when kept.
     */
    static boolean keepShort(Context ctx, Shortcut s, Properties state, String problem, Map<String, String> ran) {
        String dx = ran.containsKey("dxwrapper") ? ran.get("dxwrapper") : s.container.getDXWrapper();
        if (!fellShort(problem, dx)) return false;
        state.setProperty(SHORT, key(driver(ctx, s), DriverSafety.appVersionCode(ctx)));
        Log.i(TAG, s.name + " needs more DirectX 11 than WineD3D gives: no WineD3D for it with this driver");
        return true;
    }

    /** True when WineD3D fell short of {@code s} with its driver, in this app version ({@link #keepShort}). */
    static boolean shortBefore(Context ctx, Shortcut s, Properties state) {
        return state != null && key(driver(ctx, s), DriverSafety.appVersionCode(ctx)).equals(state.getProperty(SHORT));
    }
}
