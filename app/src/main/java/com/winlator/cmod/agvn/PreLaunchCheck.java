/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;

/**
 * Runs right before a game starts, from the library or elsewhere ({@link AgvnStartCheckActivity}): looks at its card ({@link AgvnStartCard}), unpacks Proton 10 for a game "Tự
 * sửa lỗi" moves there ({@link AgvnWine10Fix}), refreshes the Unreal Engine.ini overrides, asks about battery saver
 * ({@link AgvnPowerSave}), warns about game files that were copied only partly ({@link AgvnGameFilesCheck}) and
 * checks that enough RAM is free. When RAM is short the
 * player is asked to close other apps and re-check, or to play anyway.
 * AGVN never kills other apps itself (Android 14+ only lets an app kill its own processes anyway).
 * Free RAM the app may not use ({@link AgvnRamLimit}) is said once for a game.
 */
public final class PreLaunchCheck {
    private static final String TAG = "AGVN";

    private PreLaunchCheck() {}

    /** A start from the library: the checks, then {@code game}, the start of its screen, which makes none of its own. */
    public static void start(Activity activity, Shortcut shortcut, Intent game) {
        run(activity, shortcut, () -> activity.startActivity(AgvnStartCheckActivity.passed(game)));
    }

    /** A question answered with no ends in {@link AgvnStartCheckActivity#over}, not in {@code launch}. */
    static void run(Activity activity, Shortcut shortcut, Runnable launch) {
        if (!AgvnStartCard.ready(activity, shortcut)) { // its card is gone, or names no program to start
            AgvnStartCheckActivity.over(activity);
            return;
        }
        // a fix changed the way a page game runs, and its saves stayed; every answer goes on with the start
        if (AgvnPageSaveMove.before(activity, shortcut, () -> run(activity, shortcut, launch))) return;
        Runnable checks = () -> {
            // what this very start runs it on; the game's file may hold no runner until then (AgvnLightRecheck)
            String runner = AgvnLightRecheck.runner(shortcut);
            Runnable start = () -> AgvnGameMove.prepare(activity, shortcut, launch); // last: a start given up leaves the game where it is
            // a game on EasyRPG Player that asks for an RTP the phone lacks is offered the download first
            AgvnDriverFix.prepare(activity, shortcut, () -> // a graphics driver "Tự sửa lỗi" chose, once downloaded
                    AgvnEasyRpgRtp.prepare(activity, shortcut, runner, () -> checks(activity, shortcut, runner, start)));
        };
        AgvnWine10Fix.prepare(activity, shortcut, () -> AgvnWine11Fix.prepare(activity, shortcut,
                () -> AgvnFexNew.prepare(activity, shortcut, () -> AgvnDxvk3.prepare(activity, shortcut,
                        () -> AgvnSarek.prepare(activity, shortcut, checks)))));
    }

    private static void checks(Activity activity, Shortcut shortcut, String runner, Runnable launch) {
        if (!AgvnGameMove.asked(shortcut)) applyUeConfig(activity, shortcut); // else in the environment it moves to
        int pool = parseInt(shortcut.getExtra(AgvnGameImporter.EXTRA_TEXTURE_POOL, "0"));
        long requiredMb = RamGuard.getRequiredRamMb(runner, pool);
        AgvnPowerSave.ask(activity, () ->
                AgvnGameFilesCheck.run(activity, shortcut, runner, () -> AgvnPageSize.ask(activity, shortcut, runner,
                        () -> check(activity, shortcut, requiredMb, launch))));
    }

    private static void check(Activity activity, Shortcut shortcut, long requiredMb, Runnable launch) {
        long available = RamGuard.getAvailableRamMb(activity);
        if (!RamGuard.needsCleanup(available, requiredMb)) {
            checkLimit(activity, shortcut, requiredMb, launch);
            return;
        }
        Log.w(TAG, "pre-launch: " + available + " MB free, " + requiredMb + " MB wanted");
        AgvnWholeButtons.show(new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_prelaunch_title)
                .setMessage(activity.getString(R.string.agvn_prelaunch_message, requiredMb, available))
                .setPositiveButton(R.string.agvn_prelaunch_recheck, (d, w) -> check(activity, shortcut, requiredMb, launch))
                .setNeutralButton(R.string.agvn_prelaunch_play_anyway, (d, w) -> launch.run())
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> AgvnStartCheckActivity.over(activity))
                .setOnCancelListener(d -> AgvnStartCheckActivity.over(activity))
                .create());
    }

    /**
     * Enough RAM is free, but Android 17 may let the app use less than the game needs. Closing other apps does not change
     * that and it is the same at every start, so it is said once, and not for a game that has run well here.
     */
    private static void checkLimit(Activity activity, Shortcut shortcut, long requiredMb, Runnable launch) {
        long limit = AgvnRamLimit.limitMb(activity);
        long left = limit < 0 ? requiredMb : AgvnRamLimit.leftMb(limit, AgvnMemoryProbe.read(new File("/proc/self/status")));
        if (left >= requiredMb || AgvnGoodConfig.hasGood(AgvnGoodConfig.load(activity, shortcut))
                || !DriverSafety.tell(activity.getSharedPreferences("agvn_ram_limit_told", Context.MODE_PRIVATE),
                        shortcut.file.getPath(), requiredMb + " / " + limit)) {
            launch.run();
            return;
        }
        Log.w(TAG, "pre-launch: the app may use " + left + " MB more of " + limit + ", " + requiredMb + " MB wanted");
        new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_nc_ram_limit_title)
                .setMessage(activity.getString(R.string.agvn_nc_ram_limit_message, requiredMb, left))
                .setPositiveButton(R.string.agvn_prelaunch_play_anyway, (d, w) -> launch.run())
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> AgvnStartCheckActivity.over(activity))
                .setOnCancelListener(d -> AgvnStartCheckActivity.over(activity))
                .show();
    }

    /**
     * Writes the profile's Engine.ini overrides and texture pool for imported Unreal games; safe to repeat. The pool is
     * smaller where the game's Vulkan driver unpacks BCn textures, and Siêu nhẹ's for a game that ran out of RAM on
     * this phone ({@link AgvnMemorySaver#ueTexturePool}).
     */
    public static void applyUeConfig(Context ctx, Shortcut shortcut) {
        try {
            if (!GameExeResolver.Engine.UNREAL.name().equals(shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE))) return;
            String profilePath = shortcut.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH);
            String gameDirPath = shortcut.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
            if (profilePath.isEmpty() || gameDirPath.isEmpty()) return;
            String json = FileUtils.readString(new File(profilePath));
            if (json == null) return;
            AgvnProfile profile = AgvnProfile.parse(json);
            File gameDir = new File(gameDirPath);
            String exe = shortcut.path.replace("\"", "");
            String relative = exe.startsWith(gameDir.getPath() + "/") ? exe.substring(gameDir.getPath().length() + 1) : exe;
            int grows = bcnGrows(ctx, shortcut);
            int stepPool = parseInt(shortcut.getExtra(AgvnGameImporter.EXTRA_TEXTURE_POOL, "0"));
            int pool = AgvnMemorySaver.ueTexturePool(stepPool, AgvnMemorySaver.ranOut(shortcut), grows);
            File wineUser = new File(shortcut.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
            for (File ini : UeIniWriter.apply(wineUser, UeIniWriter.projectName(gameDir, relative), UeIniWriter.overrides(profile, pool)))
                Log.i(TAG, "Engine.ini updated (texture pool " + pool + " MB): " + ini);
        } catch (Exception e) {
            Log.w(TAG, "Engine.ini update failed", e);
        }
    }

    /** How much larger BCn textures get with the game's Vulkan driver, as it will really start ({@link AgvnBcn#grows}). */
    static int bcnGrows(Context ctx, Shortcut s) {
        String config = AgvnFixes.driverConfig(s);
        String chosen = AgvnFixEdits.configValue(config, "version", ';');
        String driver = DriverSafety.resolveUsable(ctx, chosen.isEmpty() ? AgvnFixes.SYSTEM : chosen);
        return AgvnBcn.grows(AgvnFixEdits.configValue(config, "bcnEmulation", ';'),
                AgvnFixEdits.configValue(config, "bcnEmulationType", ';'), driver);
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
