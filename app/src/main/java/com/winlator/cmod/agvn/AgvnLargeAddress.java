/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.io.File;

/**
 * A 32-bit game that ran out of memory while the phone had RAM to spare. Windows gives a 32-bit program 2 GB of
 * addresses unless its exe is marked "large address aware", whatever RAM there is, and a game with many pictures in
 * memory (KiriKiri, Wolf RPG, RPG Maker with large maps) uses them up. Wine gives such a program 4 GB with
 * WINE_LARGE_ADDRESS_AWARE=1, Proton's switch (the name is in the ntdll of the Proton 9 and 10 AGVN ships). MTool
 * sets the mark in the game's exe instead (its "anti-crash patch", read from its files on 01/12/2026); AGVN leaves the
 * exe as it is and tells Wine.
 *
 * <p>Offered by "Game hết RAM" to a game whose exe is 32-bit and not so marked, not turned on for every 32-bit game:
 * a program that was never tried above 2 GB may not expect such addresses. Pure Java but {@link #fix}.
 */
final class AgvnLargeAddress {
    static final String FIX = "large-address", ENV = "WINE_LARGE_ADDRESS_AWARE";

    private AgvnLargeAddress() {}

    /** True when {@code envVars}, the game's own variables, already ask Wine for 4 GB. */
    static boolean on(String envVars) {
        return "1".equals(new EnvVars(envVars).get(ENV));
    }

    /** {@code envVars} with the switch on. */
    static String with(String envVars) {
        return AgvnLockFixes.withVar(envVars, ENV, "1");
    }

    /** The button for a game whose exe is 32-bit with 2 GB of addresses and has not the switch yet; else null. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (on(s.getExtra("envVars"))) return null;
        File exe = AgvnEngineLogs.exe(s);
        if (exe == null || !AgvnPeFacts.smallAddressSpace(exe)) return null;
        return new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_fix_large_address), "1");
    }

    /** Sets the switch among the game's own variables. The caller saves. */
    static void apply(Shortcut s) {
        s.putExtra("envVars", with(s.getExtra("envVars")));
    }
}
