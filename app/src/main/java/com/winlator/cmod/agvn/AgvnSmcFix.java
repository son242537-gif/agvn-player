/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.fexcore.FEXCorePresetManager;

/**
 * How FEX watches for a game that changes its own code while it runs (FEX_SMCCHECKS), for a 32-bit game FEX would not
 * run the code of ({@link AgvnEmulatorNoExec}). FEX's usual way ("mtrack") takes the right to write from the pages it
 * has translated and gives it back at a fault; with several threads in the same pages, one of them can then find the
 * page not executable (FEX issue 6197). Both other ways passed there:
 * <ul>
 *   <li>emulator-smc-off: "none", no watch at all. As fast as before; a game that does change its own code (many copy
 *   protections, some script engines) runs the old code and may go wrong;</li>
 *   <li>emulator-smc-full: "full", the code is compared each time it runs. Right for every game, and very slow.</li>
 * </ul>
 * So they come last, after Wine's own DLL, WOWBox64 and the steadier emulator, and the app never tries them by itself.
 */
final class AgvnSmcFix {
    static final String OFF = "emulator-smc-off", FULL = "emulator-smc-full";
    static final String VAR = "FEX_SMCCHECKS", NONE_VALUE = "none", FULL_VALUE = "full";

    private AgvnSmcFix() {}

    /** The fix {@code id} for a game whose 32-bit code FEX runs, unless it runs so already; else null. */
    static AgvnFixes.Fix make(Context a, Shortcut s, String id) {
        if (AgvnEmulatorNoExec.fix(a, s) == null) return null;
        EnvVars fex = FEXCorePresetManager.getEnvVars(a, s.getExtra("fexcorePreset", s.container.getFEXCorePreset()));
        fex.putAll(s.container.getEnvVars());
        fex.putAll(s.getExtra("envVars"));
        String to = value(id);
        return to.equalsIgnoreCase(fex.get(VAR)) ? null : new AgvnFixes.Fix(id, a.getString(OFF.equals(id)
                ? R.string.agvn_nc_fix_smc_off : R.string.agvn_nc_fix_smc_full), to);
    }

    static boolean is(String id) {
        return OFF.equals(id) || FULL.equals(id);
    }

    static String value(String id) {
        return OFF.equals(id) ? NONE_VALUE : FULL_VALUE;
    }
}
