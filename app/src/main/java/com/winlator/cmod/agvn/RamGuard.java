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
     * not count. RPG Maker, Godot and KiriKiri have no figure yet and are held at the same: too low a level, and
     * Android closes a heavy game midway with nothing said before. docs/agvn/giam-ram.md says how to measure one.
     */
    static final long LIGHT_MB = 1024;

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

    /** The same for the way the game runs ({@link AgvnHtmlGame#EXTRA_RUNNER}): "Chạy nhẹ" has a level of its own. */
    static long getRequiredRamMb(String runner, int texturePoolMb) {
        return AgvnHtmlGame.isLight(runner) ? LIGHT_MB : getRequiredRamMb(texturePoolMb);
    }

    public static boolean needsCleanup(long availableMb, long requiredMb) {
        return availableMb < requiredMb;
    }
}
