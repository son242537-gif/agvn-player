/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Collections;
import java.util.List;

/**
 * "Tự sửa lỗi" for a slow game that picks its graphics by the video memory it is told: a phone tells it about three
 * quarters of its RAM (8,341 MB on one), which reads like a strong PC card, and the game may start on High. The fix
 * tells it what a card of the phone's strength has ("Bộ nhớ thiết bị tối đa" of the driver). It saves no RAM by itself
 * (docs/agvn/giam-ram.md), and which games change was never measured, so it is only a fix with a way back, for engines
 * whose games do pick. Not for DirectX 8 and 9, whose games may then say video memory ran out.
 */
final class AgvnVramTold {
    static final String FIX = "vram-told", KEY = "maxDeviceMemory";

    private AgvnVramTold() {}

    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (!AgvnFixes.dxvk(s) || !picks(AgvnRunMode.engine(s.getExtra(AgvnGameImporter.EXTRA_ENGINE)))) return null;
        if (!asMeasured(AgvnFixEdits.configValue(AgvnFixes.driverConfig(s), KEY, ';'))) return null;
        File exe = AgvnEngineLogs.exe(s);
        if (oldDirectX(exe != null ? AgvnPeFacts.imports(exe) : null)) return null;
        String mb = String.valueOf(megabytes(DeviceTierManager.current(a)));
        return new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_vram, mb), mb);
    }

    /** The game is told what the phone has: nobody set a number. */
    static boolean asMeasured(String value) {
        return value.isEmpty() || value.equals("0");
    }

    /** Unreal and Unity games, and those of an engine the app does not know; the others draw 2D and pick nothing. */
    static boolean picks(GameExeResolver.Engine engine) {
        return engine == GameExeResolver.Engine.UNREAL || engine == GameExeResolver.Engine.UNITY
                || engine == GameExeResolver.Engine.UNKNOWN;
    }

    /** The exe itself loads Direct3D 8 or 9 and nothing newer ({@code imports}: null when it could not be read). */
    static boolean oldDirectX(List<String> imports) {
        List<String> dlls = imports != null ? imports : Collections.emptyList();
        return (dlls.contains("d3d8") || dlls.contains("d3d9")) && !dlls.contains("d3d11") && !dlls.contains("dxgi");
    }

    /** 2 GB is the least: below it newer games say the card is too small. */
    static int megabytes(DeviceTier tier) {
        return tier == DeviceTier.FLAGSHIP ? 4096 : 2048;
    }

    static String apply(String driverConfig, String mb) {
        return AgvnFixEdits.withConfigValue(driverConfig, KEY, mb, ';');
    }
}
