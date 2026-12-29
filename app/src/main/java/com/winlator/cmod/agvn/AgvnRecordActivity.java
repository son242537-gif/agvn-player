/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.winlator.cmod.R;

/**
 * "Quay video" as the player taps it, from any game ({@link #toggle}): a see-through screen that ends a recording
 * that runs, or shows how sharp the picture is ({@link AgvnRecordSize}: 720 points until the player picks 1080, on a phone
 * that can) and "Thu tiếng của game" on or off, as the player left them (maintainer's word, 15/12/2026), with "Bắt đầu
 * quay", then asks Android for the screen capture (Android's own question, every time) and, with the sound
 * on and once only, for the leave to record sound, which the app uses for the game's own sound, never the
 * microphone. Without that leave, or with the sound off, the video has no sound. Then {@link AgvnRecordService}
 * records.
 */
public final class AgvnRecordActivity extends Activity {
    private static final int ASK_SOUND = 71, ASK_SCREEN = 72;
    static final String PREFS = "agvn_record", PREF_SOUND = "sound", PREF_SHARP = "sharp";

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
        android.widget.CheckBox sound = new android.widget.CheckBox(this);
        sound.setText(canHear ? R.string.agvn_record_sound : R.string.agvn_record_sound_old);
        sound.setEnabled(canHear);
        sound.setChecked(canHear && wantsSound());
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        android.widget.RadioButton sharp = quality(box);
        box.addView(sound);
        android.widget.ScrollView all = new android.widget.ScrollView(this); // a phone lying down is low
        all.addView(box);
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_record_title)
                .setView(all)
                .setPositiveButton(R.string.agvn_record_begin, (d, w) -> {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putBoolean(PREF_SHARP, sharp != null && sharp.isChecked()).apply();
                    begin(canHear && sound.isChecked());
                })
                .setNegativeButton(android.R.string.cancel, (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                .show();
    }

    /** The two pictures to choose from, in {@code box}, and the sharper one's button; null with one only on this phone. */
    private android.widget.RadioButton quality(android.widget.LinearLayout box) {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        int[] plain = AgvnRecordSize.of(m.widthPixels, m.heightPixels, false), sharp = AgvnRecordSize.of(m.widthPixels, m.heightPixels, true);
        if (java.util.Arrays.equals(plain, sharp) || !AgvnRecorder.takes(sharp)) return null;
        android.widget.RadioGroup group = new android.widget.RadioGroup(this);
        android.widget.RadioButton[] buttons = new android.widget.RadioButton[2];
        int[] texts = {R.string.agvn_nc_record_plain, R.string.agvn_nc_record_sharp};
        int[][] sizes = {plain, sharp};
        for (int i = 0; i < 2; i++) {
            buttons[i] = new android.widget.RadioButton(this);
            buttons[i].setId(i + 1);
            buttons[i].setText(getString(texts[i], AgvnRecordSize.minuteMb(sizes[i])));
            group.addView(buttons[i]);
        }
        group.check(wantsSharp() ? 2 : 1);
        box.addView(group);
        return buttons[1];
    }

    private boolean wantsSharp() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_SHARP, false);
    }

    private boolean wantsSound() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_SOUND, true);
    }

    private void begin(boolean withSound) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(PREF_SOUND, withSound).apply();
        }
        if (withSound && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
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
            // the whole screen, at once: Android 14 offers "one app" first, and then a list of apps with this one far down
            startActivityForResult(Build.VERSION.SDK_INT >= 34
                    ? m.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
                    : m.createScreenCaptureIntent(), ASK_SCREEN);
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.agvn_record_failed, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == ASK_SCREEN && result == RESULT_OK && data != null) {
            boolean wanted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && wantsSound();
            boolean sound = wanted
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
            Intent start = new Intent(this, AgvnRecordService.class).setAction(AgvnRecordService.START)
                    .putExtra(AgvnRecordService.EXTRA_CODE, result).putExtra(AgvnRecordService.EXTRA_DATA, data)
                    .putExtra(AgvnRecordService.EXTRA_SOUND, sound).putExtra(AgvnRecordService.EXTRA_MUTED, !wanted)
                    .putExtra(AgvnRecordService.EXTRA_SHARP, wantsSharp());
            try {
                ContextCompat.startForegroundService(this, start);
            } catch (RuntimeException e) {
                Toast.makeText(this, R.string.agvn_record_failed, Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
