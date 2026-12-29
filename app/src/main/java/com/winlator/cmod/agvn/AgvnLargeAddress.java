/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.io.File;

/**
 * How many addresses a 32-bit game has. Windows gives a 32-bit program 2 GB unless its exe is marked "large address
 * aware", whatever RAM there is. Proton gives every one 4 GB: with WINE_LARGE_ADDRESS_AWARE unset the switch is on, and
 * only a value other than 1 turns it off (virtual_set_large_address_space in the machine code of ntdll.so of the
 * Proton 9, 10 and 11 packages of the app, read 29/12/2026). So until then the first button of "Game hết RAM", which
 * set it to 1, changed nothing.
 *
 * <p>What can change something is offered instead, for an exe that is 32-bit and not so marked:
 * <ul>
 *   <li>address-2gb: "0", the 2 GB of Windows, for a game that crashes: one never tried above 2 GB may take such an
 *   address for a negative number. It costs room for pictures, so it is only ever the player's choice;</li>
 *   <li>large-address: back to 4 GB, for a game that ran out of memory with the switch off.</li>
 * </ul>
 */
final class AgvnLargeAddress {
    static final String FIX = "large-address", LESS = "address-2gb", ENV = "WINE_LARGE_ADDRESS_AWARE";

    private AgvnLargeAddress() {}

    /** True when the game's variables, else its container's, keep it at 2 GB: the switch is there, and not 1. */
    static boolean off(String game, String container) {
        EnvVars vars = new EnvVars(container);
        vars.putAll(game);
        return vars.has(ENV) && !vars.get(ENV).trim().matches("\\+?0*1(?:[^0-9].*)?"); // as Wine reads it: atoi() is 1
    }

    /** The button {@code id} for a game whose exe is 32-bit and not marked, when it changes something; else null. */
    static AgvnFixes.Fix fix(Context a, Shortcut s, String id) {
        boolean less = LESS.equals(id);
        if (off(s.getExtra("envVars"), s.container.getEnvVars()) == less) return null;
        File exe = AgvnEngineLogs.exe(s);
        if (exe == null || !AgvnPeFacts.smallAddressSpace(exe)) return null;
        return new AgvnFixes.Fix(id, a.getString(less ? R.string.agvn_nc_fix_address_2gb : R.string.agvn_fix_large_address),
                less ? "0" : "1");
    }
}
