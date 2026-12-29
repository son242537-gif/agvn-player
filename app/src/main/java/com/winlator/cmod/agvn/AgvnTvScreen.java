/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.Presentation;
import android.graphics.Color;
import android.hardware.display.DisplayManager;
import android.util.Log;
import android.view.Display;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

/**
 * "Đưa hình ra TV" in the menu of a web game, there only while a TV or another screen is connected, by a cable or by the
 * phone's own screen casting: the game's picture alone on the TV, and the phone, which the TV would only mirror, is what
 * it is played with: the on-screen keys above a touchpad ({@link AgvnTvPad}). By the player's tap only. The page is a view,
 * and goes to a window on the other screen (Android's Presentation) as it is, without starting anew; it comes back when
 * the player turns this off, when the TV goes, and while the page wants something typed, for a keyboard writes only into
 * the phone's own screen. An engine that draws on a surface would lose it on the way: web games alone have this. UI thread.
 */
final class AgvnTvScreen {
    private final AgvnLightTools tools;
    private final Activity activity;
    private Presentation tv; // null: the picture is on the phone
    private FrameLayout screen;
    private View picture;
    private AgvnTvHand hand;
    /** The picture's place on the phone, and what stands there meanwhile. */
    private ViewGroup.LayoutParams place;
    private AgvnTvPad pad;
    /** It is on the phone for the keyboard only. */
    private boolean typing;

    AgvnTvScreen(AgvnLightTools tools) {
        this.tools = tools;
        activity = tools.activity;
    }

    boolean on() {
        return tv != null;
    }

    /** There is a screen to show the game on. */
    boolean there() {
        return on() || display() != null;
    }

    private Display display() {
        DisplayManager displays = activity.getSystemService(DisplayManager.class);
        Display[] found = displays != null ? displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION) : new Display[0];
        return found.length > 0 ? found[0] : null;
    }

    void set(boolean on) {
        typing = false;
        if (on == on()) return;
        if (on) out();
        else home();
    }

    private void out() {
        Display display = display();
        tools.zoom.set(false); // it enlarges the picture for a small screen, and has it where it is
        View game = AgvnShot.game(activity.findViewById(android.R.id.content));
        if (display == null || game == null) {
            AppUtils.showToast(activity, R.string.agvn_nc_tv_failed);
            return;
        }
        Presentation window;
        try {
            window = new Presentation(activity, display);
            // the phone's window keeps the focus, and with it a real gamepad's and keyboard's keys and the Android keyboard
            window.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
            screen = new FrameLayout(window.getContext());
            screen.setBackgroundColor(Color.BLACK);
            window.setContentView(screen);
            window.show();
        } catch (RuntimeException e) { // it has just gone
            Log.w("AGVN", "no window on the other screen", e);
            AppUtils.showToast(activity, R.string.agvn_nc_tv_failed);
            return;
        }
        window.setOnDismissListener(d -> {
            if (tv != window) return;
            home();
            AppUtils.showToast(activity, R.string.agvn_nc_tv_lost);
        });
        Log.i("AGVN", "game picture on " + display.getName());
        tools.keys.releaseAll();
        tv = window;
        picture = game;
        place = game.getLayoutParams();
        hand = new AgvnTvHand(tools.host, game, screen);
        pad = new AgvnTvPad(activity, game, hand);
        swap(game, pad, fill());
        screen.addView(game, fill());
        screen.addView(hand.ring);
        focus();
    }

    /** The picture back on the phone, unless its page is gone. */
    private void home() {
        Presentation window = tv;
        if (window == null) return;
        hand.end();
        tv = null;
        boolean alive = picture.getParent() == screen;
        screen.removeAllViews();
        if (alive) {
            swap(pad, picture, place);
            focus();
        }
        window.dismiss(); // already is when the screen has gone
    }

    /** {@code in} takes the place of {@code out} among the views of the phone. */
    private static void swap(View out, View in, ViewGroup.LayoutParams lp) {
        ViewGroup views = (ViewGroup) out.getParent();
        int at = views.indexOfChild(out);
        views.removeViewAt(at);
        views.addView(in, at, lp);
    }

    /** The page counts as the one in use, though its window cannot have the focus. */
    private void focus() {
        View page = picture;
        page.requestFocus();
        page.post(() -> page.onWindowFocusChanged(true));
    }

    /** The app is left, or here again: the TV shows what the phone does meanwhile. */
    void shown(boolean on) {
        if (tv == null) return;
        if (on) tv.show();
        else tv.hide();
    }

    /** The game ends. */
    void close() {
        if (tv == null) return;
        Presentation window = tv;
        tv = null;
        screen.removeAllViews();
        window.dismiss();
    }

    /** A text field of the page has the focus, or none has any more; true when the picture came back for the keyboard. */
    boolean typing(boolean on) {
        if (on && on()) {
            home();
            typing = true;
            AppUtils.showToast(activity, R.string.agvn_nc_tv_typing);
            return true;
        }
        if (!on && typing) {
            typing = false;
            if (display() != null) out();
        }
        return false;
    }

    private static FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }
}
