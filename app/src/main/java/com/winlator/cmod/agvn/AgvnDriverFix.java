/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.DefaultVersion;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;

/**
 * A driver to download ({@link AgvnDriverParts}) as a fix of "Tự sửa lỗi": for a problem another driver may cure, after
 * the fixes that cost no download. A game that runs on one and has such a problem gets the way back first, in one tap,
 * as the fix "driver-other": to the app's Turnip or the phone's own driver. The driver a game had stays installed, and
 * other games keep theirs.
 */
public final class AgvnDriverFix {
    static final String ID = "driver-part", OTHER = "driver-other";
    /** The driver the game had before the fix, for one that does not come or does not open the phone's GPU. */
    static final String EXTRA_BEFORE = "agvnDriverBefore";

    private AgvnDriverFix() {}

    /** Adds to {@code fixes} of {@code finding} the driver this phone may download, or moves the way back from it first. */
    static void offer(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Set<String> tried,
            List<AgvnFixes.Fix> fixes) {
        if (!finding.fixes().contains(OTHER)) return;
        if (on(a, s) != null) {
            backFirst(fixes, back(a, s), tried);
            return;
        }
        String gpu = AgvnDeviceFacts.gpu(a);
        AgvnDriverParts.Driver d = AgvnDriverParts.forPhone(gpu, Build.VERSION.SDK_INT);
        if (tried.contains(ID) || d == null || !d.part.published()) return;
        if (d == AgvnDriverParts.PANVK && !AgvnKbase.fits(gpu, AgvnKbase.read())) return; // its kernel driver is too old
        if (installed(a, d) && !DriverSafety.isUsable(a, d.id)) return; // here already, and it does not open the GPU
        String size = Formatter.formatShortFileSize(a, d.part.size);
        fixes.add(AgvnWineBuild.place(fixes),
                new AgvnFixes.Fix(ID, a.getString(R.string.agvn_nc_fix_driver_part, d.part.name(a), size), d.id));
    }

    /** Pure: {@code back} at the head of {@code fixes}, once; not again when it was tried, or no other fix gets a turn. */
    static void backFirst(List<AgvnFixes.Fix> fixes, AgvnFixes.Fix back, Set<String> tried) {
        if (back == null || tried.contains(back.id)) return;
        fixes.removeIf(fix -> fix.id.equals(back.id));
        fixes.add(0, back);
    }

    /** The downloaded driver the game starts with, or null. */
    static AgvnDriverParts.Driver on(Context a, Shortcut s) {
        AgvnDriverParts.Driver d = AgvnDriverParts.byId(chosen(s));
        return d != null && d.id.equals(AgvnOpenGlCheck.driver(a, s)) ? d : null;
    }

    /** From a downloaded driver to what the app starts such a phone with, or null when neither is usable. */
    static AgvnFixes.Fix back(Activity a, Shortcut s) {
        String to = before(a, chosen(s));
        return DriverSafety.isUsable(a, to)
                ? new AgvnFixes.Fix(OTHER, a.getString(R.string.agvn_nc_fix_driver_back), to) : null;
    }

    private static String before(Context a, String driver) {
        boolean turnip = AgvnDriverParts.TURNIP.id.equals(driver) && DriverSafety.isUsable(a, DefaultVersion.WRAPPER_ADRENO);
        return turnip ? DefaultVersion.WRAPPER_ADRENO : AgvnFixes.SYSTEM;
    }

    private static String chosen(Shortcut s) {
        return AgvnFixEdits.configValue(AgvnFixes.driverConfig(s), "version", ';');
    }

    /** Sets the driver; {@link #prepare} brings it. The caller saves. */
    static void apply(Shortcut s, AgvnFixes.Fix fix) {
        String own = chosen(s);
        s.putExtra(EXTRA_BEFORE, own.isEmpty() ? AgvnFixes.SYSTEM : own);
        set(s, fix.to);
    }

    private static void set(Shortcut s, String driver) {
        s.putExtra("graphicsDriverConfig",
                AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), "version", driver, ';'));
    }

    /**
     * Before a library start (PreLaunchCheck): the driver of a game set to one, downloaded with the player's yes and
     * installed once, then asked whether it opens this GPU. When it does not come, or does not open it, the game goes
     * back to the driver it had; the fix never ran.
     */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        AgvnDriverParts.Driver d = AgvnDriverParts.byId(chosen(s));
        if (d == null || AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) {
            next.run();
            return;
        }
        new Thread(() -> {
            boolean fetched = installed(a, d)
                    || d.part.published() && AgvnPartDialog.await(a, d.part, d.unpacked) && install(a, d);
            boolean opens = fetched && DriverSafety.isUsable(a, d.id);
            String before = opens ? null : before(a, d.id);
            a.runOnUiThread(() -> {
                if (!opens) {
                    if (fetched) Toast.makeText(a, R.string.agvn_nc_driver_part_failed, Toast.LENGTH_LONG).show();
                    putBack(s, before);
                    AgvnRepairCheck.notFetched(a, s, ID);
                }
                if (!a.isFinishing() && !a.isDestroyed()) next.run();
            });
        }, "AgvnDriverFix").start();
    }

    /** The driver from before {@link #apply} again, {@code otherwise} when none is kept. */
    private static void putBack(Shortcut s, String otherwise) {
        String before = s.getExtra(EXTRA_BEFORE);
        set(s, before.isEmpty() ? otherwise : before);
        s.putExtra(EXTRA_BEFORE, null);
        s.saveData();
    }

    /**
     * At every start: the driver settings {@code config} of a game, with the driver from before for a downloaded one that
     * is not on this phone (started from the home screen, or removed since). The game's own setting follows, so the fix
     * on trial is not taken for on ({@link AgvnRepairCheck}).
     */
    public static String atLaunch(Context ctx, Shortcut s, String config) {
        AgvnDriverParts.Driver d = s == null ? null : AgvnDriverParts.byId(AgvnFixEdits.configValue(config, "version", ';'));
        if (d == null || installed(ctx, d)) return config;
        Log.w("AGVN", "driver " + d.id + " is not on this phone, back to the one before");
        putBack(s, before(ctx, d.id));
        return AgvnFixes.driverConfig(s);
    }

    private static File folder(Context ctx) {
        return new File(ctx.getFilesDir(), "contents/adrenotools"); // AdrenotoolsManager's
    }

    private static boolean installed(Context ctx, AgvnDriverParts.Driver d) {
        return DriverSafety.onPhone(folder(ctx), d.id);
    }

    private static boolean install(Context ctx, AgvnDriverParts.Driver d) {
        File drivers = folder(ctx);
        if (!drivers.isDirectory() && !drivers.mkdirs()) return false;
        try {
            String name = AgvnDriverPackage.install(Files.newInputStream(AgvnParts.file(ctx, d.part).toPath()), drivers);
            if (!name.equals(d.id)) Log.w("AGVN", "driver " + d.id + " not installed: \"" + name + "\"");
        } catch (IOException | RuntimeException e) { // a damaged ZIP throws both
            Log.w("AGVN", "driver " + d.id + " not installed", e);
        }
        boolean there = installed(ctx, d);
        if (there) AgvnParts.unpacked(ctx, d.part);
        return there;
    }
}
