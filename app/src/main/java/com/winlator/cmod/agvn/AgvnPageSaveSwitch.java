/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.AppUtils;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.Callable;

/**
 * What the player sees of one {@link AgvnPageSaveMove}: a box that waits, the question, and what became of it. The mark
 * ({@link AgvnPageSaveMove#EXTRA}) goes once the saves are where they belong or the player leaves them; when they cannot
 * be read or moved he may try again, or go on without. A screen that is gone by then has done nothing: the next start asks.
 */
final class AgvnPageSaveSwitch {
    private static final String TAG = "AGVN";

    private final Activity activity;
    private final Shortcut s;
    private final File index;
    private final boolean light;
    private final Callable<Boolean> bring;
    private final Runnable then, not;

    /**
     * {@code s}, whose first page is {@code index}, goes to "Chạy nhẹ" ({@code light}) or to Windows. {@code bring} puts all
     * the page has now into its file, false when it could not. {@code then} runs once the saves are seen to, {@code not}
     * when the player closed the question instead; both on the main thread.
     */
    AgvnPageSaveSwitch(Activity activity, Shortcut s, File index, boolean light, Callable<Boolean> bring, Runnable then, Runnable not) {
        this.activity = activity;
        this.s = s;
        this.index = index;
        this.light = light;
        this.bring = bring;
        this.then = then;
        this.not = not;
    }

    void start() {
        work(() -> {
            // an older file would pass for all the page has, and take the place of what is newer in it
            if (!bring.call()) throw new IOException("the page did not hand over its saves");
            AgvnPageSaveMove move = new AgvnPageSaveMove(activity, index, s.container);
            AgvnWindowsPageSaves.Step step = move.step(light);
            if (step == AgvnWindowsPageSaves.Step.ASK) return () -> ask(move);
            int said = step == AgvnWindowsPageSaves.Step.MOVE ? move.move(light) : move.stay(light);
            return () -> over(said);
        });
    }

    /** {@code job} on a thread of its own, up to 10 s and more: nothing is to be started meanwhile. It gives what comes next. */
    private void work(Callable<Runnable> job) {
        AgvnPageSaveWait wait = new AgvnPageSaveWait(activity);
        new Thread(() -> {
            Runnable next;
            try {
                next = job.call();
            } catch (Exception | OutOfMemoryError e) {
                Log.w(TAG, "saves not moved for " + index, e);
                next = this::failed;
            }
            Runnable last = next;
            activity.runOnUiThread(() -> {
                wait.close();
                if (!AgvnPageSaveWait.gone(activity)) last.run();
            });
        }, "AgvnPageSaveMove").start();
    }

    /** {@code said}: the text for the player, 0 for none. */
    private void over(int said) {
        if (said != 0) AppUtils.showToast(activity, said);
        AgvnPageSaveMove.mark(s, null);
        then.run();
    }

    private void ask(AgvnPageSaveMove move) {
        box(light ? R.string.agvn_nc_move_light : R.string.agvn_nc_move_windows, R.string.agvn_nc_move_yes, () -> work(() -> {
            int said = move.move(light);
            return () -> over(said);
        }));
    }

    /** A phone that stays full, or without its WebView, must not keep the game shut. */
    private void failed() {
        box(R.string.agvn_nc_move_failed, R.string.agvn_nc_update_again, this::start);
    }

    private void box(int text, int button, Runnable yes) {
        if (activity instanceof AgvnHtmlActivity) ((AgvnHtmlActivity) activity).pause(true); // what is played on now is kept nowhere
        new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_move_title)
                .setMessage(text)
                .setPositiveButton(button, (d, w) -> yes.run())
                .setNegativeButton(R.string.agvn_nc_move_no, (d, w) -> over(0))
                .setOnCancelListener(d -> not.run()).show();
    }
}
