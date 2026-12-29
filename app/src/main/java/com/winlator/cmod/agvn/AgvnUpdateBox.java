/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

/**
 * The dialog of the update's download ({@link AgvnUpdateDownload}): how many MB of how many, and the ways to leave it
 * alone ("Tải ở nền"), to end it, and to let it use mobile data when Wi-Fi was lost. The download does not need it: it
 * goes on when the dialog's screen is gone. All of it on the main thread.
 */
final class AgvnUpdateBox {
    private static AlertDialog dialog;
    private static Activity on;

    private AgvnUpdateBox() {}

    static void show(Activity activity) {
        AgvnUpdateDownload run = AgvnUpdateDownload.running();
        if (run == null || activity.isFinishing() || activity.isDestroyed()) return;
        dismiss();
        run.hidden = false;
        int pad = Math.round(20 * activity.getResources().getDisplayMetrics().density);
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(pad, pad / 2, pad, 0);
        ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        TextView words = new TextView(activity), note = new TextView(activity);
        words.setPadding(0, pad / 2, 0, pad / 2);
        note.setText(R.string.agvn_nc_update_note);
        view.addView(bar);
        view.addView(words);
        view.addView(note);
        AlertDialog box = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_nc_update_getting, run.info.versionName))
                .setView(view)
                .setPositiveButton(R.string.agvn_nc_update_hide, (d, w) -> hide(activity))
                .setNeutralButton(R.string.agvn_nc_update_use_mobile, null)
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> run.fetch.cancel())
                .setCancelable(false)
                .show();
        Button mobile = box.getButton(AlertDialog.BUTTON_NEUTRAL);
        mobile.setOnClickListener(v -> run.mobileAgreed = true); // set here, it leaves the dialog open
        dialog = box;
        on = activity;
        new Runnable() {
            @Override
            public void run() {
                if (!box.isShowing() || activity.isDestroyed()) return;
                bar.setProgress(run.permille());
                words.setText(run.words(activity));
                mobile.setText(AgvnUpdateDownload.onMobile(activity) ? R.string.agvn_nc_update_use_mobile : R.string.agvn_part_download);
                mobile.setVisibility(run.waitsForWifi() ? View.VISIBLE : View.GONE);
                bar.postDelayed(this, 500);
            }
        }.run();
    }

    /** The download goes on out of sight; the player is told so. */
    static void hide(Activity activity) {
        AgvnUpdateDownload run = AgvnUpdateDownload.running();
        dismiss();
        if (run == null) return;
        run.hidden = true;
        Toast.makeText(activity, R.string.agvn_nc_update_hidden, Toast.LENGTH_LONG).show();
    }

    /** The player sees it on this screen, or will when the screen is back. */
    static boolean isOn(Activity activity) {
        return activity != null && on == activity && dialog != null && dialog.isShowing();
    }

    static void dismiss() {
        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
        } catch (RuntimeException e) {
            // its screen is gone already
        }
        dialog = null;
        on = null;
    }
}
