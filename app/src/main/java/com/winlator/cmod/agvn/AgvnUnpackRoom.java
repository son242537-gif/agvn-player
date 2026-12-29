/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.format.Formatter;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

/** What the player is offered when the phone has no room for a game that is to be unpacked. */
final class AgvnUnpackRoom {
    private AgvnUnpackRoom() {}

    /** A set of archives fits when each goes once it is unpacked ({@link AgvnUnpackSpent}): only with the player's yes. */
    static void askDeleting(MainActivity a, AgvnUnpackException e, Runnable yes) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_nen_deleting_title)
                .setMessage(a.getString(R.string.agvn_nc_nen_deleting_ask, Formatter.formatShortFileSize(a, e.bytes)))
                .setPositiveButton(R.string.agvn_nc_nen_deleting_yes, (d, w) -> yes.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }
}
