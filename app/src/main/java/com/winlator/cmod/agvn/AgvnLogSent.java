/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;

/**
 * "Gửi cho AGVN" worked: the log's code, which the player gives to support so that they find this very log (the relay
 * writes it into its message too, tools/agvn/nhat-ky-worker). A relay from before the codes gives none: the thanks alone
 * then. Where to ask for more help ({@link AgvnSiteLink}). The zip has done its work, and one more stayed in Download
 * with each send: it asks whether to delete it. The platform's dialog, for the "Chạy nhẹ" engines' plain activities
 * ({@link AgvnLogShare}). {@link AgvnLogCodes} keeps the code for later.
 */
final class AgvnLogSent {
    private AgvnLogSent() {}

    /** {@code zip}: the file made for this send; {@code code}: "" for none; {@code done} runs once the box is closed. */
    static void show(Activity a, File zip, String code, Runnable done) {
        AlertDialog.Builder b = new AlertDialog.Builder(a, AgvnLogSend.THEME);
        Context themed = b.getContext();
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(themed);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, 0);
        box.addView(text(themed, a.getString(R.string.agvn_logs_to_agvn_sent), 16));
        if (!code.isEmpty()) {
            TextView shown = text(themed, a.getString(R.string.agvn_nc_log_code, code), 22);
            shown.setTypeface(Typeface.DEFAULT_BOLD);
            shown.setPadding(0, pad / 2, 0, 0);
            box.addView(shown);
            Button copy = new Button(themed);
            copy.setText(R.string.agvn_nc_log_code_copy);
            copy.setOnClickListener(v -> {
                if (copied(a, code)) copy.setText(R.string.agvn_nc_log_code_copied);
            });
            box.addView(copy);
            box.addView(text(themed, a.getString(R.string.agvn_nc_log_code_use), 14));
        }
        TextView help = text(themed, "", 14);
        help.setPadding(0, pad / 2, 0, 0);
        AgvnSiteLink.set(help, a.getString(R.string.agvn_nc_log_help));
        box.addView(help);
        TextView file = text(themed, a.getString(R.string.agvn_nc_log_delete_question, AgvnSaveDialogs.readable(zip)), 14);
        file.setPadding(0, pad / 2, 0, 0);
        box.addView(file);
        ScrollView scroll = new ScrollView(themed); // a phone held sideways
        scroll.addView(box);
        AlertDialog dialog = b.setView(scroll)
                .setPositiveButton(R.string.agvn_unpack_delete_keep, null)
                .setNegativeButton(R.string.agvn_nc_log_delete, (d, w) -> new Thread(() -> {
                    String said = delete(zip) ? a.getString(R.string.agvn_nc_log_deleted)
                            : a.getString(R.string.agvn_unpack_delete_failed, zip.getName());
                    a.runOnUiThread(() -> Toast.makeText(a, said, Toast.LENGTH_LONG).show());
                }, "AgvnLogSent").start())
                .setOnDismissListener(d -> done.run()).create();
        dialog.setCanceledOnTouchOutside(false); // a tap beside it would take the code away unread
        dialog.show();
    }

    /** Deletes {@code zip} alone: the games' own logs stay, to be sent again. True when it is gone. */
    static boolean delete(File zip) {
        return zip.delete() || !zip.exists();
    }

    private static boolean copied(Activity a, String code) {
        try {
            a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("AGVN", code));
            return true;
        } catch (RuntimeException e) { // some phones let only the app in front copy
            Log.w("AGVN", "the log's code not copied", e);
            return false;
        }
    }

    private static TextView text(Context themed, String s, int sp) {
        TextView t = new TextView(themed);
        t.setText(s);
        t.setTextSize(sp);
        return t;
    }
}
