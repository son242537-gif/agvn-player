/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.util.Log;

import com.winlator.cmod.SettingsFragment;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Where Godot writes the log of a "Chạy nhẹ" run. The player's place is AGVN-Player/godot/&lt;game&gt;/godot.log. From
 * Android 11 on Godot's Java side opens a file there through MediaStore, unless the app may manage all files, and
 * MediaStore refuses a .log ("Failed to open log file for writing"): the run then left nothing for "Gửi nhật ký" and
 * for the reason of a game that did not open. Without that permission Godot writes in the app's own folder, and
 * {@link #publish} copies the log out, which the app itself may with the older permission.
 */
final class AgvnGodotLog {
    static final String NAME = "godot.log";

    private AgvnGodotLog() {}

    /** The file for --log-file. */
    static File engine(Context ctx, File gameDir) {
        boolean open = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
        return open ? shared(gameDir) : own(ctx, gameDir);
    }

    static File shared(File gameDir) {
        return new File(AgvnGodotLight.publicDir(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), gameDir), NAME);
    }

    private static File own(Context ctx, File gameDir) {
        return new File(AgvnGodotLight.publicDir(new File(ctx.getFilesDir(), "agvn"), gameDir), NAME);
    }

    /** Brings a log in the app's own folder to the player's place: as the game ends, and before a log is sent. */
    static void publish(Context ctx, File gameDir) {
        publish(own(ctx, gameDir), shared(gameDir));
    }

    /** {@code own} over {@code shared}, unless that one is a later run's (the permission was given since). */
    static void publish(File own, File shared) {
        if (!own.isFile() || own.lastModified() < shared.lastModified()) return;
        File dir = shared.getParentFile();
        if (dir != null) dir.mkdirs();
        try {
            Files.copy(own.toPath(), shared.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", "Godot's log not copied to " + shared, e);
        }
    }
}
