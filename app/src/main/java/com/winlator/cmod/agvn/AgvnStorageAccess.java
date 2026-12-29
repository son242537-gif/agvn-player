/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

/**
 * Asks for the player's files. Android 11 has a page for it, "Truy cập mọi tệp", which some phones do not have, do not open
 * or do not let a player turn on (a work or child profile, a maker's own Android), and then no game could be added. The app
 * aims at Android 9, so the ordinary storage permission opens the same folders on every Android: it is asked for where the
 * page cannot be opened and when the player comes back from it without the access.
 */
public final class AgvnStorageAccess {
    /** Of the page, whose end the activity hands to {@link #returned}, and of the question. */
    public static final int REQUEST = 934;
    /** The question was answered before: Android may then no longer show it. */
    private static final String ASKED = "agvn_storage_asked";
    /** The player tapped a button that allows it, so the page was opened, or tried. */
    private static final String TAPPED = "agvn_storage_tapped";
    private static final String[] ORDINARY = {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};

    enum Step {
        /** Android 11's page. */
        ALL_FILES,
        /** Android's question. */
        QUESTION,
        /** The app's page in the phone's settings, once Android shows no question any more. */
        APP_PAGE
    }

    private AgvnStorageAccess() {}

    /** True when the app may read and write the player's folders, by either permission. */
    public static boolean allowed(Context ctx) {
        return AgvnFirstContainer.hasStorageAccess(ctx) || granted(ctx) && !AgvnGameImporter.storageBlocked();
    }

    /**
     * True when the library asks for Android 11's page by itself: not again from a player who was sent there, came back
     * without it and plays with the ordinary permission. That is all his phone gives, or all he wants to give.
     */
    public static boolean offerPage(Context ctx) {
        return offerPage(AgvnFirstContainer.hasStorageAccess(ctx), allowed(ctx),
                PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean(TAPPED, false));
    }

    static boolean offerPage(boolean allFiles, boolean allowed, boolean tapped) {
        return !allFiles && !(allowed && tapped);
    }

    /** Android's question was asked: the page is missing here, or the player came back from it without the access. */
    static boolean questioned(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean(ASKED, false);
    }

    private static boolean granted(Context ctx) {
        for (String each : ORDINARY)
            if (ContextCompat.checkSelfPermission(ctx, each) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    /** What comes next: {@code page} is there to be tried, {@code asked} before, and Android would {@code explain} the question. */
    static Step step(int sdk, boolean page, boolean asked, boolean explain) {
        if (sdk >= Build.VERSION_CODES.R && page) return Step.ALL_FILES;
        return asked && !explain ? Step.APP_PAGE : Step.QUESTION;
    }

    /** For a button that allows it. */
    public static void ask(Activity a) {
        PreferenceManager.getDefaultSharedPreferences(a).edit().putBoolean(TAPPED, true).apply();
        go(a, true);
    }

    /** From onActivityResult: back from the page without the access. */
    public static void returned(Activity a, int request) {
        if (request == REQUEST && !allowed(a)) go(a, false);
    }

    private static void go(Activity a, boolean page) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        Uri app = Uri.parse("package:" + a.getPackageName());
        switch (step(Build.VERSION.SDK_INT, page, prefs.getBoolean(ASKED, false),
                ActivityCompat.shouldShowRequestPermissionRationale(a, ORDINARY[1]))) {
            case ALL_FILES:
                if (!open(a, new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, app), REQUEST)
                        && !open(a, new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION), REQUEST)) go(a, false);
                break;
            case QUESTION:
                prefs.edit().putBoolean(ASKED, true).apply();
                ActivityCompat.requestPermissions(a, ORDINARY, REQUEST);
                break;
            default:
                open(a, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app), -1); // -1: nothing follows it
        }
    }

    private static boolean open(Activity a, Intent page, int request) {
        try {
            a.startActivityForResult(page, request);
            return true;
        } catch (RuntimeException e) { // no such page, or not for apps
            Log.w("AGVN", "not opened: " + page.getAction(), e);
            return false;
        }
    }
}
