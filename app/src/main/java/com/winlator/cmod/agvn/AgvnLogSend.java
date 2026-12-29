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

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * "Gửi cho AGVN": the log zip a player just made goes to AGVN in one tap (maintainer's decision, 01/12/2026), where
 * they had to find the file and an app to send it with. Only on the player's tap: they pick what is wrong with the
 * game, then a box says what the zip holds and lists its files; they may add a line (what went wrong, how to reach
 * them). The zip and its few lines of summary ({@link AgvnLogSummary}) go to {@link #ENDPOINT}, a relay under agvn.io
 * that passes them to the maintainer's Discord channel (tools/agvn/nhat-ky-worker) and answers with the log's code
 * ({@link AgvnLogSent}): the app holds no key or token, and nothing is ever sent unasked. A send that fails leaves the
 * zip in Download and offers "Chia sẻ" as before. Pure Java but {@link #ask} and the sending.
 */
final class AgvnLogSend {
    private static final String TAG = "AGVN";
    static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;
    static final String ENDPOINT = "https://nhat-ky.agvn.io/";
    /** The relay takes zips up to this size (Discord's limit for a file is 10 MB). */
    static final long MAX_BYTES = 9L << 20;
    /** In the cache folder: what goes of a zip larger than that ({@link AgvnLogFit}). */
    private static final String SMALL = "agvn-log-send.zip";
    static final int NOTE_CHARS = 500, LISTED = 8, TIMEOUT_MS = 30_000;
    /** What {@link #post} answers: the relay's HTTP status, or that there was none. */
    static final int NO_ANSWER = 0, SENT = 200, TOO_BIG = 413, TOO_OFTEN = 429;
    /** The relay's word for a log it passed on; before the codes it said "ok" alone. */
    private static final Pattern PASSED = Pattern.compile("ok ([A-Z0-9]{4,12})\\s*");

    private AgvnLogSend() {}

    /** A header's value: {@code text} cut to {@code max} characters, UTF-8 percent-encoded on one line. */
    static String header(String text, int max) {
        String s = text == null ? "" : text.replaceAll("[\\r\\n\\t]+", " ").trim();
        return encoded(s.length() > max ? s.substring(0, max) : s);
    }

    /** {@code s} in UTF-8, percent-encoded: a header takes no other letters, and its line breaks stay as "%0A". */
    static String encoded(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
        } catch (java.io.UnsupportedEncodingException e) {
            return "";
        }
    }

    /** What goes as the note: what is wrong as the player picked it ("" when not asked), then what they typed. */
    static String note(String problem, String typed) {
        String s = typed.trim();
        return problem.isEmpty() || s.isEmpty() ? problem + s : problem + ". " + s;
    }

    /** The log's code in the relay's {@code answer}, "" when it gives none. */
    static String code(String answer) {
        Matcher m = PASSED.matcher(answer);
        return m.matches() ? m.group(1) : "";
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

    /**
     * Asks what is wrong with the game, of {@code problems} (none: not asked), then before sending {@code zip};
     * {@code after} runs once the player is done here (null: nothing).
     */
    static void ask(Activity a, File zip, String gameName, List<AgvnProblemCatalog.Problem> problems, Runnable after) {
        Runnable done = after != null ? after : () -> { };
        if (problems.isEmpty()) {
            prepare(a, zip, gameName, "", done);
            return;
        }
        String[] titles = new String[problems.size()];
        for (int i = 0; i < titles.length; i++) titles[i] = problems.get(i).title;
        boolean[] picked = {false};
        new AlertDialog.Builder(a, THEME).setTitle(R.string.agvn_repair_pick)
                .setItems(titles, (d, which) -> {
                    picked[0] = true;
                    prepare(a, zip, gameName, problems.get(which).vietnameseTitle(), done);
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .setOnDismissListener(d -> {
                    if (!picked[0]) done.run();
                })
                .show();
    }

    /** Makes what goes small enough for the relay, then asks. {@code problem}: what the player picked, in Vietnamese. */
    private static void prepare(Activity a, File zip, String gameName, String problem, Runnable done) {
        if (zip.length() <= MAX_BYTES) {
            confirm(a, zip, zip, Collections.emptyList(), gameName, problem, done);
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
                else confirm(a, zip, small, left, gameName, problem, end);
            });
        }, "AgvnLogFit").start();
    }

    /** The box that says what goes: {@code send}, which is {@code zip} itself or its copy without the files {@code left}. */
    private static void confirm(Activity a, File zip, File send, List<String> left, String gameName, String problem,
                                Runnable done) {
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
        if (problem.isEmpty()) new Thread(() -> { // the set-up screen: AgvnLogShare's box did not show the codes kept
            String sent = AgvnLogCodes.recent(a);
            if (!sent.isEmpty())
                a.runOnUiThread(() -> text.append("\n\n" + a.getString(R.string.agvn_nc_log_codes, sent)));
        }, "AgvnLogCodes").start();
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
                    send(a, zip, send, gameName, note(problem, note.getText().toString()), done);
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
            String[] code = {""};
            int status = post(send, gameName, app, note, code);
            if (status == SENT) AgvnLogCodes.keep(a, code[0], gameName);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (working.isShowing()) working.dismiss();
                if (status != SENT) failed(a, zip, status, done);
                else AgvnLogSent.show(a, zip, code[0], done);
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

    /**
     * Posts the zip: the relay's HTTP status ({@link #SENT} when it took it), or {@link #NO_ANSWER}. The log's code goes
     * into {@code code}, when the relay gives one.
     */
    private static int post(File zip, String gameName, String app, String note, String[] code) {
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
            c.setRequestProperty("X-AGVN-Note", header(note, NOTE_CHARS + 100)); // what they picked, then their text
            c.setRequestProperty("X-AGVN-Summary", encoded(AgvnLogSummary.of(zip)));
            try (OutputStream out = c.getOutputStream()) {
                Files.copy(zip.toPath(), out);
            }
            int status = c.getResponseCode();
            if (status != SENT) Log.w(TAG, "log not sent: the relay answered " + status);
            else code[0] = code(answer(c));
            return status;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "log not sent", e);
            return NO_ANSWER;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** The start of the relay's answer: the log is there, whether this can be read or not. */
    private static String answer(HttpURLConnection c) {
        byte[] b = new byte[64];
        int read = 0;
        try (InputStream in = c.getInputStream()) {
            for (int n; read < b.length && (n = in.read(b, read, b.length - read)) > 0; ) read += n;
        } catch (IOException e) {
            Log.w(TAG, "the log's code not read", e);
        }
        return new String(b, 0, read, StandardCharsets.UTF_8);
    }
}
