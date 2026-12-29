/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.util.Log;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Long work on a game's files behind a dialog with the percent done, the file at hand and "Hủy". The player may leave
 * the app: the work goes on ({@link AgvnUnpackService}), and a notification tells its end. One at a time, together with
 * the archives ({@link AgvnUnpackDialog}).
 */
final class AgvnFileWork {
    /** The dialog is redrawn this often at most; the work reports after every block it reads. */
    private static final long REDRAW_MS = 120;

    private AgvnFileWork() {}

    /**
     * {@code title}: of the dialog; {@code notification}: a string with {@code name} and the percent. {@code work}: on
     * the working thread, null when it was cancelled. {@code told}: what the notification says of its result when the
     * player is elsewhere; {@code done}: with the result (null: cancelled), on the main thread, the screen still there.
     */
    static <T> void start(MainActivity a, String title, int notification, String name, Function<AgvnUnpack.Listener, T> work,
                          Function<T, String> told, Consumer<T> done) {
        if (AgvnUnpackService.running()) {
            Toast.makeText(a, R.string.agvn_nc_nen_busy, Toast.LENGTH_LONG).show();
            return;
        }
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        TextView percent = new TextView(a), file = new TextView(a), note = new TextView(a);
        ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setIndeterminate(true);
        file.setSingleLine(true);
        file.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        note.setText(R.string.agvn_nc_nen_keep_open);
        note.setPadding(0, pad / 2, 0, 0);
        box.addView(percent);
        box.addView(bar);
        box.addView(file);
        box.addView(note);

        AtomicBoolean cancel = new AtomicBoolean();
        AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(box)
                .setCancelable(false)
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> cancel.set(true))
                .create();
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Context app = a.getApplicationContext();
        AgvnUnpackService.begin(app, notification, name, cancel);
        AgvnUnpack.Listener listener = new AgvnUnpack.Listener() {
            long drawn;

            @Override
            public void onProgress(long doneBytes, long totalBytes, String at) {
                long now = SystemClock.uptimeMillis();
                if (now - drawn < REDRAW_MS && doneBytes < totalBytes) return;
                drawn = now;
                int permille = totalBytes > 0 ? (int) (doneBytes * 1000 / totalBytes) : 1000;
                AgvnUnpackService.progress(app, cancel, permille);
                a.runOnUiThread(() -> {
                    bar.setIndeterminate(false);
                    bar.setProgress(permille);
                    percent.setText(a.getString(R.string.agvn_unpack_progress, permille / 10,
                            Formatter.formatShortFileSize(a, doneBytes), Formatter.formatShortFileSize(a, totalBytes)));
                    file.setText(at);
                });
            }

            @Override
            public boolean cancelled() {
                return cancel.get();
            }
        };
        AgvnUnpackDialog.WORK.execute(() -> {
            T result = null;
            try {
                result = work.apply(listener);
            } catch (RuntimeException e) { // never leaves the dialog up
                Log.w("AGVN", "file work stopped: " + title, e);
            }
            T end = result;
            a.runOnUiThread(() -> {
                boolean gone = a.isFinishing() || a.isDestroyed();
                boolean watching = !gone && a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
                AgvnUnpackService.end(app, cancel, watching || end == null ? null : told.apply(end));
                if (gone) return;
                dialog.dismiss();
                done.accept(end);
            });
        });
    }
}
