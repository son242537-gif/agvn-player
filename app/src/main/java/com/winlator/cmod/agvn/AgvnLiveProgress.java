/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Notification;
import android.content.Context;
import android.os.Build;
import android.util.Log;

/**
 * The progress notification of {@link AgvnUnpackService} as a "Live Update" of Android 16: on the lock screen too, and
 * as a chip with the percent in the status bar. Android asks for its ProgressStyle, the wish in the extras and the
 * permission POST_PROMOTED_NOTIFICATIONS; the phone and the player may still say no, and the notification is then the
 * usual one. Android 16's classes are called by name: the app is compiled against Android 15.
 */
final class AgvnLiveProgress {
    /** Notification.EXTRA_REQUEST_PROMOTED_ONGOING */
    private static final String EXTRA_LIVE = "android.requestPromotedOngoing";
    private static final int ANDROID_16 = 36;

    private AgvnLiveProgress() {}

    /** {@code plain} as a Live Update; {@code plain} itself where the phone has none. */
    static Notification of(Context context, Notification plain, int permille) {
        if (Build.VERSION.SDK_INT < ANDROID_16) return plain;
        try {
            Class<?> type = Class.forName("android.app.Notification$ProgressStyle");
            Notification.Style style = (Notification.Style) type.getConstructor().newInstance();
            type.getMethod("setProgress", int.class).invoke(style, percent(permille)); // of 100 when it is not cut in parts
            type.getMethod("setProgressIndeterminate", boolean.class).invoke(style, permille <= 0);
            Notification.Builder live = Notification.Builder.recoverBuilder(context, plain).setStyle(style);
            live.getExtras().putBoolean(EXTRA_LIVE, true);
            Notification.Builder.class.getMethod("setShortCriticalText", String.class).invoke(live, chip(permille));
            return live.build();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Log.w("AGVN", "no live update", e);
            return plain;
        }
    }

    private static int percent(int permille) {
        return Math.max(0, Math.min(100, permille / 10));
    }

    /** Beside the app's mark in the status bar: "42%"; null while there is no percent yet, or for work without one. */
    static String chip(int permille) {
        return permille <= 0 ? null : percent(permille) + "%";
    }
}
