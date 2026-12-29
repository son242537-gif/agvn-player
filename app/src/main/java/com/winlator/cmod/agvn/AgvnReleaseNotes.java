/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * "Bản này có gì mới" in "Cập nhật ứng dụng": what the installed version changed, for a player who tapped the offer's
 * notes away, or who installed the APK by hand and never saw them. The notes are in the APK (app/agvn-notes.gradle),
 * so they need no network and are always this version's.
 */
final class AgvnReleaseNotes {
    private static final String FOLDER = "agvn/notes/";

    /** Reads one of the files, by its name in the assets. */
    interface Files {
        InputStream open(String name) throws IOException;
    }

    private AgvnReleaseNotes() {}

    static void show(Activity activity) {
        String language = AgvnLanguage.textLanguage(activity);
        new Thread(() -> {
            String notes = read(activity.getAssets()::open, language);
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                new AlertDialog.Builder(activity)
                        .setTitle(activity.getString(R.string.agvn_nc_update_notes_title, AgvnUpdater.installedName(activity)))
                        .setMessage(notes.isEmpty() ? activity.getString(R.string.agvn_nc_update_notes_none) : notes)
                        .setPositiveButton(R.string.agvn_close, null)
                        .show();
            });
        }, "AgvnReleaseNotes").start();
    }

    /** The notes in {@code language}, else in English, else in Vietnamese, as the offer has them; "" when there are none. */
    static String read(Files files, String language) {
        for (String each : new String[]{language, "en", AgvnLanguage.VIETNAMESE}) {
            // the Vietnamese are the source: a player of theirs is never shown another language
            if (AgvnLanguage.VIETNAMESE.equals(language) && !each.equals(language)) continue;
            try (InputStream in = files.open(FOLDER + each + ".txt")) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) != -1; ) out.write(buf, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8).trim();
            } catch (IOException e) {
                // not written in this one
            }
        }
        return "";
    }
}
