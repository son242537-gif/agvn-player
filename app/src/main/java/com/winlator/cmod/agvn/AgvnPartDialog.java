/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.ConnectivityManager;
import android.os.Looper;
import android.os.SystemClock;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A game needs a part this APK does not hold ({@link AgvnParts}): the player is asked, with the part's name and
 * size, and on "Tải" it is downloaded behind a box with its progress and "Hủy", then checked. Nothing is downloaded
 * without that yes. Called from the thread that goes on to unpack the part, which waits here; a download that fails
 * says why, and what came stays for the next try. Works above any of the app's screens.
 */
final class AgvnPartDialog {
    private static final String TAG = "AGVN";
    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;
    /** Room kept free beyond the part itself. */
    static final long MARGIN = 64L << 20;

    private AgvnPartDialog() {}

    /**
     * Off the main thread: true when the part is there to unpack, now or already. {@code unpacked} is the room its
     * caller needs after the download, to unpack it: the player is told there is none before anything is
     * downloaded, not after.
     */
    static boolean await(Activity a, AgvnParts.Part part, long unpacked) {
        return await(a, part, unpacked, () -> {});
    }

    /** As above; {@code later} is run when the player says no to the question, and not when the download fails. */
    static boolean await(Activity a, AgvnParts.Part part, long unpacked, Runnable later) {
        if (AgvnParts.ready(a, part)) return true;
        if (Looper.myLooper() == Looper.getMainLooper()) return false; // waiting here would stop the screen
        long need = need(part.size, AgvnParts.partFile(a, part).length(), unpacked);
        long free = a.getFilesDir().getUsableSpace();
        if (free < need) {
            tell(a, a.getString(R.string.agvn_part_no_space, part.name(a), size(a, need), size(a, free)));
            return false;
        }
        if (!ask(a, part)) {
            if (!a.isFinishing() && !a.isDestroyed()) later.run(); // else its screen went away with the question
            return false;
        }
        AtomicBoolean cancel = new AtomicBoolean();
        AlertDialog[] box = {null};
        ProgressBar[] bar = {null};
        TextView[] text = {null};
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            AlertDialog.Builder b = new AlertDialog.Builder(a, THEME).setTitle(part.name(a));
            int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
            LinearLayout layout = new LinearLayout(b.getContext());
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(pad, pad / 2, pad, 0);
            bar[0] = new ProgressBar(b.getContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar[0].setMax(1000);
            text[0] = new TextView(b.getContext());
            text[0].setPadding(0, pad / 2, 0, 0);
            text[0].setText(a.getString(R.string.agvn_part_progress, size(a, 0), size(a, part.size)));
            layout.addView(bar[0]);
            layout.addView(text[0]);
            box[0] = b.setView(layout).setCancelable(false)
                    .setNegativeButton(R.string.agvn_cancel, (d, w) -> cancel.set(true)).show();
        });
        long[] shown = {0};
        try {
            AgvnParts.download(a, part, (have, size) -> {
                if (a.isDestroyed()) cancel.set(true); // its screen is gone, and "Hủy" with it
                long now = SystemClock.uptimeMillis();
                if (now - shown[0] < 250 && have < size) return;
                shown[0] = now;
                a.runOnUiThread(() -> {
                    if (bar[0] == null) return;
                    bar[0].setProgress((int) (have * 1000 / Math.max(1, size)));
                    text[0].setText(have < size ? a.getString(R.string.agvn_part_progress, size(a, have), size(a, size))
                            : a.getString(R.string.agvn_part_checking));
                });
            }, cancel);
            return true;
        } catch (AgvnPartFetch.Stopped e) {
            return false;
        } catch (IOException e) {
            Log.w(TAG, part.file + " not downloaded", e);
            tell(a, a.getString(why(e), part.name(a), e instanceof AgvnPartFetch.Refused
                    ? ((AgvnPartFetch.Refused) e).status : 0));
            return false;
        } finally {
            a.runOnUiThread(() -> {
                try {
                    if (box[0] != null && box[0].isShowing()) box[0].dismiss();
                } catch (RuntimeException e) {
                    // its screen is gone already
                }
            });
        }
    }

    /** The string that says why the part did not come; each takes the part's name, the server's one its status too. */
    static int why(IOException e) {
        if (e instanceof AgvnPartFetch.Refused) {
            return ((AgvnPartFetch.Refused) e).status == 0 ? R.string.agvn_part_damaged : R.string.agvn_part_server;
        }
        String said = e.getMessage() == null ? "" : e.getMessage();
        boolean disk = e instanceof FileNotFoundException || said.contains("ENOSPC") || said.contains("No space")
                || said.contains("part");
        return disk ? R.string.agvn_part_write : R.string.agvn_part_network;
    }

    /** Pure: the free room a part of {@code size} bytes asks for, {@code have} of them downloaded before. */
    static long need(long size, long have, long unpacked) {
        return Math.max(0, size - have) + Math.max(0, unpacked) + MARGIN;
    }

    /** Waits for a box to be closed; false when its screen is gone, which closes no box. */
    private static boolean closed(Activity a, CountDownLatch box) {
        try {
            while (!box.await(500, TimeUnit.MILLISECONDS)) if (a.isDestroyed()) return false;
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    /** Asks on the screen and waits for the answer. */
    private static boolean ask(Activity a, AgvnParts.Part part) {
        CountDownLatch answered = new CountDownLatch(1);
        boolean[] yes = {false};
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) {
                answered.countDown();
                return;
            }
            String message = a.getString(part.label == 0 ? R.string.agvn_part_ask : R.string.agvn_nc_part_ask,
                    part.name(a), size(a, part.size));
            if (metered(a)) message += "\n\n" + a.getString(R.string.agvn_part_metered);
            new AlertDialog.Builder(a, THEME).setTitle(part.name(a)).setMessage(message)
                    .setPositiveButton(R.string.agvn_part_download, (d, w) -> yes[0] = true)
                    .setNegativeButton(R.string.agvn_update_later, null)
                    .setOnDismissListener(d -> answered.countDown())
                    .show();
        });
        return closed(a, answered) && yes[0];
    }

    /** Says why and waits for "OK": what the caller does next (a game that starts) never covers the words. */
    private static void tell(Activity a, String message) {
        CountDownLatch read = new CountDownLatch(1);
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) {
                read.countDown();
                return;
            }
            new AlertDialog.Builder(a, THEME).setMessage(message).setPositiveButton(android.R.string.ok, null)
                    .setOnDismissListener(d -> read.countDown()).show();
        });
        closed(a, read);
    }

    private static String size(Context ctx, long bytes) {
        return Formatter.formatShortFileSize(ctx, bytes);
    }

    /** The phone is on a network that is paid by the byte (mobile data, mostly). */
    static boolean metered(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.getActiveNetworkInfo() != null && cm.isActiveNetworkMetered();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
