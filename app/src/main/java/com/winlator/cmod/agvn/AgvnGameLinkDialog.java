/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.text.InputType;
import android.text.format.Formatter;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;

/**
 * The boxes of "Tải game từ đường dẫn" before and after the download: the link (pasted, or what the clipboard holds),
 * what the host says about the file with the room and the time it takes, and afterwards why a download did not end.
 * Nothing is downloaded before the player's "Tải" ({@link AgvnGameDownload#start}); the facts shown come from one
 * question to the host, asked when the player gave the link.
 */
final class AgvnGameLinkDialog {
    /** A wait shorter than this at the host's speed limit is not worth a line. */
    private static final long SLOW_S = 10 * 60;

    private AgvnGameLinkDialog() {}

    /** "Tải game từ đường dẫn" in "Thêm game": the running download's progress, or the box for a link. */
    static void ask(MainActivity a) {
        AgvnGameJob running = AgvnGameDownload.current();
        if (running != null && !running.over()) {
            running.hidden = false;
            AgvnGameProgress.show(a, running);
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(R.string.agvn_link_action)
                .setMessage(R.string.agvn_link_ask);
        EditText field = new EditText(b.getContext());
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        field.setHint("https://pixeldrain.com/u/…");
        AgvnGameLink copied = AgvnGameLink.find(AgvnUnpackPassword.clipboard(a));
        String start = copied != null ? copied.page() : AgvnGameDownload.unfinished(a);
        if (start != null) field.setText(start);
        FrameLayout box = new FrameLayout(b.getContext());
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.addView(field);
        b.setView(box).setNegativeButton(R.string.agvn_cancel, null)
                .setPositiveButton(R.string.agvn_link_next, (d, w) -> entered(a, field.getText().toString()))
                .show();
    }

    private static void entered(MainActivity a, String text) {
        AgvnGameLink link = AgvnGameLink.find(text);
        if (link != null) look(a, link);
        else say(a, a.getString(none(text)));
    }

    /** The string for a text that holds no link the app can download. */
    static int none(String text) {
        return AgvnGameLink.kind(text) == AgvnGameLink.Kind.LIST ? R.string.agvn_link_list : R.string.agvn_link_none;
    }

    /** Asks the host about the file, then asks the player. */
    static void look(MainActivity a, AgvnGameLink link) {
        if (AgvnGameImporter.storageBlocked()) {
            say(a, a.getString(R.string.agvn_import_no_permission));
            return;
        }
        boolean[] left = {false};
        AlertDialog working = new AlertDialog.Builder(a).setMessage(R.string.agvn_link_looking)
                .setNegativeButton(R.string.agvn_cancel, null).setOnDismissListener(d -> left[0] = true).show();
        new Thread(() -> {
            AgvnGameLink.Info info = null;
            IOException failed = null;
            try {
                info = AgvnGameFetch.info(link.api());
            } catch (IOException e) {
                failed = e;
            }
            AgvnGameLink.Info got = info;
            IOException why = failed;
            a.runOnUiThread(() -> {
                if (left[0] || a.isFinishing() || a.isDestroyed()) return;
                left[0] = true;
                working.dismiss();
                if (got == null) say(a, reason(a, why));
                else confirm(a, link, got);
            });
        }, "AgvnGameLink").start();
    }

    private static void confirm(MainActivity a, AgvnGameLink link, AgvnGameLink.Info info) {
        File folder = AgvnGameDownload.folder();
        folder.mkdirs();
        String name = AgvnGameLink.fileName(info.name);
        File whole = new File(folder, name);
        boolean there = whole.isFile() && whole.length() == info.size;
        long have = there ? info.size : Math.min(info.size, AgvnGameJob.partFile(folder, link, info).length());
        long free = folder.getUsableSpace(), need = AgvnGameJob.need(info, have);
        if (!AgvnArchiveKind.isArchiveName(name)) {
            say(a, a.getString(R.string.agvn_link_not_archive, name));
        } else if (!info.availability.isEmpty()) {
            say(a, a.getString(R.string.agvn_link_err_captcha));
        } else if (free < need) {
            say(a, a.getString(R.string.agvn_link_no_space, size(a, need), size(a, free)));
        } else {
            StringBuilder text = new StringBuilder(a.getString(R.string.agvn_link_confirm, name, size(a, info.size),
                    size(a, free)));
            if (have > 0) text.append("\n\n").append(a.getString(R.string.agvn_link_resume_note, size(a, have)));
            if (free < need + info.size) text.append("\n\n").append(a.getString(R.string.agvn_link_tight));
            if (metered(a)) text.append("\n\n").append(a.getString(R.string.agvn_link_metered));
            long seconds = info.speedLimit > 0 ? (info.size - have) / info.speedLimit : 0;
            if (seconds >= SLOW_S) {
                text.append("\n\n").append(a.getString(R.string.agvn_link_slow, duration(a, seconds)));
            }
            new AlertDialog.Builder(a).setTitle(R.string.agvn_link_action).setMessage(text)
                    .setNegativeButton(R.string.agvn_cancel, null)
                    .setPositiveButton(R.string.agvn_link_download, (d, w) -> {
                        AgvnGameDownload.start(a, link, info);
                        AgvnGameProgress.show(a, AgvnGameDownload.current());
                    }).show();
        }
    }

    /** The download ended without the archive: why, and "Thử lại", which goes on from the part that is there. */
    static void failed(MainActivity a, AgvnGameJob job) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String text = a.getString(R.string.agvn_link_failed, reason(a, job.error));
        long kept = job.part.length();
        if (kept > 0) text += "\n\n" + a.getString(R.string.agvn_link_part_kept, size(a, kept));
        new AlertDialog.Builder(a).setTitle(R.string.agvn_link_action).setMessage(text)
                .setNegativeButton(R.string.agvn_close, null)
                .setPositiveButton(R.string.agvn_link_retry, (d, w) -> look(a, job.link)).show();
    }

    /** The player stopped it: the part stays to go on with, unless they would rather have the room. */
    static void stopped(MainActivity a, AgvnGameJob job) {
        long kept = job.part.length();
        if (kept <= 0 || a.isFinishing() || a.isDestroyed()) return;
        new AlertDialog.Builder(a).setTitle(R.string.agvn_link_action)
                .setMessage(a.getString(R.string.agvn_link_stopped, size(a, kept)))
                .setPositiveButton(R.string.agvn_unpack_delete_keep, null)
                .setNegativeButton(R.string.agvn_edit_delete, (d, w) -> {
                    if (job.part.delete()) AgvnGameDownload.forget(a);
                }).show();
    }

    static void say(MainActivity a, String text) {
        if (a.isFinishing() || a.isDestroyed()) return;
        new AlertDialog.Builder(a).setTitle(R.string.agvn_link_action).setMessage(text)
                .setPositiveButton(R.string.agvn_close, null).show();
    }

    private static String reason(Context ctx, IOException e) {
        int status = e instanceof AgvnGameFetch.Refused ? ((AgvnGameFetch.Refused) e).status : 0;
        return ctx.getString(AgvnGameWhy.of(e), status);
    }

    static String size(Context ctx, long bytes) {
        return Formatter.formatShortFileSize(ctx, bytes);
    }

    /** "1 giờ 30 phút", "12 phút". */
    static String duration(Context ctx, long seconds) {
        long minutes = Math.max(1, (seconds + 30) / 60);
        return minutes < 60 ? ctx.getString(R.string.agvn_link_minutes, minutes)
                : ctx.getString(R.string.agvn_link_hours_minutes, minutes / 60, minutes % 60);
    }

    /** The phone is on a network that is paid by the byte (mobile data, mostly). */
    private static boolean metered(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.getActiveNetworkInfo() != null && cm.isActiveNetworkMetered();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
