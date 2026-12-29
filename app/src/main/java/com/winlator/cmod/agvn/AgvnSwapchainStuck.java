/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A DirectX game that froze right after DXVK made its swap chain again. A Unity 2022.3 game (D3D11, Adreno 830, app
 * 0.1.74, 03/11/2026) showed its Unity logo, then asked for its menu's resolution and vsync: DXVK made the swap chain
 * again in FIFO, printed its properties, and nothing more. The game's main thread waited at 0% CPU, black, at every
 * start, and its Player.log stopped there. It was taken for a wait on the frame it presented (VK_KHR_present_wait,
 * {@link AgvnPresentSync}). Tried on that game, this proved wrong: it was Unity's garbage collector ({@link
 * AgvnUnityGc}), the game stopped somewhere else at each start, and the swap chain was only the last thing DXVK had to
 * say. So a new start and the collector come first there. The sign in Wine's tail: DXVK made a swap chain twice or more,
 * and printed nothing after the last one but its properties. With "froze" it is game-problems.json's
 * "swapchain-frozen". Pure Java.
 *
 * <p>Nor did the game load a DLL after it: its code went on past that swap chain. Fuck Everything (Unity 6000.3, Adreno
 * 825, 30/11/2026) made its swap chain twice at start, drew its logo for 5 s, loaded steam_api64.dll, and froze 1-2 s
 * later, 10 times; "Tắt Present Wait" and "Đồng bộ khung hình" changed nothing ({@link AgvnFrozenRest}).
 */
final class AgvnSwapchainStuck {
    static final String MADE = "Presenter: Actual swap chain properties";
    /** A line of DXVK's own log: "info:  ", "warn:  ", "err:   "; Wine's are "err:module:...". */
    private static final Pattern DXVK = Pattern.compile("^(?:info|warn|err):\\s{2,}\\S");
    /** One of the properties under {@link #MADE}: "info:    Present mode: ...". */
    private static final Pattern PROPERTY = Pattern.compile("^info:\\s{4,}\\S");
    /** Wine's module lines, a thread's: "00e0:warn:module:find_builtin_dll ...", "00e0:err:module:import_dll ...". */
    private static final Pattern MODULE = Pattern.compile("^[0-9a-f]{4}:(?:warn|err|fixme):module:");

    private AgvnSwapchainStuck() {}

    /**
     * True when DXVK made a swap chain at least twice and printed nothing after the last one but its properties, and
     * the game loaded no DLL after it.
     */
    static boolean lastWords(List<String> lines) {
        int made = 0;
        boolean last = false;
        for (String line : lines) {
            if (line != null && MODULE.matcher(line).find()) last = false; // the game's code went on
            if (line == null || !DXVK.matcher(line).find()) continue;
            if (line.contains(MADE)) {
                made++;
                last = true;
            } else if (!PROPERTY.matcher(line).find()) {
                last = false;
            }
        }
        return made >= 2 && last;
    }
}
