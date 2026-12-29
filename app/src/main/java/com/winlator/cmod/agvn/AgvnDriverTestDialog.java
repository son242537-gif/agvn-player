/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

/**
 * "Thử driver bằng ảnh mẫu" in "Tự sửa lỗi", for a problem with the picture: is it the game's graphics driver? It only
 * tells; which fix to try stays the player's choice. From the library only, as a running game has the GPU. UI thread.
 */
final class AgvnDriverTestDialog implements ServiceConnection {
    private final Activity activity;
    private final Context app;
    private final Runnable back;
    private final AlertDialog waiting;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done;

    /** For {@code problem} of the game: Windows games drawn through Vulkan. */
    static boolean fits(Shortcut s, String problem) {
        return picture(problem) && !AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER)) && AgvnFixes.dxvk(s);
    }

    static boolean picture(String problem) {
        return "report-flicker".equals(problem) || "report-artifacts".equals(problem) || "report-black".equals(problem);
    }

    /** {@code back}: the fixes again, once the player read the answer. */
    static void start(Activity a, Shortcut s, Runnable back) {
        new AgvnDriverTestDialog(a, back).bind(AgvnOpenGlCheck.driver(a, s));
    }

    private AgvnDriverTestDialog(Activity a, Runnable back) {
        activity = a;
        app = a.getApplicationContext();
        this.back = back;
        waiting = new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_driver_test_wait).setCancelable(false).create();
    }

    private void bind(String driver) {
        AgvnDriverTest.file(app).delete();
        waiting.show();
        Intent intent = new Intent(app, AgvnDriverTestService.class).putExtra(AgvnDriverTestService.EXTRA_DRIVER, driver);
        if (!app.bindService(intent, this, Context.BIND_AUTO_CREATE)) end();
        else handler.postDelayed(this::end, AgvnDriverTestService.LIMIT_MS + 5000); // a process that never started
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder binder) {}

    /** The test's process has ended: with an answer, or taken down by the driver. */
    @Override
    public void onServiceDisconnected(ComponentName name) {
        end();
    }

    private void end() {
        if (done) return;
        done = true;
        handler.removeCallbacksAndMessages(null);
        app.unbindService(this);
        if (activity.isFinishing() || activity.isDestroyed()) return;
        waiting.dismiss();
        String report = AgvnDriverTest.read(AgvnDriverTest.file(app));
        Log.i("AGVN", "driver test: " + AgvnDriverTest.line(report));
        new AlertDialog.Builder(activity).setTitle(R.string.agvn_nc_driver_test)
                .setMessage(activity.getString(text(AgvnDriverTest.answer(report)), AgvnDriverTest.pictures(report)))
                .setPositiveButton(R.string.agvn_movie_ok, (d, w) -> back.run())
                .show();
    }

    private static int text(AgvnDriverTest.Answer answer) {
        switch (answer) {
            case RIGHT: return R.string.agvn_nc_driver_test_right;
            case WRONG: return R.string.agvn_nc_driver_test_wrong;
            case ENDED: return R.string.agvn_nc_driver_test_ended;
            default: return R.string.agvn_nc_driver_test_unknown;
        }
    }
}
