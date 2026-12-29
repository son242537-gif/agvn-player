/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.format.Formatter;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

/**
 * What the player is offered when the phone has no room for a game that is to be unpacked: the memory card
 * ({@link AgvnMemoryCard}), or each archive of a set deleted once it is unpacked ({@link AgvnUnpackSpent}).
 */
final class AgvnUnpackRoom {
    private AgvnUnpackRoom() {}

    /** False when there is nothing to offer. {@code card}: null when there is none, or the game was to go there. */
    static boolean offer(MainActivity a, AgvnUnpackException e, AgvnMemoryCard card, Runnable toCard, Runnable deleting) {
        AgvnMemoryCard.Fit fit = card != null ? card.fit(e.total, e.largest) : AgvnMemoryCard.Fit.NO_ROOM;
        if (fit == AgvnMemoryCard.Fit.YES) {
            AlertDialog.Builder dialog = new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_nc_nen_card_title)
                    .setMessage(a.getString(R.string.agvn_nc_nen_card_ask, Formatter.formatShortFileSize(a, e.bytes),
                            Formatter.formatShortFileSize(a, card.free)))
                    .setPositiveButton(R.string.agvn_nc_nen_card_yes, (d, w) -> toCard.run())
                    .setNegativeButton(R.string.agvn_cancel, null);
            if (e.fitsDeleting) dialog.setNeutralButton(R.string.agvn_nc_nen_deleting_yes, (d, w) -> askDeleting(a, e, deleting));
            dialog.show();
        } else if (e.fitsDeleting) {
            askDeleting(a, e, deleting);
        } else if (fit != AgvnMemoryCard.Fit.NO_ROOM) {
            new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_unpack_failed_title)
                    .setMessage(AgvnUnpackPassword.message(a, e) + "\n\n" + why(a, fit))
                    .setPositiveButton(R.string.agvn_close, null)
                    .show();
        } else {
            return false;
        }
        return true;
    }

    /** Why a card with room enough cannot have the game. */
    static String why(MainActivity a, AgvnMemoryCard.Fit fit) {
        return a.getString(fit == AgvnMemoryCard.Fit.OLD_ANDROID ? R.string.agvn_nc_nen_card_old_android : R.string.agvn_nc_nen_card_big_file);
    }

    /** Only with the player's yes. */
    private static void askDeleting(MainActivity a, AgvnUnpackException e, Runnable yes) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_nen_deleting_title)
                .setMessage(a.getString(R.string.agvn_nc_nen_deleting_ask, Formatter.formatShortFileSize(a, e.bytes), e.archives, e.lastArchive))
                .setPositiveButton(R.string.agvn_nc_nen_deleting_yes, (d, w) -> yes.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }
}
