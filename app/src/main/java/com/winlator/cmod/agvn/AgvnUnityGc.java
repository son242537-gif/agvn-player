/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * A Unity game without its garbage collector: no memory is looked through for what can be freed. To do that, the
 * collector (Boehm's) stops the game's other threads, and under Wine on a phone one of them now and then never says
 * that it stopped: the game then stands still for good ({@link AgvnStartHang}). A Unity 2022.3 game (IL2CPP, Adreno
 * 830, 03/11/2026) did so in the first seconds of 5 starts out of 5; with the collector off it reached its menu and
 * played on. The price is RAM: about 200 MB more after 5 minutes, and it goes on growing. So it is a fix for a game that
 * stood still, never on by itself for others, and not offered to a game that has run out of RAM.
 *
 * <p>The collector reads {@link #VAR} as it starts: in every IL2CPP game looked at (Unity 2021.3 to 6000.3), and in the
 * Mono runtimes that know {@link #KNOWS} too (Unity 2019 to 2021.1; run on a PC, 2020.1 and 2021.1 went from over 400
 * collections to none, all else the same). The Mono of Unity 2021.3 and later still collects with it, and then hangs as it
 * waits for its finalizers: never for those. Nor for Unity up to 2017, whose mono.dll has another collector. Pure Java
 * except {@link #fix}.
 */
final class AgvnUnityGc {
    static final String FIX = "unity-gc-off", VAR = "GC_DONT_GC";
    private static final String KNOWS = "GC_INITIAL_HEAP_SIZE";

    private AgvnUnityGc() {}

    /** The fix for {@code s}, or null: no Unity game, one whose collector does not heed it, off already, short of RAM. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (!"UNITY".equals(AgvnEngineLogs.engine(s)) || AgvnMemorySaver.ranOut(s)) return null;
        EnvVars env = new EnvVars(s.container.getEnvVars());
        env.putAll(s.getExtra("envVars"));
        return env.has(VAR) || !heeds(AgvnEngineLogs.exe(s)) ? null
                : new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_unity_gc_off), "1");
    }

    /** True when the collector of the Unity game of {@code exe} is off with {@link #VAR} set. */
    static boolean heeds(File exe) {
        File dir = exe.getParentFile();
        File il2cpp = AgvnRgssGame.child(dir, "GameAssembly.dll");
        if (il2cpp != null) return il2cpp.isFile();
        File mono = AgvnRgssGame.child(AgvnRgssGame.child(dir, "MonoBleedingEdge"), "EmbedRuntime");
        File runtime = AgvnRgssGame.child(mono, "mono-2.0-bdwgc.dll");
        return runtime != null && runtime.isFile()
                && AgvnUnityInput.contains(runtime, KNOWS.getBytes(StandardCharsets.US_ASCII));
    }
}
