/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;

/**
 * A game that cannot be added as it is, or a wrong agvn-profile.json. The message says exactly what is wrong, for the
 * log; the player, who can do nothing about "surfaceFormat", reads {@link #say}: what to do, in the phone's language.
 */
public class AgvnProfileException extends Exception {
    /** The sentence for the player, and the name in it. */
    final int words;
    final String name;

    /** Something in the profile itself: the game's files are fine. */
    public AgvnProfileException(String message) {
        this(message, R.string.agvn_nc_add_bad_profile, AgvnProfile.FILE_NAME);
    }

    AgvnProfileException(String message, int words, String name) {
        super(message);
        this.words = words;
        this.name = name;
    }

    String say(Context ctx) {
        return ctx.getString(words, name);
    }
}
