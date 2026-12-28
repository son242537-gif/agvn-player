/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.text.InputFilter;
import android.util.Log;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * "Gửi cho AGVN": the log zip a player just made goes to AGVN in one tap (maintainer's decision, 01/12/2026), where
 * they had to find the file and an app to send it with. Only on the player's tap, after a box that says what the zip
 * holds and lists its files; they may add a line (what went wrong, how to reach them). The zip goes to
 * {@link #ENDPOINT}, a relay under agvn.io that passes it to the maintainer's Discord channel
 * (tools/agvn/nhat-ky-worker): the app holds no key or token, and nothing is ever sent unasked. A send that fails
 * leaves the zip in Download and offers "Chia sẻ" as before. Pure Java but {@link #ask} and the sending.
 */
final class AgvnLogSend {
    private static final String TAG = "AGVN";
    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;
    static final String ENDPOINT = "https://nhat-ky.agvn.io/";
    /** The relay takes zips up to this size (Discord's limit for a file is 10 MB). */
    static final long MAX_BYTES = 9L << 20;
    /** In the cache folder: what goes of a zip larger than that ({@link AgvnLogFit}). */
    private static final String SMALL = "agvn-log-send.zip";
    static final int NOTE_CHARS = 500, LISTED = 8, TIMEOUT_MS = 30_000;
    /** What {@link #post} answers: the relay's HTTP status, or that there was none. */
    static final int NO_ANSWER = 0, SENT = 200, TOO_BIG = 413, TOO_OFTEN = 429;

    private AgvnLogSend() {}

    /** A header's value: {@code text} cut to {@code max} characters, UTF-8 percent-encoded on one line. */
    static String header(String text, int max) {
        String s = text == null ? "" : text.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (s.length() > max) s = s.substring(0, max);
        try {
            return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
        } catch (java.io.UnsupportedEncodingException e) {
            return "";
        }
    }

    /** The names of the files in {@code zip}, in its order; empty when it cannot be read. */
    static List<String> names(File zip) {
        List<String> names = new ArrayList<>();
        try (ZipFile z = new ZipFile(zip)) {
            for (ZipEntry e : Collections.list(z.entries())) if (!e.isDirectory()) names.add(e.getName());
        } catch (IOException | RuntimeException e) {
            return names;
        }
        return names;
    }

    /** The first {@link #LISTED} of {@code names}, one a line, then {@code more} ("… và %1$d tệp khác"). */
    static String listing(List<String> names, String more) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.min(LISTED, names.size()); i++) s.append(i > 0 ? "\n" : "").append(names.get(i));
        if (names.size() > LISTED) s.append('\n').append(String.format(Locale.ROOT, more, names.size() - LISTED));
        return s.toString();
    }

    /** The string that tells the player why the zip did not go; the last one takes the status. */
    static int reason(int status) {
        if (status == NO_ANSWER) return R.string.agvn_logs_to_agvn_no_network;
        if (status == TOO_BIG) return R.string.agvn_logs_to_agvn_big;
        if (status == TOO_OFTEN) return R.string.agvn_logs_to_agvn_often;
        return R.string.agvn_logs_to_agvn_refused;
    }

    /** "Xiaomi 25053RT47C · Android 17": the zip's thiet-bi.txt has the rest. */
    static String device() {
        return Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE;
    }

    /** Asks before sending {@code zip}; {@code after} runs once the player is done here (null: nothing). */
    static void ask(Activity a, File zip, String gameName, Runnable after) {
        Runnable done = after != null ? after : () -> { };
        if (zip.length() <= MAX_BYTES) {
            confirm(a, zip, zip, Collections.emptyList(), gameName, done);
            return;
        }
        // too big for the relay: a copy without its oldest and biggest files goes, the whole zip stays in Download
        AlertDialog working = new AlertDialog.Builder(a, THEME).setMessage(R.string.agvn_logs_working)
                .setCancelable(false).show();
        new Thread(() -> {
            File small = new File(a.getCacheDir(), SMALL);
            List<String> left = AgvnLogFit.fit(zip, small, MAX_BYTES);
            Runnable end = () -> {
                new Thread(small::delete, "AgvnLogFit").start();
                done.run();
            };
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                working.dismiss();
                if (left == null) failed(a, zip, TOO_BIG, end);
                else confirm(a, zip, small, left, gameName, end);
            });
        }, "AgvnLogFit").start();
    }

    /** The box that says what goes: {@code send}, which is {@code zip} itself or its copy without the files {@code left}. */
    private static void confirm(Activity a, File zip, File send, List<String> left, String gameName, Runnable done) {
        AlertDialog.Builder b = new AlertDialog.Builder(a, THEME).setTitle(R.string.agvn_logs_to_agvn_title);
        Context themed = b.getContext();
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(themed);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        TextView text = new TextView(themed);
        String more = a.getString(R.string.agvn_logs_to_agvn_more);
        String what = a.getString(R.string.agvn_logs_to_agvn_message, zip.getName(), listing(names(send), more));
        if (!left.isEmpty()) what += "\n\n" + a.getString(R.string.agvn_nc_logs_left_out, listing(left, more));
        text.setText(what);
        EditText note = new EditText(themed);
        note.setHint(R.string.agvn_logs_to_agvn_note);
        note.setFilters(new InputFilter[]{new InputFilter.LengthFilter(NOTE_CHARS)});
        box.addView(text);
        box.addView(note);
        ScrollView scroll = new ScrollView(themed); // a phone held sideways: the keyboard leaves little room
        scroll.addView(box);
        boolean[] sending = {false};
        b.setView(scroll).setNegativeButton(R.string.agvn_cancel, null)
                .setPositiveButton(R.string.agvn_logs_to_agvn, (d, w) -> {
                    sending[0] = true;
                    send(a, zip, send, gameName, note.getText().toString(), done);
                })
                .setOnDismissListener(d -> {
                    if (!sending[0]) done.run();
                })
                .show();
    }

    private static void send(Activity a, File zip, File send, String gameName, String note, Runnable done) {
        AlertDialog working = new AlertDialog.Builder(a, THEME).setMessage(R.string.agvn_logs_to_agvn_sending)
                .setCancelable(false).show();
        String app = AgvnUpdater.installedName(a) + " (" + AgvnUpdater.installedCode(a) + ")";
        new Thread(() -> {
            int status = post(send, gameName, app, note);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (working.isShowing()) working.dismiss();
                if (status != SENT) {
                    failed(a, zip, status, done);
                    return;
                }
                Toast.makeText(a, R.string.agvn_logs_to_agvn_sent, Toast.LENGTH_LONG).show();
                done.run();
            });
        }, "AgvnLogSend").start();
    }

    /** The zip did not go: why, where it still is, and "Chia sẻ" to send it another way. */
    private static void failed(Activity a, File zip, int status, Runnable done) {
        String why = a.getString(reason(status), status);
        new AlertDialog.Builder(a, THEME)
                .setMessage(a.getString(R.string.agvn_logs_to_agvn_failed, why, AgvnSaveDialogs.readable(zip)))
                .setNegativeButton(android.R.string.ok, null)
                .setPositiveButton(R.string.agvn_logs_share, (d, w) -> AgvnLogShare.send(a, zip))
                .setOnDismissListener(d -> done.run()).show();
    }

    /** Posts the zip: the relay's HTTP status ({@link #SENT} when it took it), or {@link #NO_ANSWER}. */
    private static int post(File zip, String gameName, String app, String note) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(zip.length());
            c.setRequestProperty("Content-Type", "application/zip");
            c.setRequestProperty("User-Agent", "AGVN-Player");
            c.setRequestProperty("X-AGVN-Game", header(gameName, 80));
            c.setRequestProperty("X-AGVN-App", header(app, 40));
            c.setRequestProperty("X-AGVN-Device", header(device(), 120));
            c.setRequestProperty("X-AGVN-Note", header(note, NOTE_CHARS));
            try (OutputStream out = c.getOutputStream()) {
                Files.copy(zip.toPath(), out);
            }
            int status = c.getResponseCode();
            if (status != SENT) Log.w(TAG, "log not sent: the relay answered " + status);
            return status;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "log not sent", e);
            return NO_ANSWER;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
