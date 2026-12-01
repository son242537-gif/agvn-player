/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Keeps "Tải game từ đường dẫn" downloading while the player is in another app or a game: a foreground service with
 * the notification "Đang tải <tệp> · 42%" and "Dừng", and the phone's processor kept awake. The work itself is
 * {@link AgvnGameDownload}'s thread; this only tells Android the app is busy, as {@link AgvnUnpackService} does for
 * unpacking. Without the notification permission the service runs all the same.
 */
public final class AgvnGameDownloadService extends Service {
    private static final String ACTION_STOP = "com.winlator.cmod.agvn.DOWNLOAD_STOP";
    private static final String EXTRA_NAME = "agvn_file";
    private static final int PROGRESS_ID = 0x4A72, RESULT_ID = 0x4A73;
    private static final long REDRAW_MS = 1000;
    /** A game at the slowest speed the host allows takes hours; past this the processor is let go. */
    private static final long AWAKE_MS = 12 * 60 * 60 * 1000L;

    /** The running download's "Dừng"; null while nothing downloads. */
    private static volatile AtomicBoolean cancel;
    private static volatile String fileName = "";
    private static long drawnAt;
    /** The service once it is in the foreground: only then may it be stopped. */
    private static volatile AgvnGameDownloadService live;
    private PowerManager.WakeLock awake;

    static synchronized void begin(Context context, String name, AtomicBoolean cancelFlag) {
        cancel = cancelFlag;
        fileName = name;
        drawnAt = 0;
        try {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.cancel(RESULT_ID);
            ContextCompat.startForegroundService(context,
                    new Intent(context, AgvnGameDownloadService.class).putExtra(EXTRA_NAME, name));
        } catch (RuntimeException e) {
            Log.w("AGVN", "download service not started", e); // the download goes on, only less protected
        }
    }

    /** From the downloading thread, often. */
    static synchronized void progress(Context context, int permille) {
        long now = SystemClock.uptimeMillis();
        if (cancel == null || now - drawnAt < REDRAW_MS) return;
        drawnAt = now;
        try {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.notify(PROGRESS_ID, progressNotification(context, fileName, permille));
        } catch (RuntimeException e) {
            // the phone refused the notification: nothing depends on it
        }
    }

    /** The download ended. {@code result}: what to tell a player who is not looking at the library (null: nothing). */
    static synchronized void end(Context context, String result) {
        cancel = null;
        try {
            // not yet up: it stops itself when it comes up and finds no work
            if (live != null) context.stopService(new Intent(context, AgvnGameDownloadService.class));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.cancel(PROGRESS_ID);
            if (result == null) return;
            AgvnUnpackService.channel(manager, context);
            manager.notify(RESULT_ID, new NotificationCompat.Builder(context, MainActivity.NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.winlator_mark)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(result)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(result))
                    .setContentIntent(AgvnUnpackService.openApp(context))
                    .setAutoCancel(true)
                    .build());
        } catch (RuntimeException e) {
            Log.w("AGVN", "download result not shown", e);
        }
    }

    private static Notification progressNotification(Context context, String name, int permille) {
        PendingIntent stop = PendingIntent.getService(context, 2,
                new Intent(context, AgvnGameDownloadService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(context, MainActivity.NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.winlator_mark)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.agvn_link_notif_progress, name, permille / 10))
                .setProgress(1000, permille, false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(AgvnUnpackService.openApp(context))
                .addAction(0, context.getString(R.string.agvn_link_stop), stop)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        AtomicBoolean running = cancel;
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            if (running != null) running.set(true);
            else stopSelf(); // a notification left from a download that is over
            return START_NOT_STICKY;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        AgvnUnpackService.channel(manager, this);
        String name = intent != null ? intent.getStringExtra(EXTRA_NAME) : null;
        Notification notification = progressNotification(this, name != null ? name : fileName, 0);
        // Android wants startForeground after every startForegroundService, also when there is nothing left to do
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(PROGRESS_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(PROGRESS_ID, notification);
        }
        if (running == null) { // the download ended before the service came up
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        live = this;
        if (awake == null) {
            PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
            awake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AGVN::Download");
            awake.setReferenceCounted(false);
            awake.acquire(AWAKE_MS);
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (awake != null && awake.isHeld()) awake.release();
        awake = null;
        if (live == this) live = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
