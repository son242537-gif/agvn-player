/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * A game whose exe is wrapped by a protection layer the app cannot run. gpShell.dll is the only DLL such an exe (and its
 * UnityPlayer.dll and GameAssembly.dll) loads; it loads gpHackerProc.dll, which maps a copy of ntdll.dll of its own and
 * jumps into the x64 "syscall" stubs there. Under an ARM64EC Wine with FEX that is no code FEX runs: an execute fault,
 * and a black screen before the engine is loaded (Unity, Snapdragon 8 Elite, 14/12/2026). None of the emulator's and
 * Wine's settings changed it; only a rebuilt FEX and Wine could. So the player is told when the game is added, and
 * "Tự sửa lỗi" says why instead of offering a dozen fixes that cannot help. The app does not touch the layer.
 */
final class AgvnGuarded {
    /** The DLLs of layers seen to stop here, as {@link AgvnPeFacts#imports} names them. */
    private static final List<String> LAYERS = Arrays.asList("gpshell", "gphackerproc");

    private AgvnGuarded() {}

    /** The protection layer {@code exe} starts with ("gpshell.dll"), or null. Reads the exe's header. */
    static String layer(File exe) {
        List<String> loads = AgvnPeFacts.imports(exe);
        if (loads != null) for (String dll : LAYERS) if (loads.contains(dll)) return dll + ".dll";
        return null;
    }

    /** The end of {@code s}'s game, told to the catalog ("guarded", {layer}). */
    static void into(AgvnEvidence ev, Shortcut s) {
        String layer = layer(AgvnExeMain.launched(s, AgvnEngineLogs.exe(s)));
        ev.guarded = layer != null;
        if (layer != null) ev.params.put("layer", layer);
    }
}
