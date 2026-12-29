/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;

/**
 * freedreno's OpenGL from the same Mesa as a downloaded Turnip ({@link AgvnDriverParts#TURNIP}), in that driver's
 * package. Both read one table of GPUs: the app's own two files come from two Mesa versions, and Adreno 825 opened with
 * its Turnip and not with its OpenGL. Only games on that Turnip use it, and once it did not open this phone's GPU they
 * go back to the app's own freedreno, or Zink ({@link AgvnOpenGlCheck}).
 */
public final class AgvnGlPair {
    /** Beside the driver's meta.json, laid out as assets/graphics_driver/opengl_freedreno.tzst. */
    static final String FILE = "opengl_freedreno.tzst";
    private static final String MARK = "freedreno@", FAILED = "opengl-pair:";

    private AgvnGlPair() {}

    /** The package for a game on {@code vulkanDriver} whose OpenGL is freedreno's; null when it has none to use. */
    public static File of(Context ctx, String graphicsDriver, String vulkanDriver) {
        if (!"freedreno".equalsIgnoreCase(graphicsDriver)) return null;
        File pair = in(new File(ctx.getFilesDir(), "contents/adrenotools"), vulkanDriver);
        return pair == null || prefs(ctx).getBoolean(FAILED + vulkanDriver, false) ? null : pair;
    }

    /** Pure: the package that came with {@code driver}, one of the app's to download, in {@code drivers}; or null. */
    static File in(File drivers, String driver) {
        File pair = AgvnDriverParts.byId(driver) == null ? null : new File(new File(drivers, driver), FILE);
        return pair != null && pair.isFile() ? pair : null;
    }

    /** What the mark beside the installed files says ({@link AgvnGlDriver#installed}). */
    public static String marker(String vulkanDriver) {
        return MARK + vulkanDriver;
    }

    /** Pure: the driver whose package {@code marker} names, or null for the app's own OpenGL drivers. */
    static String driver(String marker) {
        return marker.startsWith(MARK) ? marker.substring(MARK.length()) : null;
    }

    /** The package {@code marker} names did not open this phone's GPU, or cannot be unpacked. False when it names none. */
    public static boolean failed(Context ctx, String marker) {
        String driver = driver(marker);
        if (driver == null) return false;
        prefs(ctx).edit().putBoolean(FAILED + driver, true).apply();
        Log.w("AGVN", "the OpenGL that came with " + driver + " does not work here: the app's own from now on");
        return true;
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(AgvnOpenGlCheck.PREFS, Context.MODE_PRIVATE);
    }
}
