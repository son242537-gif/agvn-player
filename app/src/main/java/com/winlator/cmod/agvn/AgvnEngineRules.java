/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Fixes that Linux players' public lists give to many games (umu-protonfixes, BSD-2, and Valve's Proton script), as
 * rules by the game's kind: no game of these lists is named here and nothing is copied from them. Each is offered over
 * the problem it cures and never put on by itself, since what it costs or breaks on a phone is not measured.
 * <ul>
 *   <li>heap-safe: Wine keeps memory a game gave back a while longer, and hands out memory filled with zeros
 *   (WINE_HEAP_DELAY_FREE, WINE_HEAP_ZERO_MEMORY, which the ntdll.dll of the app's Proton 9, 10 and 11 all read). For
 *   a game that uses memory it already gave back, or reads some it never wrote: Windows forgives that more often. It
 *   costs some RAM and time;</li>
 *   <li>ue-dx11: an Unreal game that loaded DirectX 12 and closed is told to draw with DirectX 11 (-dx11, an argument
 *   of Unreal's own), before the app tries VKD3D ({@link AgvnDx12});</li>
 *   <li>kirikiri-movie: a KiriKiri game draws its movies in its own picture instead of a window over it
 *   (-vomstyle=layer). The scripts of some KiriKiri Z games read it; in any other game it changes nothing.</li>
 * </ul>
 */
final class AgvnEngineRules {
    static final String HEAP = "heap-safe", UNREAL_11 = "ue-dx11", MOVIE = "kirikiri-movie";
    static final List<String> IDS = Arrays.asList(HEAP, UNREAL_11, MOVIE);
    static final String DELAY = "WINE_HEAP_DELAY_FREE", ZERO = "WINE_HEAP_ZERO_MEMORY";
    static final String DX11 = "-dx11", LAYER = "-vomstyle=layer";

    private AgvnEngineRules() {}

    /** The fix {@code id} for {@code s}, or null when it is not one of {@link #IDS} or would change nothing. */
    static AgvnFixes.Fix make(Context a, Shortcut s, AgvnProblemCatalog.Finding finding, String id) {
        String engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE), args = s.getExtra("execArgs");
        switch (id) {
            case HEAP: {
                EnvVars env = new EnvVars(s.container.getEnvVars());
                env.putAll(s.getExtra("envVars"));
                return heapSafe(env) ? null : new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_heap), "1");
            }
            case UNREAL_11:
                return finding != null && finding.params.containsKey(AgvnDx12.PARAM) && picksDirectX(engine, args)
                        ? new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_ue_dx11), DX11) : null;
            case MOVIE:
                return moviesOver(engine, args)
                        ? new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_kirikiri_movie), LAYER) : null;
            default:
                return null;
        }
    }

    /** Does {@code fix} on the game's settings; false when it is not one of {@link #IDS}. The caller saves. */
    static boolean apply(Shortcut s, AgvnFixes.Fix fix) {
        if (!IDS.contains(fix.id)) return false;
        if (HEAP.equals(fix.id)) s.putExtra("envVars", withSafeHeap(s.getExtra("envVars")));
        else s.putExtra("execArgs", AgvnFixEdits.withArgs(s.getExtra("execArgs"), fix.to));
        return true;
    }

    static boolean heapSafe(EnvVars env) {
        return "1".equals(env.get(DELAY)) && "1".equals(env.get(ZERO));
    }

    static String withSafeHeap(String env) {
        return AgvnLockFixes.withVar(AgvnLockFixes.withVar(env, DELAY, "1"), ZERO, "1");
    }

    /** An Unreal game left to pick its DirectX by itself: no argument names one, OpenGL or Vulkan. */
    static boolean picksDirectX(String engine, String args) {
        if (!GameExeResolver.Engine.UNREAL.name().equals(engine)) return false;
        for (String arg : words(args)) {
            if (arg.matches("[-/](dx1[0-2]|d3d1[0-2]|sm[456]|es31|vulkan|opengl\\d?)")) return false;
        }
        return true;
    }

    /** A KiriKiri game whose arguments do not say how it shows movies. */
    static boolean moviesOver(String engine, String args) {
        if (!GameExeResolver.Engine.KIRIKIRI.name().equals(engine)) return false;
        for (String arg : words(args)) if (arg.startsWith("-vomstyle")) return false;
        return true;
    }

    private static String[] words(String args) {
        return (args == null ? "" : args).trim().toLowerCase(Locale.ROOT).split("\\s+");
    }
}
