/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.os.SystemClock;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The boxes of an RTP download ({@link AgvnRtp}): the maker's license, which the player reads and accepts or not;
 * then the download and the unpacking with their progress and "Hủy"; then what came of it. Nothing is downloaded
 * before "Đồng ý và tải". Works above the screen of a game that stopped.
 */
final class AgvnRtpDialog {
    private static final String TAG = "AGVN";
    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;
    /** Room kept free beyond the download and the unpacked files. */
    static final long MARGIN = 64L << 20;

    private AgvnRtpDialog() {}

    /** "Tải RTP (37 MB)" */
    static String button(Context ctx, AgvnRtpRecipe r) {
        return ctx.getString(R.string.agvn_rtp_download, size(ctx, r.size));
    }

    /** Shows the license; {@code done} runs after the RTP is in {@code target}, {@code back} in every other case. */
    static void offer(Activity a, AgvnRtpRecipe r, File target, Runnable done, Runnable back) {
        AlertDialog.Builder b = new AlertDialog.Builder(a, THEME).setTitle(title(a, r));
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        String intro = a.getString(R.string.agvn_rtp_license_intro, r.name, size(a, r.size));
        if (AgvnPartDialog.metered(a)) intro += "\n\n" + a.getString(R.string.agvn_part_metered);
        TextView text = new TextView(b.getContext());
        text.setPadding(pad, pad / 2, pad, 0);
        text.setText(intro + "\n\n" + AgvnRtp.license(a, r));
        ScrollView scroll = new ScrollView(b.getContext());
        scroll.addView(text);
        boolean[] agreed = {false};
        b.setView(scroll)
                .setPositiveButton(R.string.agvn_rtp_agree, (d, w) -> agreed[0] = true)
                .setNegativeButton(R.string.agvn_cancel, null)
                .setOnDismissListener(d -> {
                    if (agreed[0]) start(a, r, target, done, back);
                    else back.run();
                })
                .show();
    }

    private static void start(Activity a, AgvnRtpRecipe r, File target, Runnable done, Runnable back) {
        long toFetch = AgvnRtp.toFetch(a, r), need = toFetch + r.bytes + MARGIN;
        long free = Math.min(a.getFilesDir().getUsableSpace(), roomFor(target));
        if (free < need) {
            tell(a, a.getString(R.string.agvn_rtp_no_space, size(a, need), size(a, free)), back);
            return;
        }
        AtomicBoolean cancel = new AtomicBoolean();
        AlertDialog.Builder b = new AlertDialog.Builder(a, THEME).setTitle(title(a, r));
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout layout = new LinearLayout(b.getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad / 2, pad, 0);
        ProgressBar bar = new ProgressBar(b.getContext(), null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        TextView text = new TextView(b.getContext());
        text.setPadding(0, pad / 2, 0, 0);
        text.setText(a.getString(R.string.agvn_rtp_progress, size(a, r.size - toFetch), size(a, r.size)));
        layout.addView(bar);
        layout.addView(text);
        AlertDialog box = b.setView(layout).setCancelable(false).setNegativeButton(R.string.agvn_cancel, null).show();
        // "Hủy" stops the download; the box stays until it has stopped (a read that hangs takes its time-out), so
        // what comes next ("back": the game starts, or the error box returns) never arrives over another screen
        box.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
            cancel.set(true);
            v.setEnabled(false);
        });
        long[] shown = {0};
        new Thread(() -> {
            IOException failed = null;
            try {
                AgvnRtp.install(r.url(), r, AgvnRtp.download(a, r), target,
                        (have, size) -> show(a, shown, have, size, bar, text, R.string.agvn_rtp_progress),
                        (have, size) -> show(a, shown, have, size, bar, text, R.string.agvn_rtp_unpacking), cancel);
                Log.i(TAG, "RTP " + r.name + " unpacked into " + target);
            } catch (IOException e) {
                failed = e;
                if (!(e instanceof AgvnPartFetch.Stopped)) Log.w(TAG, "RTP " + r.name + " not installed", e);
            }
            IOException why = failed;
            a.runOnUiThread(() -> {
                try {
                    if (box.isShowing()) box.dismiss();
                } catch (RuntimeException e) {
                    // its screen is gone already
                }
                if (a.isFinishing() || a.isDestroyed()) return; // nothing to go back to
                if (why == null) tell(a, a.getString(R.string.agvn_rtp_done, r.name), done);
                else if (why instanceof AgvnPartFetch.Stopped) back.run();
                else tell(a, said(a, why), back);
            });
        }, "AgvnRtp").start();
    }

    private static void show(Activity a, long[] shown, long have, long size, ProgressBar bar, TextView text,
            int line) {
        long now = SystemClock.uptimeMillis();
        if (now - shown[0] < 250 && have < size) return;
        shown[0] = now;
        a.runOnUiThread(() -> {
            bar.setProgress((int) (have * 1000 / Math.max(1, size)));
            text.setText(a.getString(line, size(a, have), size(a, size)));
        });
    }

    private static String said(Context ctx, IOException e) {
        int why = why(e);
        return why == R.string.agvn_rtp_server ? ctx.getString(why, ((AgvnPartFetch.Refused) e).status)
                : ctx.getString(why);
    }

    /** The string that says why the RTP did not come; the site's refusal takes its HTTP status. */
    static int why(IOException e) {
        if (e instanceof AgvnPartFetch.Refused) {
            return ((AgvnPartFetch.Refused) e).status == 0 ? R.string.agvn_rtp_changed : R.string.agvn_rtp_server;
        }
        String said = e.getMessage() == null ? "" : e.getMessage();
        boolean disk = e instanceof AgvnRtp.NotUnpacked || e instanceof FileNotFoundException
                || said.contains("ENOSPC") || said.contains("No space") || said.contains("part");
        return disk ? R.string.agvn_rtp_write : R.string.agvn_rtp_network;
    }

    /** The free room where {@code target} goes: of its nearest folder that exists. */
    private static long roomFor(File target) {
        File dir = target;
        while (dir != null && !dir.exists()) dir = dir.getParentFile();
        return dir != null ? dir.getUsableSpace() : 0;
    }

    private static void tell(Activity a, String message, Runnable then) {
        if (a.isFinishing() || a.isDestroyed()) return;
        new AlertDialog.Builder(a, THEME).setMessage(message).setPositiveButton(android.R.string.ok, null)
                .setCancelable(false).setOnDismissListener(d -> then.run()).show();
    }

    private static String title(Context ctx, AgvnRtpRecipe r) {
        return ctx.getString(R.string.agvn_rtp_title, r.name);
    }

    private static String size(Context ctx, long bytes) {
        return Formatter.formatShortFileSize(ctx, bytes);
    }
}
