/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.winlator.cmod.R;

/**
 * "Quay video" as the player taps it, from any game ({@link #toggle}): a see-through screen that ends a recording
 * that runs, or asks Android for the screen capture (Android's own question, every time) and, once on Android 10
 * and later, for the leave to record sound, which the app uses for the game's own sound only. Without that leave
 * the video has no sound. Then {@link AgvnRecordService} records.
 */
public final class AgvnRecordActivity extends Activity {
    private static final int ASK_SOUND = 71, ASK_SCREEN = 72;

    /** From a game's sidebar or menu. */
    public static void toggle(Activity from) {
        try {
            from.startActivity(new Intent(from, AgvnRecordActivity.class));
        } catch (RuntimeException e) {
            Toast.makeText(from, R.string.agvn_record_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) return; // Android's question is still open
        if (AgvnRecordService.recording) {
            startService(new Intent(this, AgvnRecordService.class).setAction(AgvnRecordService.STOP));
            finish();
            return;
        }
        boolean canHear = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q;
        if (canHear && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, ASK_SOUND);
        } else {
            askScreen();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == ASK_SOUND) askScreen(); // refused: a video without sound
    }

    private void askScreen() {
        try {
            MediaProjectionManager m = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            startActivityForResult(m.createScreenCaptureIntent(), ASK_SCREEN);
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.agvn_record_failed, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == ASK_SCREEN && result == RESULT_OK && data != null) {
            boolean sound = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
            Intent start = new Intent(this, AgvnRecordService.class).setAction(AgvnRecordService.START)
                    .putExtra(AgvnRecordService.EXTRA_CODE, result).putExtra(AgvnRecordService.EXTRA_DATA, data)
                    .putExtra(AgvnRecordService.EXTRA_SOUND, sound);
            try {
                ContextCompat.startForegroundService(this, start);
            } catch (RuntimeException e) {
                Toast.makeText(this, R.string.agvn_record_failed, Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
