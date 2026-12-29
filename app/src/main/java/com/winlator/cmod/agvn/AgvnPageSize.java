/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.system.Os;
import android.system.OsConstants;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

/**
 * The phone's memory page: 4 KB on nearly every phone, 16 KB on some with Android 15 or later, often by a switch in the
 * developer options. A library laid out for 4 KB pages cannot be loaded there, and part of the app's Wine is: a Windows
 * game may then end before it shows anything, with no line that says why. The size is in the logs, and the player of a
 * Windows game is told once for each game, not for one that ran well here.
 */
final class AgvnPageSize {
    static final long USUAL = 4096;

    private AgvnPageSize() {}

    /** In bytes; 0 when it cannot be read. */
    static long bytes() {
        try {
            return Os.sysconf(OsConstants._SC_PAGESIZE);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    static boolean large(long bytes) {
        return bytes > USUAL;
    }

    /** "16 KB"; "?" when unknown. */
    static String text(long bytes) {
        return bytes <= 0 ? "?" : (bytes >> 10) + " KB";
    }

    /** For the logs: "Trang nhớ: 4 KB". */
    static String line(long bytes) {
        return "Trang nhớ: " + text(bytes)
                + (large(bytes) ? " (Wine của app dựng cho trang 4 KB: game Windows có thể không mở được)" : "");
    }

    /** Before a start: {@code next}, once the player of a Windows game knows what this phone's pages may do to it. */
    static void ask(Activity activity, Shortcut shortcut, String runner, Runnable next) {
        long bytes = bytes();
        if (!large(bytes) || AgvnHtmlGame.isLight(runner) || AgvnGoodConfig.hasGood(AgvnGoodConfig.load(activity, shortcut))
                || !DriverSafety.tell(activity.getSharedPreferences("agvn_page_size_told", Context.MODE_PRIVATE),
                        shortcut.file.getPath(), text(bytes))) {
            next.run();
            return;
        }
        Log.w("AGVN", "pre-launch: memory pages of " + bytes + " bytes");
        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_nc_page_size_title, text(bytes)))
                .setMessage(activity.getString(R.string.agvn_nc_page_size_message, text(bytes)))
                .setPositiveButton(R.string.agvn_prelaunch_play_anyway, (d, w) -> next.run())
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> AgvnStartCheckActivity.over(activity))
                .setOnCancelListener(d -> AgvnStartCheckActivity.over(activity))
                .show();
    }
}
