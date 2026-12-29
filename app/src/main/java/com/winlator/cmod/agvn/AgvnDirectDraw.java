/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Tự sửa lỗi" for the picture of an old game that draws with DirectDraw or Direct3D 7 and before: DXVK begins at
 * Direct3D 8, so Wine's own ddraw.dll draws it. The app carries two others ("DDraw Wrapper" in the DXVK settings), which
 * a player had to know of: cnc-ddraw for 2D games, D7VK for 3D ones. Offered only for a 32-bit game that loads ddraw.dll,
 * no later Direct3D and no OpenGL (many games load ddraw.dll only to ask for the video memory), and has no ddraw.dll of
 * its own beside its exe.
 */
final class AgvnDirectDraw {
    static final String CNC = "ddraw-cnc", D7VK = "ddraw-d7vk", KEY = "ddrawrapper";
    private static final Map<String, Boolean> KNOWN = new ConcurrentHashMap<>();

    private AgvnDirectDraw() {}

    /** {@link #CNC} or {@link #D7VK} for {@code s}, or null when it is no such game or already has one of these. */
    static AgvnFixes.Fix fix(Context a, Shortcut s, String id) {
        if (!AgvnFixes.dxvk(s) || !wines(AgvnFixes.dxvkConfig(s))) return null;
        if (id.equals(D7VK) && !AgvnDx12.vulkan13(a, s)) return null; // it is a DXVK 2
        String exe = AgvnExeRedirect.toUnixPath(s.path, s.container);
        if (exe == null || !drawsWithIt(new File(exe))) return null;
        return id.equals(CNC) ? new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_ddraw_2d), "cnc-ddraw")
                : new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_ddraw_3d), "d7vk");
    }

    /** The game's settings leave DirectDraw to Wine. */
    static boolean wines(String config) {
        String wrapper = AgvnFixEdits.configValue(config, KEY, ',');
        return wrapper.isEmpty() || AgvnDxvkSet.wineDdraw(wrapper);
    }

    static String apply(String config, String wrapper) {
        return AgvnFixEdits.withConfigValue(config, KEY, wrapper, ',');
    }

    /** True when {@code exe} is a game that draws with DirectDraw. Remembered while the app runs. */
    static boolean drawsWithIt(File exe) {
        return KNOWN.computeIfAbsent(exe.getPath() + "@" + exe.lastModified(), k -> read(exe));
    }

    private static boolean read(File exe) {
        if (AgvnPeFacts.machine(exe) != 0x14c) return false;
        boolean ddraw = false;
        for (File f : AgvnVkd3d.files(exe)) {
            if (f.getName().equalsIgnoreCase("ddraw.dll")) return false;
            List<String> imports = AgvnPeFacts.imports(f);
            for (String dll : imports != null ? imports : Collections.<String>emptyList()) {
                if (dll.equals("ddraw")) ddraw = true;
                else if (dll.equals("d3d12") || AgvnVkd3d.OTHER_APIS.contains(dll)) return false;
            }
        }
        return ddraw;
    }
}
