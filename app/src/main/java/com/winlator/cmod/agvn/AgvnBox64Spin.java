/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * A 32-bit game that crashed on WOWBox64 and did not end. An access violation nobody handles leaves WOWBox64 0.4.2 with
 * one thread that spins at 99% of a core, and the screen stays black for good: seen on a POCO on 29/12/2026 with ten
 * settings, its four presets and WAIT, SAFEFLAGS, STRONGMEM, X87DOUBLE and FORWARD among them. FEXCore ends the same
 * program with 0xC0000005, which "Tự sửa lỗi" reads, and may run the game. So the black-screen bar ({@link AgvnBlackScreen})
 * offers it first for a 32-bit game on WOWBox64 that shows nothing while a thread keeps a core busy, also for one that
 * has no window at all.
 */
final class AgvnBox64Spin {
    static final String FIX = "emulator-fexcore";
    /** {@link AgvnSlowWatch}'s last polls that must find a thread at a full core and no frame: 10 s. */
    static final int POLLS = 2;
    private static volatile boolean stuck;

    private AgvnBox64Spin() {}

    /** A game starts (AgvnSessionTrack.start). */
    static void reset() {
        stuck = false;
    }

    /** AgvnSlowWatch polled the game, on its own thread: {@code window} holds the last polls, oldest first. */
    static void sampled(Shortcut s, List<AgvnSlowWatch.Sample> window) {
        stuck = spins(window) && (stuck || runs(s));
    }

    /** True when the last {@link #POLLS} polls found a thread at a full core and not one frame. Pure Java. */
    static boolean spins(List<AgvnSlowWatch.Sample> window) {
        if (window.size() < POLLS) return false;
        for (AgvnSlowWatch.Sample poll : window.subList(window.size() - POLLS, window.size()))
            if (!AgvnFrozenRest.still(poll) || poll.cpu < AgvnSlowWatch.CPU_BUSY) return false;
        return true;
    }

    /** What the bar goes by: a game stuck so without a window leaves the screen as black as one with a black window. */
    static AgvnBlackScreenRules.Look look(AgvnBlackScreenRules.Look seen) {
        return look(seen, stuck, AgvnOwnWindow.open());
    }

    /** {@code open}: a window of the game's is there after all ({@link AgvnOwnWindow#open}), maybe with a still picture. */
    static AgvnBlackScreenRules.Look look(AgvnBlackScreenRules.Look seen, boolean stuck, boolean open) {
        return stuck && !open && seen == AgvnBlackScreenRules.Look.NO_WINDOW ? AgvnBlackScreenRules.Look.BLACK : seen;
    }

    /**
     * FEXCore for a game stuck so, or null: also when it did not help this game before, and when WOWBox64 was itself
     * tried since the last good run, over what the game did on FEXCore.
     */
    static AgvnFixes.Fix blackFix(Context a, Shortcut s, Properties state) {
        if (!stuck || AgvnGoodConfig.tried(state).contains(AgvnEmulatorNoExec.FIX)) return null;
        return AgvnFailedFix.untried(state, fix(a), AgvnUpdater.installedCode(a));
    }

    /** FEXCore for a 32-bit game that WOWBox64 runs, else null. Reads the exe's header. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        return runs(s) ? fix(a) : null;
    }

    private static AgvnFixes.Fix fix(Context a) {
        return new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_emulator_fexcore), AgvnEmulatorNoExec.FEX);
    }

    private static boolean runs(Shortcut s) {
        File exe = runs(s.container.getWineVersion(), s.getExtra("emulator", s.container.getEmulator()))
                ? AgvnMlangFix.exe(s) : null;
        return exe != null && AgvnMedia32.thirtyTwo(exe);
    }

    /** WOWBox64 runs the 32-bit code: under an arm64ec Wine, unless FEXCore is set for it. Pure Java. */
    static boolean runs(String wine, String emulator) {
        return wine != null && wine.toLowerCase(Locale.ROOT).contains("arm64ec")
                && !AgvnEmulatorNoExec.FEX.equalsIgnoreCase(emulator);
    }
}
