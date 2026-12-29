/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.services.NotificationService;

/**
 * Keeps the process of a running game at foreground-service level while the player is in another app, with the
 * notification "Đang chạy <game>". Without it HyperOS killed Lo Se Sb in Wine (SIGKILL, importance 300) as the player
 * switched to the file manager during its 10-minute start: the service was only started from the library, and only
 * with the notification permission. A foreground service keeps only the process that hosts it, so the Ren'Py process
 * (":renpy") has its own, {@link Renpy}, and so have the RGSS process, {@link Rgss}, and the Godot one, {@link Godot}.
 */
public final class AgvnKeepAlive {
    public static final String EXTRA_GAME = "agvn_game";

    /** The same service in the Ren'Py process, with a notification of its own. */
    public static final class Renpy extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 1;
        }
    }

    /** The same service in the Ren'Py 7 process (":renpy7"). */
    public static final class Renpy7 extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 4;
        }
    }

    /** The same service in the RPG Maker XP/VX/VX Ace process (":rgss"). */
    public static final class Rgss extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 2;
        }
    }

    /** The same service in the RPG Maker 2000/2003 process (":easyrpg"). */
    public static final class EasyRpg extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 5;
        }
    }

    /** The same service in the KiriKiri process (":krkr2"). */
    public static final class Krkr2 extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 6;
        }

        /**
         * "Quay video" on the notification: the engine draws its own menu, which the app cannot add a row to, and
         * has no "Chạy nhẹ" menu yet (maintainer's word, 15/12/2026: KiriKiri games record too).
         */
        @Override
        protected void agvnActions(androidx.core.app.NotificationCompat.Builder builder) {
            android.content.Intent record = new android.content.Intent(this, AgvnRecordActivity.class)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            builder.addAction(0, getString(com.winlator.cmod.R.string.agvn_record_toggle),
                    android.app.PendingIntent.getActivity(this, 7311, record,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE));
        }
    }

    /** The same service in the NScripter process (":onscripter"); 7 is Ren'Py 8.6's (src/renpy86). */
    public static final class Ons extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 8;
        }
    }

    /** The same service in the Godot process (":godot"). */
    public static final class Godot extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 3;
        }
    }

    /** The same service in the process of Godot 4.8 (":godot48"). */
    public static final class Godot48 extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 9;
        }
    }

    private AgvnKeepAlive() {}

    /** A game starts in this process (Wine, HTML). */
    public static void start(Context context, String game) {
        start(context, NotificationService.class, game);
    }

    /**
     * The game of this process has ended and the library is back: no service, so Android may let the idle app rest.
     * The library used to keep it, with "AGVN Player đang chạy", for as long as the app was open (09/10/2026).
     */
    static void stop(Context context) {
        try {
            context.stopService(new Intent(context, NotificationService.class));
        } catch (RuntimeException e) {
            Log.w("AGVN", "keep-alive service not stopped", e);
        }
    }

    /** A Ren'Py game starts in the Ren'Py process. */
    static void startRenpy(Context context, String game) {
        start(context, Renpy.class, game);
    }

    /** A Ren'Py 6/7 game starts in the Ren'Py 7 process. */
    static void startRenpy7(Context context, String game) {
        start(context, Renpy7.class, game);
    }

    /** An RPG Maker XP/VX/VX Ace game starts in the RGSS process. */
    static void startRgss(Context context, String game) {
        start(context, Rgss.class, game);
    }

    /** A KiriKiri game starts in the KiriKiri process. */
    static void startKrkr2(Context context, String game) {
        start(context, Krkr2.class, game);
    }

    /** An RPG Maker 2000/2003 game starts in the EasyRPG process. */
    static void startEasyRpg(Context context, String game) {
        start(context, EasyRpg.class, game);
    }

    /** A Godot game starts in the Godot process, or in the one of Godot 4.8. */
    static void startGodot(Context context, String game, boolean godot48) {
        start(context, godot48 ? Godot48.class : Godot.class, game);
    }

    static void start(Context context, Class<?> service, String game) {
        try {
            Intent intent = new Intent(context, service);
            if (game != null && !game.isEmpty()) intent.putExtra(EXTRA_GAME, game);
            ContextCompat.startForegroundService(context, intent);
        } catch (RuntimeException e) {
            Log.w("AGVN", "keep-alive service not started", e); // the game runs anyway, only less protected
        }
    }
}
