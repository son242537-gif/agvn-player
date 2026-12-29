/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.PictureInPictureParams;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.util.Rational;
import android.view.View;
import android.view.ViewGroup;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.util.Arrays;
import java.util.List;

/**
 * "Cửa sổ nổi" in the menu of a game: Android's small window over other apps, for a game that plays itself while its
 * player writes to someone. Windows games had it; web and Ren'Py games have it too, by the player's tap only. The small
 * window shows the game's picture alone: the on-screen keys, the bar, the HUD, the time and the app's notices are drawn
 * again when the game is back on the whole screen. A game goes on in it, and stops when it is closed or the screen goes
 * off (each screen's onStop, for Android calls no onPause then). UI thread; {@link #shape} is pure Java.
 */
public final class AgvnSmallWindow {
    /** A PC's screen: Ren'Py does not say how wide its picture is. */
    private static final int[] WIDE = {16, 9};

    private AgvnSmallWindow() {}

    /** False on a phone without it (one with little RAM). */
    static boolean has(Activity a) {
        return a.getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
    }

    /** A "Chạy nhẹ" game, in a window of its picture's shape: a page is asked for it. */
    static void enter(AgvnLightTools tools) {
        Activity a = tools.activity;
        View game = AgvnShot.game(a.findViewById(android.R.id.content));
        if (game == null) return;
        if (AgvnHtmlGame.RUNNER_HTML.equals(tools.host.runner())) {
            tools.host.askPicture(picture -> {
                if (a.isFinishing()) return;
                if (picture > 0) enter(a, game, Math.round(picture * 1000), 1000);
                else enter(a, game, game.getWidth(), game.getHeight());
            });
        } else {
            enter(a, game, WIDE[0], WIDE[1]);
        }
    }

    /** {@code game}, whose picture is {@code w} by {@code h}, goes into the small window; the player is told when it cannot. */
    public static void enter(Activity a, View game, int w, int h) {
        int[] shape = shape(w, h);
        PictureInPictureParams.Builder window = new PictureInPictureParams.Builder().setAspectRatio(new Rational(shape[0], shape[1]));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && game != null) {
            int[] at = new int[2];
            game.getLocationOnScreen(at);
            window.setSourceRectHint(new Rect(at[0], at[1], at[0] + game.getWidth(), at[1] + game.getHeight()));
        }
        boolean in = false;
        try {
            in = a.enterPictureInPictureMode(window.build());
        } catch (IllegalStateException | IllegalArgumentException e) {
            Log.w("AGVN", "no small window", e);
        }
        if (!in) AppUtils.showToast(a, R.string.agvn_nc_float_no);
    }

    /** Android takes nothing longer than 2.39 to 1, and stopped the game of a player who had typed such a screen. */
    static int[] shape(int w, int h) {
        if (w <= 0 || h <= 0) return WIDE;
        if (w * 100L > h * 239L) return new int[]{239, 100};
        if (h * 100L > w * 239L) return new int[]{100, 239};
        return new int[]{w, h};
    }

    /** The game went into the small window or came back: all but its picture goes, or is there again. */
    public static void changed(Activity a, boolean in) {
        ViewGroup content = a.findViewById(android.R.id.content);
        if (content == null) return;
        if (!in) back(content);
        View game = in ? AgvnShot.game(content) : null;
        for (View v = game; v != null && v != content; v = (View) v.getParent()) {
            ViewGroup parent = (ViewGroup) v.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) if (parent.getChildAt(i) != v) hide(parent.getChildAt(i));
        }
        // a notice that comes up meanwhile waits too
        content.setOnHierarchyChangeListener(!in ? null : new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                hide(child);
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {}
        });
    }

    /** By an empty clip and not its visibility, which the bars and the HUD change by themselves meanwhile. */
    private static void hide(View v) {
        v.setClipBounds(new Rect());
    }

    private static void back(View v) {
        Rect clip = v.getClipBounds();
        if (clip != null && clip.isEmpty()) v.setClipBounds(null);
        if (!(v instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) back(((ViewGroup) v).getChildAt(i));
    }

    /**
     * A game is to start in {@code a} while a "Chạy nhẹ" one still plays in the small window, or was left when it was
     * closed: an engine runs one game at a time, and what the player has not saved there would be lost. True: that game
     * is on the screen again, with a word why, and the new one does not start.
     */
    static boolean busy(Activity a) {
        if (!AgvnLightDoctor.playing(a)) return false;
        List<String> games = Arrays.asList(AgvnHtmlActivity.class.getName(), AgvnRenpyActivity.class.getName(),
                AgvnRenpy7Activity.class.getName()); // the light games that have it
        try {
            for (ActivityManager.AppTask task : a.getSystemService(ActivityManager.class).getAppTasks()) {
                ActivityManager.RecentTaskInfo info = task.getTaskInfo();
                ComponentName first = info.baseActivity; // the small window is a task of its own
                if (first == null || info.id == a.getTaskId() || !games.contains(first.getClassName())) continue;
                AppUtils.showToast(a, R.string.agvn_nc_float_busy);
                task.moveToFront();
                return true;
            }
        } catch (RuntimeException e) { // a task that has just gone
            Log.w("AGVN", "app tasks not read", e);
        }
        return false;
    }
}
