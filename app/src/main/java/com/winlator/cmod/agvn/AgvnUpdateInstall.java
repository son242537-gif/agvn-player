/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.io.File;

/**
 * Downloads the update ({@link AgvnUpdateDownload}) with a progress dialog the player may leave ({@link AgvnUpdateBox}),
 * then opens Android's installer, or writes it into an install session where that installed the last update
 * ({@link AgvnUpdateRetry}).
 * Android asks once for "Cài ứng dụng không rõ nguồn gốc" and always asks the player to confirm.
 */
final class AgvnUpdateInstall {
    private static final String TAG = "AGVN";
    /** Room for Android's own copy while installing, on top of the downloaded file. */
    private static final long SPARE_BYTES = 200L * 1000 * 1000;

    private AgvnUpdateInstall() {}

    static void start(Activity activity, AgvnUpdateInfo info) {
        start(activity, info, false);
    }

    /** {@code hidden}: as after "Tải ở nền", without the dialog over what the player is doing. */
    static void start(Activity activity, AgvnUpdateInfo info, boolean hidden) {
        if (AgvnUpdateDownload.running() != null) {
            AgvnUpdateBox.show(activity);
            return;
        }
        File apk = AgvnUpdater.apkFile(activity, info);
        AgvnUpdater.cleanupExcept(activity, apk);
        AgvnUpdateInfo.Patch patch = patchFor(activity, info);
        long left = patch != null ? AgvnUpdatePatch.left(AgvnUpdatePatch.file(apk), patch.size) : AgvnUpdatePatch.left(apk, info.size);
        long need = left + (patch != null ? info.size : 0) + info.size + SPARE_BYTES;
        long free = activity.getCacheDir().getUsableSpace();
        if (free < need) {
            AgvnUpdateDialogs.message(activity, activity.getString(R.string.agvn_update_no_space,
                    Formatter.formatShortFileSize(activity, free), Formatter.formatShortFileSize(activity, need)));
            return;
        }
        if (left == 0 || !AgvnPartDialog.metered(activity)) {
            begin(activity, info, patch, apk, false, hidden);
            return;
        }
        boolean mobile = AgvnUpdateDownload.onMobile(activity);
        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_update_available_title, info.versionName))
                .setMessage(activity.getString(mobile ? R.string.agvn_nc_update_metered : R.string.agvn_nc_update_metered_wifi,
                        Formatter.formatShortFileSize(activity, left)))
                .setPositiveButton(mobile ? R.string.agvn_nc_update_use_mobile : R.string.agvn_part_download,
                        (d, w) -> begin(activity, info, patch, apk, mobile, hidden))
                .setNegativeButton(R.string.agvn_update_later, null)
                .show();
    }

    /** The patch that spares this phone most of the download, or null: the whole APK, also when only that has room. */
    static AgvnUpdateInfo.Patch patchFor(Activity activity, AgvnUpdateInfo info) {
        AgvnUpdateInfo.Patch patch = AgvnUpdatePatch.choose(info, AgvnUpdater.installedCode(activity),
                AgvnUpdater.installedApk(activity), AgvnUpdater.apkFile(activity, info));
        return patch != null && activity.getCacheDir().getUsableSpace() > patch.size + 2 * info.size + SPARE_BYTES ? patch : null;
    }

    private static void begin(Activity activity, AgvnUpdateInfo info, AgvnUpdateInfo.Patch patch, File apk, boolean mobileAgreed,
            boolean hidden) {
        if (AgvnUpdateDownload.running() == null) AgvnUpdateDownload.begin(activity, info, patch, apk, mobileAgreed);
        if (hidden) AgvnUpdateBox.hide(activity);
        else AgvnUpdateBox.show(activity);
    }

    /**
     * Asks Android to install the checked APK of version {@code code}, through the phone's installer or an install
     * session ({@link AgvnUpdateRetry}); first sends the player to allow installs once if needed.
     */
    static void install(Activity activity, File apk, long code, boolean session) {
        if (!AgvnUpdater.canInstall(activity)) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.agvn_update_allow_title)
                    .setMessage(R.string.agvn_update_allow)
                    .setPositiveButton(R.string.agvn_update_open_settings, (d, w) -> {
                        try {
                            activity.startActivity(AgvnUpdater.allowInstallIntent(activity));
                        } catch (ActivityNotFoundException e) {
                            Log.w(TAG, "no unknown-sources screen", e);
                        }
                        // shown under the Settings screen, so it is there when the player comes back
                        AgvnWholeButtons.show(new AlertDialog.Builder(activity)
                                .setMessage(activity.getString(R.string.agvn_update_allow_done) + "\n\n" + activity.getString(R.string.agvn_nc_install_hint))
                                .setPositiveButton(R.string.agvn_update_continue,
                                        (d2, w2) -> install(activity, apk, code, session))
                                .setNegativeButton(R.string.agvn_cancel, null)
                                // Samsung's Auto Blocker keeps the switch off
                                .setNeutralButton(R.string.agvn_ui_library_view_guide,
                                        (d2, w2) -> AgvnGuideActivity.open(activity, AgvnGuideContent.INSTALL))
                                .create());
                    })
                    .setNegativeButton(R.string.agvn_cancel, null)
                    .show();
            return;
        }
        AgvnUpdateRetry.tried(activity, code, session);
        if (session) {
            AgvnSessionInstall.start(activity, apk);
            return;
        }
        try {
            Toast.makeText(activity, R.string.agvn_update_confirm, Toast.LENGTH_LONG).show();
            activity.startActivity(AgvnUpdater.installIntent(activity, apk));
        } catch (ActivityNotFoundException | IllegalArgumentException e) {
            Log.w(TAG, "installer not opened", e);
            AgvnUpdateDialogs.message(activity, activity.getString(R.string.agvn_update_failed, String.valueOf(e.getMessage())));
        }
    }
}
