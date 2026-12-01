/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;

/**
 * A game that starts while the phone's media volume is at zero plays in silence, and the player takes it for a game
 * with broken sound (seen in GVNVH18 Player, 01/12/2026: docs/agvn/hoc-tu-app-khac.md, A9). One line says so as the
 * game starts, Windows or "Chạy nhẹ". A player who keeps the phone silent on purpose is told once a day at most: the
 * time is kept in preferences, since each "Chạy nhẹ" engine runs in a process of its own.
 */
public final class AgvnVolumeHint {
    private static final String TAG = "AGVN", PREFS = "agvn_hints", TOLD = "volumeMutedToldMs";
    static final long AGAIN_MS = 24 * 3600_000L;

    private AgvnVolumeHint() {}

    /** As a game starts, from any thread. Never throws. */
    public static void show(Activity a) {
        try {
            AudioManager audio = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
            if (audio == null) return;
            boolean silent = audio.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0
                    || audio.isStreamMute(AudioManager.STREAM_MUSIC);
            SharedPreferences prefs = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            if (!due(silent, now, prefs.getLong(TOLD, 0))) return;
            prefs.edit().putLong(TOLD, now).apply();
            a.runOnUiThread(() -> {
                if (!a.isFinishing() && !a.isDestroyed()) {
                    Toast.makeText(a, R.string.agvn_volume_muted, Toast.LENGTH_LONG).show();
                }
            });
        } catch (RuntimeException e) {
            Log.w(TAG, "volume not read", e);
        }
    }

    /** True when the phone is silent and the player was not told in the last day ({@code toldMs}: 0 = never). */
    static boolean due(boolean silent, long nowMs, long toldMs) {
        return silent && (toldMs <= 0 || nowMs - toldMs >= AGAIN_MS || nowMs < toldMs);
    }
}
