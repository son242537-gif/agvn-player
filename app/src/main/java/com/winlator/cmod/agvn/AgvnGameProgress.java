/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

/**
 * The box that shows "Tải game từ đường dẫn" at work in the library: how much is there, how fast it comes and how
 * long is left, then the check of what arrived. "Ẩn" sends the box away and the download goes on behind its
 * notification; "Dừng" ends it, and the part that is there stays to go on with. What the download came to is not
 * this box's to say: {@link AgvnGameDownload} closes it and shows that.
 */
final class AgvnGameProgress {
    private static final long TICK_MS = 500;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static AlertDialog shown;
    private static MainActivity owner;

    private AgvnGameProgress() {}

    static void show(MainActivity a, AgvnGameJob job) {
        if (job == null || a.isFinishing() || a.isDestroyed()) return;
        if (shown != null && shown.isShowing() && owner == a) return;
        dismiss();
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(job.file.getName());
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(b.getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        ProgressBar bar = new ProgressBar(b.getContext(), null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        TextView text = new TextView(b.getContext());
        text.setPadding(0, pad / 2, 0, 0);
        box.addView(bar);
        box.addView(text);
        AlertDialog dialog = b.setView(box)
                .setPositiveButton(R.string.agvn_link_hide, (d, w) -> job.hidden = true)
                .setNegativeButton(R.string.agvn_link_stop, (d, w) -> job.cancel.set(true))
                .setOnCancelListener(d -> job.hidden = true)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
        shown = dialog;
        owner = a;
        long[] last = {job.have, SystemClock.uptimeMillis()};
        double[] speed = {0};
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                if (shown != dialog || !dialog.isShowing()) return;
                if (a.isFinishing() || a.isDestroyed() || job.over()) {
                    dismiss();
                    return;
                }
                long size = Math.max(1, job.info.size), now = SystemClock.uptimeMillis();
                if (job.stage == AgvnGameJob.Stage.CHECKING) {
                    bar.setProgress((int) (job.checked * 1000 / size));
                    text.setText(a.getString(R.string.agvn_link_checking, (int) (job.checked * 100 / size)));
                } else {
                    long have = job.have;
                    if (now > last[1]) speed[0] = smooth(speed[0], (have - last[0]) * 1000.0 / (now - last[1]));
                    last[0] = have;
                    last[1] = now;
                    bar.setProgress((int) (have * 1000 / size));
                    text.setText(line(a, have, size, speed[0]));
                }
                MAIN.postDelayed(this, TICK_MS);
            }
        });
    }

    /** The speed shown: mostly the one before, so that it does not jump with every tick. */
    static double smooth(double before, double now) {
        if (now < 0) return before;
        return before <= 0 ? now : before * 0.85 + now * 0.15;
    }

    private static String line(MainActivity a, long have, long size, double speed) {
        String done = a.getString(R.string.agvn_link_progress, AgvnGameLinkDialog.size(a, have),
                AgvnGameLinkDialog.size(a, size), (int) (have * 100 / size));
        if (speed < 1024) return done;
        return done + "\n" + a.getString(R.string.agvn_link_speed, AgvnGameLinkDialog.size(a, (long) speed),
                AgvnGameLinkDialog.duration(a, (long) ((size - have) / speed)));
    }

    static void dismiss() {
        AlertDialog dialog = shown;
        shown = null;
        owner = null;
        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
        } catch (RuntimeException e) {
            // its screen is gone already
        }
    }
}
