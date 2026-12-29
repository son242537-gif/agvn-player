/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.Formatter;
import android.util.Log;
import android.util.TypedValue;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * "Cập nhật ứng dụng" in Settings, and the once-a-day check when the app opens. When a newer version is out the
 * player sees its notes and size and taps "Cập nhật"; {@link AgvnUpdateInstall} downloads, checks and installs it.
 * Every check also sets the red dot ({@link AgvnUpdateBadge}); a check in the background tells the player with a
 * notification ({@link AgvnUpdateJob}), whose tap brings the offer here at once. "Kiểm tra cập nhật" also brings
 * the newer list of game profiles ({@link AgvnProfileList}).
 */
public final class AgvnUpdateDialogs {
    private static final String TAG = "AGVN";
    static final String PREF_AUTO = "agvn_update_auto";
    /** "Nhận bản thử": this phone also reads the test build (AgvnUpdateInfo.BETA_URL). Off unless the player asks. */
    static final String PREF_BETA = "agvn_update_beta";
    static final String PREF_LAST_CHECK = "agvn_update_last_check";

    private AgvnUpdateDialogs() {}

    /** The Settings dialog: installed version, the daily check switch and "Kiểm tra cập nhật". */
    public static void show(Activity activity) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        int pad = dp(activity, 20);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, dp(activity, 8), pad, 0);
        TextView current = new TextView(activity);
        current.setText(activity.getString(R.string.agvn_update_current, AgvnUpdater.installedName(activity)));
        current.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        box.addView(current);
        box.addView(checkBox(activity, R.string.agvn_update_auto, prefs, PREF_AUTO, true));
        box.addView(checkBox(activity, R.string.agvn_update_beta, prefs, PREF_BETA, false));
        new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_update_title)
                .setView(box)
                .setPositiveButton(R.string.agvn_update_check, (d, w) -> check(activity, true))
                .setNegativeButton(R.string.agvn_update_close, null)
                .setNeutralButton(R.string.agvn_nc_update_notes, (d, w) -> AgvnReleaseNotes.show(activity))
                .show();
    }

    /** At start: frees space of installed downloads, then checks at most once a day when "Tự kiểm tra" is on. */
    public static void checkDaily(Activity activity) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        new Thread(() -> {
            AgvnUpdater.cleanupInstalled(activity);
            AgvnParts.cleanup(activity); // and a part's download nobody went on with
        }, "AgvnUpdateCleanup").start();
        if (!prefs.getBoolean(PREF_AUTO, true)) return;
        AgvnUpdateJob.schedule(activity);
        boolean tapped = activity.getIntent() != null && activity.getIntent().getBooleanExtra(AgvnUpdateJob.EXTRA_OFFER, false);
        if (!tapped && !AgvnUpdateInfo.dueForCheck(prefs.getLong(PREF_LAST_CHECK, 0), System.currentTimeMillis())) return;
        check(activity, false);
    }

    /** A download was cut off with the app: the version is read again, and the download goes on ({@link AgvnUpdateEnd}). */
    static void goOn(Activity activity) {
        check(activity, false);
    }

    private static void check(Activity activity, boolean manual) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        AlertDialog working = manual ? new AlertDialog.Builder(activity)
                .setMessage(R.string.agvn_update_checking).setCancelable(false).show() : null;
        new Thread(() -> {
            AgvnUpdateInfo info = null;
            Exception error = null;
            try {
                info = manual ? AgvnUpdater.fetch(activity) : AgvnUpdateTurn.fetch(activity);
                prefs.edit().putLong(PREF_LAST_CHECK, System.currentTimeMillis()).apply();
                AgvnUpdateBadge.found(activity, info);
            } catch (Exception e) {
                Log.w(TAG, "update check failed", e);
                error = e;
            }
            AgvnUpdateInfo found = info;
            Exception failed = error;
            // the player's own tap also asks for the newer list of game profiles; the daily check never does
            int games = manual && error == null ? profiles(activity) : 0;
            String list = games > 0 ? activity.getString(R.string.agvn_profiles_updated, games) : null;
            String also = list != null ? "\n\n" + list : "";
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (working != null && working.isShowing()) working.dismiss();
                AgvnUpdateBadge.refresh(activity);
                if (games > 0) AgvnProfileUpdate.look(activity); // the library's games the new list knows better
                if (failed == null && AgvnUpdateEnd.goesOn(activity, found, manual)) return;
                if (found != null && found.isNewerThan(AgvnUpdater.installedCode(activity))) {
                    if (!manual && (AgvnUpdateDownload.running() != null || AgvnUpdateEnd.told(found))) return;
                    offer(activity, found);
                    if (list != null) Toast.makeText(activity, list, Toast.LENGTH_LONG).show();
                    return;
                }
                if (!manual) return;
                String text;
                if (failed != null) text = activity.getString(R.string.agvn_update_failed, reason(activity, failed));
                else if (found == null) text = activity.getString(R.string.agvn_update_not_published) + also;
                else text = activity.getString(R.string.agvn_update_latest, AgvnUpdater.installedName(activity)) + also;
                message(activity, text);
            });
        }, "AgvnUpdateCheck").start();
    }

    /** The newer list of game profiles, when Releases has one: how many games it has, else 0 (AgvnProfileList). */
    private static int profiles(Activity activity) {
        try {
            return AgvnProfileList.refresh(activity);
        } catch (Exception e) {
            Log.w(TAG, "the list of game profiles was not read", e);
            return 0;
        }
    }

    private static void offer(Activity activity, AgvnUpdateInfo info) {
        String said = info.notesFor(AgvnLanguage.textLanguage(activity));
        String notes = said.isEmpty() ? "" : said + "\n\n";
        if (info.isBad(AgvnUpdater.installedName(activity)))
            notes = activity.getString(R.string.agvn_nc_update_bad) + "\n\n" + notes;
        AgvnUpdateInfo.Patch patch = AgvnUpdateInstall.patchFor(activity, info);
        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_update_available_title, info.versionName))
                .setMessage(patch != null ? activity.getString(R.string.agvn_nc_update_available_small, info.versionName,
                        AgvnUpdater.installedName(activity), notes, Formatter.formatShortFileSize(activity, patch.size))
                        : activity.getString(R.string.agvn_update_available, info.versionName, info.sizeText(),
                        AgvnUpdater.installedName(activity), notes))
                .setPositiveButton(R.string.agvn_update_now, (d, w) -> AgvnUpdateInstall.start(activity, info))
                .setNegativeButton(R.string.agvn_update_later, null)
                .show();
    }

    static void message(Activity activity, String text) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new AlertDialog.Builder(activity).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
    }

    /** A short reason for the player; network problems get one plain sentence. */
    static String reason(Context context, Exception e) {
        if (e instanceof UnknownHostException || e instanceof SocketTimeoutException || e instanceof ConnectException)
            return context.getString(R.string.agvn_update_no_network);
        return String.valueOf(e.getMessage());
    }

    private static CheckBox checkBox(Activity activity, int text, SharedPreferences prefs, String key, boolean fallback) {
        CheckBox box = new CheckBox(activity);
        box.setText(text);
        box.setChecked(prefs.getBoolean(key, fallback));
        box.setPadding(0, dp(activity, 10), 0, dp(activity, 10));
        box.setOnCheckedChangeListener((b, checked) -> prefs.edit().putBoolean(key, checked).apply());
        return box;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
