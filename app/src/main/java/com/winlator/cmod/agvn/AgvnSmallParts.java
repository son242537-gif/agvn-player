/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.TarCompressorUtils;

import java.io.File;
import java.io.IOException;

/**
 * Two files that were in every APK for the few players who meet them, now {@link AgvnParts}: the music of Big Picture,
 * a screen that is off by default, and what the drive C: of a new environment on Proton 9 x86_64 starts from, a Wine
 * that is a download of its own.
 */
public final class AgvnSmallParts {
    /** The room {@link AgvnParts#PREFIX_X86_64} takes once it is unpacked. */
    static final long PREFIX_BYTES = 60_984_764L;

    private AgvnSmallParts() {}

    /**
     * On the main thread: gives {@code player} Big Picture's music. False when the phone does not have it: the player
     * is asked, and {@code play} runs once it is there. After a no the music is off, and its button asks again.
     */
    public static boolean music(AppCompatActivity a, MediaPlayer player, Runnable play) throws IOException {
        AgvnParts.Part part = AgvnParts.MUSIC;
        if (AgvnParts.bundled(a, part)) {
            try (AssetFileDescriptor afd = a.getAssets().openFd(part.asset)) {
                player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            }
            return true;
        }
        if (AgvnParts.ready(a, part)) {
            player.setDataSource(AgvnParts.file(a, part).getPath());
            return true;
        }
        new Thread(() -> {
            boolean came = AgvnPartDialog.await(a, part, 0);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (!came) {
                    PreferenceManager.getDefaultSharedPreferences(a).edit().putBoolean("bg_music_enabled", false).apply();
                    ((Button) a.findViewById(R.id.disableBgMusicButton)).setText(R.string.agvn_ui_library_music_on);
                } else if (a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                    play.run();
                }
            });
        }, "agvn-music").start();
        return false;
    }

    /** Off the main thread: unpacks {@code pattern} for a new environment when it is a part, asking for it first. */
    public static boolean prefix(Context ctx, String pattern, File containerDir, OnExtractFileListener listener) {
        AgvnParts.Part part = AgvnParts.PREFIX_X86_64;
        if (!part.asset.equals(pattern)) return false;
        if (!AgvnParts.ready(ctx, part)
                && !(ctx instanceof Activity && AgvnPartDialog.await((Activity) ctx, part, PREFIX_BYTES))) return false;
        return AgvnParts.extract(ctx, part, TarCompressorUtils.Type.ZSTD, containerDir, listener);
    }
}
