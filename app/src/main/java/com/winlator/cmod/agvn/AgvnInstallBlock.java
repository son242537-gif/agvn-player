/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.pm.PackageInstaller;

import com.winlator.cmod.R;

/**
 * Who kept Android from installing an update, from what it tells {@link AgvnUpdateStatusActivity}. STATUS_FAILURE_ABORTED
 * alone does not say it: Android sends it for the player's own "no", and also when Play Protect refuses and when Google's
 * check of the app's developer does. The phone's installer tells the app nothing at all ({@link AgvnUpdateRetry}).
 */
enum AgvnInstallBlock {
    /** Installed, or the player said no: nothing to tell. */
    NONE(0, false),
    /** Google's check of the developer had no network or gave no answer. */
    NOT_CHECKED(R.string.agvn_nc_install_not_checked, false),
    /** Google does not know the developer. */
    DEVELOPER(R.string.agvn_nc_install_developer, true),
    /** Play Protect, or another scanner of the phone. */
    SCANNER(R.string.agvn_nc_install_scanner, true),
    /** A setting of the phone, or a rule of whoever manages it. */
    PHONE(0, true),
    /** None of these: no room, a wrong file... */
    OTHER(0, false);

    /** Android 16 QPR2 on: why the check of the developer stopped the install, with STATUS_FAILURE_ABORTED. */
    static final String EXTRA_DEVELOPER = "android.content.pm.extra.DEVELOPER_VERIFICATION_FAILURE_REASON";
    private static final int DEVELOPER_BLOCKED = 2; // DEVELOPER_VERIFICATION_FAILED_REASON_: 0 unknown, 1 no network

    /** The player's words, or 0: those of AgvnSessionInstall. */
    final int words;
    /** Whether the guide's page about blocked installs says how to go on. */
    final boolean guide;

    AgvnInstallBlock(int words, boolean guide) {
        this.words = words;
        this.guide = guide;
    }

    /** From Android's {@code status} and {@code message}, and {@link #EXTRA_DEVELOPER} ({@code developer}, -1 without). */
    static AgvnInstallBlock of(int status, int developer, String message) {
        if (status == PackageInstaller.STATUS_SUCCESS) return NONE;
        if (status == PackageInstaller.STATUS_FAILURE_BLOCKED) return PHONE;
        if (status != PackageInstaller.STATUS_FAILURE_ABORTED) return OTHER;
        if (developer >= 0) return developer == DEVELOPER_BLOCKED ? DEVELOPER : NOT_CHECKED;
        // INSTALL_FAILED_VERIFICATION_FAILURE and _TIMEOUT; the player's no is INSTALL_FAILED_ABORTED
        return message != null && message.startsWith("INSTALL_FAILED_VERIFICATION") ? SCANNER : NONE;
    }
}
