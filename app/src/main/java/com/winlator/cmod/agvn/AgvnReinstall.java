/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Process;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.R;
import com.winlator.cmod.core.DownloadProgressDialog;
import com.winlator.cmod.core.WineInfo;
import com.winlator.cmod.core.WineRuntimeGuard;
import com.winlator.cmod.xenvironment.ImageFs;

/**
 * The first start's install ({@link AgvnFirstRun}) in a box over the app: for "Cài lại Imagefs", and when an update
 * brings a newer system. The way these two had of their own called it installed with Proton or a driver missing, and
 * then no Windows game opened. When it stops, the player reads why and may try again, send the log, or leave it: the
 * app goes on with it at its next start.
 */
public final class AgvnReinstall implements AgvnFirstRun.Listener {
    private final AppCompatActivity activity;
    private final DownloadProgressDialog box;
    private final Runnable after;
    private boolean again;

    private AgvnReinstall(AppCompatActivity activity, Runnable after) {
        this.activity = activity;
        this.after = after;
        box = new DownloadProgressDialog(activity);
    }

    /**
     * True when the app's system is not whole: without the mark of this version, with an install that did not end, or
     * marked by the old way though the Proton of an environment is missing (it cannot be removed while one uses it).
     */
    public static boolean needed(Context ctx) {
        return !AgvnFirstRun.isCoreReady(ctx) || AgvnSystemInstall.stateFile(ImageFs.find(ctx)).isFile()
                || !WineRuntimeGuard.isBundledMainInstalled(ctx)
                && WineRuntimeGuard.isInUse(ctx, WineInfo.MAIN_WINE_VERSION.identifier());
    }

    /** {@code again}: all of it, also what is in place; {@code after} runs once it is done or left (null: nothing). */
    public static void start(AppCompatActivity activity, boolean again, Runnable after) {
        new AgvnReinstall(activity, after).run(again);
    }

    private void run(boolean again) {
        this.again = again;
        box.show(R.string.installing_system_files);
        AgvnFirstRun.setListener(this);
        AgvnFirstRun.startCore(activity, again, Process.THREAD_PRIORITY_DEFAULT); // the player waits for nothing else
    }

    @Override
    public void onCoreProgress(int progress) {
        box.setMessage(progress < 75 ? R.string.installing_system_files
                : progress < 88 ? R.string.installing_wine_files : R.string.installing_drivers_files);
        box.setProgress(progress);
    }

    @Override
    public void onCoreFinished(boolean ok) {
        AgvnFirstRun.dropListener(this);
        box.close();
        if (ok) done();
        else ask();
    }

    @Override
    public void onContainerFinished(boolean ok) {}

    private void ask() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        boolean whole = !needed(activity); // it stopped before anything was touched
        String why = AgvnFirstRun.problem(activity);
        AgvnWholeButtons.show(new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_nc_setup_failed_title)
                .setMessage(whole ? why : why + "\n\n" + activity.getString(R.string.agvn_nc_setup_half))
                .setCancelable(false)
                .setPositiveButton(R.string.agvn_setup_retry, (d, w) -> run(again && whole))
                .setNeutralButton(R.string.agvn_logs_send, (d, w) -> AgvnSetupLogs.send(activity, this::ask))
                .setNegativeButton(R.string.agvn_setup_access_later, (d, w) -> done())
                .create());
    }

    private void done() {
        if (after != null && !activity.isFinishing() && !activity.isDestroyed()) after.run();
    }
}
