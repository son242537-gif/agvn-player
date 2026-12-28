/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.content.Context;

/** RAM figures used by the in-game guard and the pre-launch check. */
public final class RamGuard {
    /** Wine + emulator + renderer baseline measured on device (~1 GB), plus the game's texture pool. */
    public static final long BASELINE_MB = 1024;
    public static final long DEFAULT_REQUIRED_MB = 1536;
    /**
     * "Chạy nhẹ" has no Wine and no emulator. On a POCO F8 Pro (app 0.1.148, 29/12/2026, PSS) a Ren'Py 8 game took
     * 906 MB at its title screen, and four HTML games 159–312 MB, without their page's own process, which that run did
     * not count. Godot and KiriKiri have no figure yet and are held at the same.
     */
    static final long LIGHT_MB = 1024;
    /** No figure yet: mkxp-z keeps 20 MB of spare textures at most, the rest is what the game's scripts hold. */
    static final long RGSS_MB = 768;
    /** No figure yet: EasyRPG Player keeps 10 MB of pictures it does not show at most, for a 320×240 screen. */
    static final long EASYRPG_MB = 512;

    private RamGuard() {}

    public static long getAvailableRamMb(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem >> 20;
    }

    /** Free RAM a game needs at launch on Wine: texture pool + baseline, or 1.5 GB when the pool is unknown. */
    public static long getRequiredRamMb(int texturePoolMb) {
        return texturePoolMb > 0 ? texturePoolMb + BASELINE_MB : DEFAULT_REQUIRED_MB;
    }

    /** The same for the way the game runs ({@link AgvnHtmlGame#EXTRA_RUNNER}): its engine's own for "Chạy nhẹ". */
    static long getRequiredRamMb(String runner, int texturePoolMb) {
        if (AgvnHtmlGame.RUNNER_EASYRPG.equals(runner)) return EASYRPG_MB;
        if (AgvnHtmlGame.RUNNER_RGSS.equals(runner)) return RGSS_MB;
        return AgvnHtmlGame.isLight(runner) ? LIGHT_MB : getRequiredRamMb(texturePoolMb);
    }

    public static boolean needsCleanup(long availableMb, long requiredMb) {
        return availableMb < requiredMb;
    }
}
