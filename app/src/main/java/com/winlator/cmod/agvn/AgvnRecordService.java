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
import android.media.MediaScannerConnection;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.winlator.cmod.R;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * "Quay video" while it records (maintainer's word, 15/12/2026): holds Android's screen capture, which the player
 * allowed a moment before ({@link AgvnRecordActivity}), in a process of its own so that every way of running a game
 * can ask for it, and shows "Đang quay video" with "Dừng quay". The video stays on the phone
 * (Movies/AGVN-Player): the app sends it nowhere.
 */
public final class AgvnRecordService extends Service {
    static final String START = "com.agvn.player.RECORD_START", STOP = "com.agvn.player.RECORD_STOP";
    static final String EXTRA_CODE = "code", EXTRA_DATA = "data", EXTRA_SOUND = "sound", EXTRA_MUTED = "muted";
    static final String EXTRA_SHARP = "sharp";
    static final String FOLDER = "AGVN-Player";
    private static final String CHANNEL = "agvn_record";
    private static final int ID = 7310;
    /** True while a recording runs, in this process ({@link AgvnRecordActivity} is in it too). */
    static volatile boolean recording;
    private AgvnRecorder recorder;
    private MediaProjection projection;
    private File file;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (START.equals(action) && recorder == null) start(intent);
        else if (STOP.equals(action) || recorder == null) finish(true);
        return START_NOT_STICKY;
    }

    private void start(Intent intent) {
        try {
            foreground();
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            Intent data = intent.getParcelableExtra(EXTRA_DATA);
            projection = manager.getMediaProjection(intent.getIntExtra(EXTRA_CODE, 0), data);
            if (projection == null) throw new IllegalStateException("no screen capture");
            projection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() { // the player ended it from Android's own chip, or the screen locked
                    new Handler(Looper.getMainLooper()).post(() -> finish(true));
                }
            }, new Handler(Looper.getMainLooper()));
            DisplayMetrics m = new DisplayMetrics();
            ((WindowManager) getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m);
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), FOLDER);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("no folder " + dir);
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
            file = new File(dir, AgvnRecordSize.fileName(stamp));
            boolean sound = intent.getBooleanExtra(EXTRA_SOUND, false);
            recorder = new AgvnRecorder(projection, file.getPath(), m.widthPixels, m.heightPixels, m.densityDpi,
                    intent.getBooleanExtra(EXTRA_SHARP, false), sound);
            recording = true;
            boolean muted = intent.getBooleanExtra(EXTRA_MUTED, false); // the player's own choice, or an old Android
            toast(getString(recorder.hasSound() ? R.string.agvn_record_started
                    : muted ? R.string.agvn_record_started_muted : R.string.agvn_record_started_silent));
        } catch (Exception e) {
            Log.w("AGVN", "recording did not start", e);
            toast(getString(R.string.agvn_record_failed));
            finish(false);
        }
    }

    private void foreground() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.agvn_record_notif),
                    NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent stop = PendingIntent.getService(this, 0, new Intent(this, AgvnRecordService.class).setAction(STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.winlator_mark)
                .setContentTitle(getString(R.string.agvn_record_notif)).setOngoing(true)
                .addAction(0, getString(R.string.agvn_record_stop), stop).setContentIntent(stop).build();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(ID, n);
        }
    }

    /** Ends the recording, if one runs, and the service. {@code tell}: say where the video is. */
    private void finish(boolean tell) {
        AgvnRecorder r = recorder;
        recorder = null;
        recording = false;
        if (r != null) {
            boolean whole = r.stop();
            if (whole && file != null) {
                MediaScannerConnection.scanFile(this, new String[]{file.getPath()}, new String[]{"video/mp4"}, null);
                if (tell) toast(getString(R.string.agvn_record_saved, "Movies/" + FOLDER + "/" + file.getName()));
            } else {
                if (file != null && file.length() == 0) file.delete();
                if (tell) toast(getString(R.string.agvn_record_failed));
            }
        } else if (projection != null) {
            try {
                projection.stop();
            } catch (RuntimeException ignored) {
            }
        }
        projection = null;
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (recorder != null) finish(false);
        super.onDestroy();
    }

    private void toast(String text) {
        new Handler(Looper.getMainLooper())
                .post(() -> Toast.makeText(getApplicationContext(), text, Toast.LENGTH_LONG).show());
    }
}
