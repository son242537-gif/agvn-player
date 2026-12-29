/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.regex.Pattern;

/**
 * Graphics drivers a phone may download beside the ones it has, each a part of {@link AgvnParts}: a ZIP with a
 * meta.json, as {@link AgvnDriverPackage} installs one. A phone is offered one at most, by its chip, and only as a fix
 * ({@link AgvnDriverFix}); no game starts with one by itself. None is offered while its part has no size (not published).
 * Pure Java.
 */
public final class AgvnDriverParts {
    static final class Driver {
        /** The name in the package's meta.json, thus its folder's and the "version" of a game's driver settings. */
        final String id;
        final AgvnParts.Part part;
        /** The least Android (API level) it runs on. */
        final int android;
        /** More than it takes unpacked. */
        final long unpacked;
        private final Pattern chips;

        private Driver(String id, AgvnParts.Part part, int android, int unpackedMb, String chips) {
            this.id = id;
            this.part = part;
            this.android = android;
            this.unpacked = (long) unpackedMb << 20;
            this.chips = Pattern.compile(chips + "(?!\\d)", Pattern.CASE_INSENSITIVE);
        }

        /** True when it has {@code gpu}, a renderer's name ("Adreno (TM) 740"). */
        boolean has(String gpu) {
            return gpu != null && chips.matcher(gpu).find();
        }
    }

    /**
     * Turnip of Mesa 26.3.4, newer than the app's own (26.2.0-devel), which stays: it opens Adreno 722, 812, 831 and the
     * second kind of 840, which that one does not know, and draws right on 710, 720 and 722 ({@link AgvnTurnipTiles}).
     * What it is made of: scripts/agvn/turnip. Its id holds "turnip", which the app knows a Turnip by.
     */
    static final Driver TURNIP = new Driver("turnip26.3.4", AgvnParts.TURNIP_26_3, 28, 64,
            "Adreno\\D*(6\\d\\d|702|7(10|20|22|25|30|35|40|50)|8(10|12|25|29|30|31|40))");

    /**
     * PanVK for a Mali phone's own kernel driver (github.com/JimVulkan/mali-panvk 1.7.0, MIT, no root): the chips its page
     * names, G610 and G715 among them that nobody tried. It unpacks BCn textures itself. The kernel's say: {@link AgvnKbase}.
     */
    static final Driver PANVK = new Driver("panvk-mali-1.7.0", AgvnParts.PANVK, 31, 64,
            "Mali-G(31|51|52|57|68|71|72|76|77|78|610|615|710|715|720|925|1-Ultra)");

    /**
     * RADV for the Xclipse GPU of an Exynos phone (github.com/JimVulkan/radv-xclipse 1.9.5, MIT, no root). Not for an Exynos
     * with a Mali (1280, 1380). It reads BCn textures as they are, which holds less graphics memory than unpacked ones.
     */
    static final Driver RADV = new Driver("radv-xclipse-1.9.5", AgvnParts.RADV, 34, 64,
            "Xclipse\\D*(530|540|550|920|940|950|960)");
    /** Ray tracing hangs these two with {@link #RADV} (its page, 12/2026), so a game is not shown that they can. */
    private static final Pattern NO_RAYS = Pattern.compile("Xclipse\\D*9[56]0(?!\\d)", Pattern.CASE_INSENSITIVE);
    private static final String[] RAYS = {"VK_KHR_ray_tracing_pipeline", "VK_KHR_ray_query", "VK_KHR_acceleration_structure"};

    private static final Driver[] ALL = {TURNIP, PANVK, RADV};

    private AgvnDriverParts() {}

    /** The driver for a phone with {@code gpu} on Android {@code sdk}, published or not; null when there is none. */
    static Driver forPhone(String gpu, int sdk) {
        for (Driver d : ALL) if (d.has(gpu) && sdk >= d.android) return d;
        return null;
    }

    /** True when {@code driver} is one of these, installed or not. */
    public static boolean isPart(String driver) {
        return byId(driver) != null;
    }

    /**
     * What the app's own picture is drawn with for a game on {@code driver}: the same, but the phone's own instead of a
     * downloaded driver for another GPU than Adreno, so a bad one leaves the app's buttons on the screen.
     */
    public static String forDisplay(String driver) {
        return isPart(driver) && !TURNIP.id.equals(driver) ? AgvnFixes.SYSTEM : driver;
    }

    /** The extensions hidden from a game ({@code hidden}, "A,B") with those {@code driver} must not use on {@code gpu}. */
    public static String hidden(String driver, String gpu, String hidden) {
        if (!RADV.id.equals(driver) || gpu == null || !NO_RAYS.matcher(gpu).find()) return hidden;
        StringBuilder all = new StringBuilder(hidden == null ? "" : hidden);
        for (String ray : RAYS) if (all.indexOf(ray) < 0) all.append(all.length() > 0 ? "," : "").append(ray);
        return all.toString();
    }

    /** The driver called {@code id} in a game's settings, or null: one of the app's own, the phone's or the player's. */
    static Driver byId(String id) {
        for (Driver d : ALL) if (d.id.equals(id)) return d;
        return null;
    }
}
