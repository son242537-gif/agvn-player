/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;

import com.winlator.cmod.R;

/** The box over the screen while {@link AgvnPageSaveMove} works: no game is started, and no way to run it changed, meanwhile. */
final class AgvnPageSaveWait {
    private final Activity activity;
    private final AlertDialog box;

    AgvnPageSaveWait(Activity activity) {
        this.activity = activity;
        box = gone(activity) ? null : new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setMessage(R.string.agvn_save_working).setCancelable(false).show();
    }

    /** The screen was left, or is made anew: nothing can be shown on it. */
    static boolean gone(Activity activity) {
        return activity.isFinishing() || activity.isDestroyed();
    }

    void close() {
        if (box != null && !activity.isDestroyed()) box.dismiss(); // else Android took it with the screen
    }
}
