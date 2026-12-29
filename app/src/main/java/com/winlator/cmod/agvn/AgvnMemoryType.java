/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.util.Arrays;
import java.util.List;

/**
 * Graphics memory for a 32-bit Windows game, asked for in another way. Such a program reaches only its first 4 GB of
 * addresses, so Wine has the Vulkan wrapper (libvulkan_wrapper.so; Pipetto-crypto/mesa, wrapper_device_memory.c) put
 * the memory there: the wrapper asks for memory that has a file, and maps the file where Wine says. "auto" asks for a
 * DMA-BUF, then an AHardwareBuffer, then the driver's own memory ("opaque"), and goes on to the next only when it got
 * none: a file that then cannot be mapped ends in "Mapping memory failed with VK_ERROR_MEMORY_MAP_FAILED" and a black
 * game (Mali-G57 and Mali-G68, 10/2026). Such a phone has not tried "opaque", which so comes first here; "ahb" is for
 * one that got a DMA-BUF. No phone here shows the fault, so both are the player's choice. A 64-bit game gets its
 * memory from the driver, whatever the setting says. Pure Java but {@link #fix}.
 */
final class AgvnMemoryType {
    static final String FIX_OPAQUE = "memory-opaque", FIX_AHB = "memory-ahb";
    static final String KEY = "resourceType", OPAQUE = "opaque", AHB = "ahb";
    /** The types that ask in one way only: any other word is "auto" to the wrapper. */
    private static final List<String> ONE_WAY = Arrays.asList(OPAQUE, AHB, "dmabuf");

    private AgvnMemoryType() {}

    /**
     * True when the type {@code to} asks for memory in a way the driver config {@code config} has not. {@code refused}:
     * the driver gave no memory at all, which "auto" has then asked for in every way. "opaque" gets its file through
     * the extension {@link AgvnGpuAlloc} hides.
     */
    static boolean helps(String config, String to, boolean refused) {
        String now = AgvnFixEdits.configValue(config, KEY, ';');
        if (now.equals(to) || refused && !ONE_WAY.contains(now)) return false;
        return !to.equals(OPAQUE) || !AgvnGpuAlloc.hidden(AgvnFixEdits.configValue(config, AgvnGpuAlloc.KEY, ';'));
    }

    /** "Đổi loại bộ nhớ đồ họa" for a 32-bit game drawn with Vulkan; null when it would change nothing. */
    static AgvnFixes.Fix fix(Context a, Shortcut s, AgvnProblemCatalog.Finding finding, String id) {
        String to = id.equals(FIX_OPAQUE) ? OPAQUE : AHB;
        boolean refused = finding != null && finding.id().equals("gpu-refused");
        if (!AgvnFixes.dxvk(s) || !helps(AgvnFixes.driverConfig(s), to, refused)) return null;
        if (refused && !AgvnMedia32.thirtyTwo(AgvnEngineLogs.exe(s))) return null; // the other problem names a 32-bit game
        return new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_memory_type, to.equals(OPAQUE) ? 1 : 2), to);
    }
}
