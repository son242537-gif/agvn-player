/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.os.Environment;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.util.Collections;

/**
 * "Gửi nhật ký" where the app's system is not in place: the first start had no way to say what had stopped it. It is
 * {@link DiagnosticsExporter}'s bundle, in Download when the app may write there and in its own folder on the shared
 * storage before "Cho phép" was tapped ("Chia sẻ" reads both), then {@link AgvnLogSend}, which asks before it sends.
 */
final class AgvnSetupLogs {
    private AgvnSetupLogs() {}

    /** {@code after} runs once the player is done (null: nothing). */
    static void send(Activity activity, Runnable after) {
        AlertDialog working = new AlertDialog.Builder(activity).setMessage(R.string.agvn_export_running).setCancelable(false).show();
        new Thread(() -> {
            File zip = null;
            String error = "";
            try {
                File own = activity.getExternalFilesDir(null);
                zip = own == null || AgvnFirstContainer.hasStorageAccess(activity)
                        ? DiagnosticsExporter.writeZip(activity) : DiagnosticsExporter.writeZip(activity, own);
            } catch (IOException | RuntimeException e) {
                Log.w("AGVN", "set-up logs not zipped", e);
                error = String.valueOf(e.getMessage());
            }
            File made = zip;
            String why = error;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                working.dismiss();
                if (made != null) {
                    AgvnLogSend.ask(activity, made, "Cài bộ chạy game", Collections.emptyList(), after);
                    return;
                }
                new AlertDialog.Builder(activity).setMessage(activity.getString(R.string.agvn_export_failed, why))
                        .setPositiveButton(android.R.string.ok, null)
                        .setOnDismissListener(d -> {
                            if (after != null) after.run();
                        }).show();
            });
        }, "AgvnSetupLogs").start();
    }
}
