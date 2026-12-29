/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.ProcessHelper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Locale;

/**
 * A game that loaded DirectX 12 by itself while it started, without VKD3D, and soon ended: Wine's own d3d12.dll cannot
 * run most such games. {@link AgvnVkd3d} gives VKD3D to a game whose files say it draws with nothing else; one that
 * loads d3d12.dll as it runs, or could also use DirectX 11, is not told apart by its files. So the app looks at the
 * DLLs in the game's processes (/proc/PID/maps) while it starts, and "Tự sửa lỗi" offers VKD3D ({@link #FIX}).
 *
 * <p>Only an offer, never by itself: Unreal Engine 5 loads d3d12.dll just to ask, picks it when it works, and that
 * stopped UE 5.8 games as they started. VKD3D needs Vulkan 1.3 and a DXVK 2.x beside it: no offer without them.
 */
final class AgvnDx12 {
    static final String FIX = "vkd3d-on";
    /** The finding's parameter for a game that loaded DirectX 12; it travels with it to the library. */
    static final String PARAM = "dx12";
    private static volatile boolean loaded;

    private AgvnDx12() {}

    /** A new game starts (AgvnSessionTrack.start). */
    static void reset() {
        loaded = false;
    }

    /** Every tick of {@link AgvnStartupProgress}, off the UI thread, until it is found. */
    static void look() {
        if (loaded || AgvnVkd3d.on()) return;
        for (String pid : ProcessHelper.listRunningWineProcesses()) {
            try (Reader maps = new FileReader(new File("/proc/" + pid + "/maps"))) {
                if (!has(maps)) continue;
            } catch (IOException e) {
                continue; // the process ended meanwhile
            }
            loaded = true;
            AgvnSessionLog.event("Game nạp d3d12.dll của Wine (DirectX 12), chưa có VKD3D");
            return;
        }
    }

    /** True when a process with these {@code maps} (/proc/PID/maps) has Direct3D 12 loaded. */
    static boolean has(Reader maps) throws IOException {
        BufferedReader in = new BufferedReader(maps);
        for (String line; (line = in.readLine()) != null; ) {
            String name = line.substring(line.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
            if (name.equals("d3d12.dll") || name.equals("d3d12core.dll")) return true;
        }
        return false;
    }

    /** For "Tự sửa lỗi": the game ended early and had loaded DirectX 12. After the rest of the evidence is in. */
    static void into(AgvnEvidence ev) {
        if (!loaded || !ev.endedEarly()) return;
        ev.params.put(PARAM, "1");
        // "DirectX 12 is not supported", OK: its splash was no picture of the game's
        ev.dx12Ended = ev.endedByGame && ev.exitKnown && !ev.exitClean && !ev.unseen && !AgvnOwnWindow.framed();
    }

    /** VKD3D for the game of {@code finding}, or null when it did not load DirectX 12 or VKD3D would not run here. */
    static AgvnFixes.Fix fix(Context a, Shortcut s, AgvnProblemCatalog.Finding finding) {
        if (finding == null || !finding.params.containsKey(PARAM) || !AgvnFixes.dxvk(s)) return null;
        int system = AgvnDxvkPick.systemVulkan(a);
        String dxvk = AgvnDxvkPick.forLaunch(AgvnFixes.dxvkVersion(s), AgvnOpenGlCheck.driver(a, s), system);
        return offered(AgvnFixes.dxvkConfig(s), dxvk, vulkan13(a, s))
                ? new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_vkd3d), AgvnVkd3d.VERSION) : null;
    }

    static boolean offered(String config, String dxvk, boolean vulkan13) {
        return vulkan13 && dxvk != null && dxvk.startsWith("2.")
                && AgvnVkd3d.none(AgvnFixEdits.configValue(config, AgvnVkd3d.KEY, ','));
    }

    /** The game's driver has Vulkan 1.3, and its settings do not tell it a lower one. */
    static boolean vulkan13(Context a, Shortcut s) {
        String told = AgvnFixEdits.configValue(AgvnFixes.driverConfig(s), "vulkanVersion", ';');
        return !told.equals("1.0") && !told.equals("1.1") && !told.equals("1.2")
                && (AgvnFixes.turnip(a, s) || AgvnDxvkPick.atLeast(AgvnDxvkPick.systemVulkan(a), 1, 3));
    }

    static String apply(String config, String version) {
        return AgvnFixEdits.withConfigValue(config, AgvnVkd3d.KEY, version, ',');
    }
}
