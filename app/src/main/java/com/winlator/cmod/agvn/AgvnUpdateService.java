/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Notification;
import android.app.NotificationChannel;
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

/**
 * Keeps the download of an update going while the player is in another app or the screen is off, as
 * {@link AgvnUnpackService} does for an archive, which may be unpacked at the same time: a foreground service with the
 * notification "Đã tải 312 MB / 593 MB" and "Hủy", and the phone's processor kept awake. The work itself is
 * {@link AgvnUpdateDownload}'s; without the notification permission the phone just shows nothing.
 */
public final class AgvnUpdateService extends Service {
    private static final String ACTION_CANCEL = "com.winlator.cmod.agvn.UPDATE_CANCEL";
    private static final int PROGRESS_ID = 0x4A72, RESULT_ID = 0x4A73;
    /** The notification is redrawn this often at most: Android drops faster updates. */
    private static final long REDRAW_MS = 1000;
    /** A download that takes longer than this goes on only as far as the phone lets it. */
    private static final long AWAKE_MS = 3 * 60 * 60 * 1000L;

    /** The download it keeps going; null when there is none. */
    private static volatile AgvnUpdateDownload work;
    private static long drawnAt;
    /** The service once it is in the foreground: only then may it be stopped (Android ends an app that stops it earlier). */
    private static volatile AgvnUpdateService live;
    private PowerManager.WakeLock awake;

    /** The download begins (called while the app is on screen). */
    static synchronized void begin(Context context, AgvnUpdateDownload download) {
        work = download;
        drawnAt = 0;
        try {
            forget(context);
            ContextCompat.startForegroundService(context, new Intent(context, AgvnUpdateService.class));
        } catch (RuntimeException e) {
            Log.w("AGVN", "update service not started", e); // the download goes on, only less protected
        }
    }

    /** From the download's thread, often. */
    static synchronized void progress(Context context, AgvnUpdateDownload download) {
        long now = SystemClock.uptimeMillis();
        if (work != download || now - drawnAt < REDRAW_MS) return;
        drawnAt = now;
        try {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.notify(PROGRESS_ID, progressNotification(context, download));
        } catch (RuntimeException e) {
            // the phone refused the notification: nothing depends on it
        }
    }

    /** The download ended. {@code result}: what to tell a player who does not see it in the app, or null. */
    static synchronized void end(Context context, String result) {
        work = null;
        try {
            // not yet up: it stops itself when it comes up and finds no work
            if (live != null) context.stopService(new Intent(context, AgvnUpdateService.class));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.cancel(PROGRESS_ID);
            if (result == null) return;
            manager.createNotificationChannel(new NotificationChannel(AgvnUpdateJob.CHANNEL,
                    context.getString(R.string.agvn_update_channel), NotificationManager.IMPORTANCE_DEFAULT));
            manager.notify(RESULT_ID, new NotificationCompat.Builder(context, AgvnUpdateJob.CHANNEL)
                    .setSmallIcon(R.drawable.winlator_mark)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(result)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(result))
                    .setContentIntent(openApp(context))
                    .setAutoCancel(true)
                    .build());
        } catch (RuntimeException e) {
            Log.w("AGVN", "update result not shown", e);
        }
    }

    /** The app says it itself now: the notification of how the last download ended goes. */
    static void forget(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.cancel(RESULT_ID);
    }

    /** Back to the app as the player left it. */
    private static PendingIntent openApp(Context context) {
        Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open == null) open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static Notification progressNotification(Context context, AgvnUpdateDownload download) {
        PendingIntent stop = PendingIntent.getService(context, 2, new Intent(context, AgvnUpdateService.class).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder b = new NotificationCompat.Builder(context, MainActivity.NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.winlator_mark)
                .setContentTitle(context.getString(R.string.app_name))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(openApp(context))
                .addAction(0, context.getString(R.string.agvn_cancel), stop)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE);
        if (download != null) b.setContentTitle(context.getString(R.string.agvn_nc_update_getting, download.info.versionName))
                .setContentText(download.words(context)).setProgress(1000, download.permille(), false);
        return b.build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        AgvnUpdateDownload download = work;
        if (intent != null && ACTION_CANCEL.equals(intent.getAction())) {
            if (download != null) download.fetch.cancel();
            else stopSelf(); // a notification left from a download that is over
            return START_NOT_STICKY;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(MainActivity.NOTIFICATION_CHANNEL_ID,
                getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW));
        // Android wants startForeground after every startForegroundService, also when there is nothing left to do
        Notification notification = progressNotification(this, download);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(PROGRESS_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(PROGRESS_ID, notification);
        if (download == null) { // it ended before the service came up
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        live = this;
        if (awake == null) {
            PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
            awake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AGVN::Update");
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
