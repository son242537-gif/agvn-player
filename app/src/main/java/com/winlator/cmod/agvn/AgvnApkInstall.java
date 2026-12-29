/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Environment;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Installs the Android version of a game that comes in parts ({@link AgvnApkSet}): all of them in one install session
 * of Android, which asks the player and says how it went ({@link AgvnUpdateStatusActivity}). The game becomes an app of
 * its own; it is not added to the library.
 */
final class AgvnApkInstall {
    private static final String TAG = "AGVN";
    /** What Android keeps free for itself: with less than this over the game, it is the room that was short. */
    private static final long SPARE = 500L << 20;

    private AgvnApkInstall() {}

    /** A package the player picked where archives are picked: nothing of it is unpacked, it is installed as it is. */
    static void offer(MainActivity a, File file) {
        new Thread(() -> {
            AgvnApkSet read = null;
            try {
                read = AgvnApkSet.ofPackage(file);
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "package not read: " + file, e);
            }
            AgvnApkSet set = read;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                AlertDialog.Builder dialog = new AlertDialog.Builder(a).setTitle(R.string.agvn_unpacked_apk_title)
                        .setNegativeButton(R.string.agvn_close, null);
                if (set == null) dialog.setMessage(R.string.agvn_nc_nen_apk_unread);
                else dialog.setMessage(a.getString(R.string.agvn_nc_nen_apk_ask, file.getName()) + data(a, set))
                        .setPositiveButton(R.string.agvn_nc_nen_apk_install, (d, w) -> start(a, set, file.getName()));
                dialog.show();
            });
        }, "AgvnApkSet").start();
    }

    /** What to add for a game with data the app cannot put in its place; "" for others. */
    static String data(Context ctx, AgvnApkSet set) {
        return set.data ? "\n\n" + ctx.getString(R.string.agvn_nc_nen_apk_data) : "";
    }

    /** {@code name}: how the messages call the game. */
    static void start(MainActivity a, AgvnApkSet set, String name) {
        Context app = a.getApplicationContext();
        String[] error = {null};
        AgvnFileWork.<Integer>start(a, a.getString(R.string.agvn_nc_nen_apk_title, name), R.string.agvn_nc_nen_apk_progress, name, listener -> {
            try {
                return write(app, set, listener);
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "install session not written: " + set.source, e);
                boolean room = Environment.getDataDirectory().getUsableSpace() > set.bytes() + SPARE;
                error[0] = app.getString(room ? R.string.agvn_ui_agvn2_install_invalid : R.string.agvn_ui_agvn2_install_storage);
                return -1;
            }
        }, id -> app.getString(id < 0 ? R.string.agvn_nc_nen_apk_failed : R.string.agvn_nc_nen_apk_ready, name, error[0]), id -> {
            if (id == null) return; // "Hủy"
            if (id < 0) {
                new AlertDialog.Builder(a)
                        .setMessage(a.getString(R.string.agvn_nc_nen_apk_failed, name, error[0]))
                        .setPositiveButton(R.string.agvn_close, null)
                        .show();
            } else if (a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                commit(app, id, name);
            } else { // Android opens no question of its own over another app: asked once the player is back
                new AlertDialog.Builder(a)
                        .setMessage(a.getString(R.string.agvn_nc_nen_apk_ready, name))
                        .setPositiveButton(R.string.agvn_nc_nen_apk_install, (d, w) -> commit(app, id, name))
                        .setNegativeButton(R.string.agvn_cancel, (d, w) -> abandon(app, id))
                        .setOnCancelListener(d -> abandon(app, id))
                        .show();
            }
        });
    }

    /** A new session with every part in it, not committed yet; null when the player cancelled. */
    private static Integer write(Context context, AgvnApkSet set, AgvnUnpack.Listener listener) throws IOException {
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        for (PackageInstaller.SessionInfo old : installer.getMySessions()) // of a game whose question never came: room
            if (old.getAppPackageName() == null) abandon(context, old.getSessionId()); // an update of the app has its name
        long total = set.bytes(), done = 0;
        params.setSize(total);
        if (Build.VERSION.SDK_INT >= 31)
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
        int id = installer.createSession(params);
        boolean whole = false;
        try (PackageInstaller.Session session = installer.openSession(id); AgvnApkSet.Reader reader = set.open()) {
            byte[] buf = new byte[1 << 18];
            for (int i = 0; i < set.parts.size(); i++) {
                AgvnApkSet.Part part = set.parts.get(i);
                // named by its number: Android reads in the APK itself which part it is
                try (InputStream in = reader.read(part); OutputStream out = session.openWrite(i + ".apk", 0, part.size > 0 ? part.size : -1)) {
                    for (int n; (n = in.read(buf)) != -1; ) {
                        if (listener.cancelled()) return null;
                        out.write(buf, 0, n);
                        done += n;
                        listener.onProgress(done, total, part.name);
                    }
                    session.fsync(out);
                }
            }
            whole = true;
            return id;
        } finally {
            if (!whole) abandon(context, id);
        }
    }

    private static void commit(Context context, int id, String name) {
        try (PackageInstaller.Session session = context.getPackageManager().getPackageInstaller().openSession(id)) {
            session.commit(AgvnUpdateStatusActivity.sender(context, id, name));
        } catch (IOException | RuntimeException e) { // Android has let go of it since
            Log.w(TAG, "install session not committed", e);
        }
    }

    private static void abandon(Context context, int id) {
        try {
            context.getPackageManager().getPackageInstaller().abandonSession(id);
        } catch (RuntimeException e) {
            Log.w(TAG, "install session not abandoned", e);
        }
    }
}
