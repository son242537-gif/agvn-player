/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;

/**
 * The warning bar at the top of the game (RAM, heat): a title, a detail and buttons. A bar, not a dialog, so the game
 * keeps running under it. One at a time: a new warning replaces the one shown. The menu of a Windows game is never under
 * it ({@link Aside}). Call on the UI thread.
 */
final class AgvnWarningBar {
    private static final String TAG = "agvn_warning_bar";

    /** A button; every button also closes the bar. */
    static final class Choice {
        final int label;
        final String text;
        final Runnable action;

        Choice(int label, Runnable action) {
            this.label = label;
            this.text = null;
            this.action = action;
        }

        /** A button whose words are made at run time ("Đổi Đồ họa sang Thấp (854×480)"). */
        Choice(String text, Runnable action) {
            this.label = 0;
            this.text = text;
            this.action = action;
        }
    }

    private AgvnWarningBar() {}

    /** Shows the bar and returns it; null when the screen is closing. */
    static View show(Activity activity, String title, String detail, Choice... choices) {
        return show(activity, title, detail, choices.length > 2, choices); // long fix names: one per line
    }

    /** {@code stacked}: the buttons one per line; else in a row, for a bar that must stay low over the game. */
    static View show(Activity activity, String title, String detail, boolean stacked, Choice... choices) {
        if (activity.isFinishing() || activity.isDestroyed()) return null;
        hide(activity);
        int pad = dp(activity, 12);
        LinearLayout box = new LinearLayout(activity);
        box.setTag(TAG);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad / 2);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2332200);
        bg.setCornerRadius(dp(activity, 10));
        box.setBackground(bg);
        box.addView(text(activity, title, true));
        box.addView(text(activity, detail, false));
        LinearLayout buttons = new LinearLayout(activity);
        buttons.setGravity(Gravity.END);
        if (stacked) buttons.setOrientation(LinearLayout.VERTICAL);
        // "Chạy nhẹ" keeps Android's oldest theme on most games' screens: its buttons are light grey, and hid the words
        Context themed = new ContextThemeWrapper(activity, android.R.style.Theme_Material);
        for (Choice c : choices) {
            Button b = new Button(themed, null, android.R.attr.borderlessButtonStyle);
            b.setAllCaps(false);
            if (c.text != null) b.setText(c.text);
            else b.setText(c.label);
            b.setTextColor(0xFFFFD27A);
            b.setOnClickListener(v -> {
                hide(activity);
                if (c.action != null) c.action.run();
            });
            buttons.addView(b);
        }
        box.addView(buttons);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = dp(activity, 16);
        activity.addContentView(box, lp);
        DrawerLayout menu = activity.findViewById(R.id.DrawerLayout);
        if (menu != null) new Aside(box).watch(menu);
        return box;
    }

    /**
     * The bar lies in the window over the whole game screen, the menu's drawer with it: the card of a game's first play
     * hid the rows of a menu opened within its 15 seconds. A bar steps aside as soon as the menu slides in, one that comes
     * up over an open menu too, and shows once the menu is closed.
     */
    static final class Aside extends DrawerLayout.SimpleDrawerListener {
        private final View bar;

        Aside(View bar) {
            this.bar = bar;
        }

        void watch(DrawerLayout menu) {
            onDrawerSlide(menu, menu.isDrawerVisible(GravityCompat.START) ? 1 : 0);
            menu.addDrawerListener(this);
            bar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View v) {}

                @Override
                public void onViewDetachedFromWindow(@NonNull View v) {
                    menu.removeDrawerListener(Aside.this);
                }
            });
        }

        @Override
        public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
            bar.setVisibility(slideOffset > 0 ? View.INVISIBLE : View.VISIBLE);
        }
    }

    /** Puts the bar, if one is up, over what came into the window after it ({@link AgvnPausedCover}). */
    static void toFront(Activity activity) {
        View bar = activity.getWindow().getDecorView().findViewWithTag(TAG);
        if (bar != null) bar.bringToFront();
    }

    static boolean isUp(Activity activity) {
        return activity.getWindow().getDecorView().findViewWithTag(TAG) != null;
    }

    static void hide(Activity activity) {
        View bar = activity.getWindow().getDecorView().findViewWithTag(TAG);
        if (bar != null && bar.getParent() instanceof ViewGroup) ((ViewGroup) bar.getParent()).removeView(bar);
    }

    private static TextView text(Activity activity, String s, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(bold ? 16 : 14);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 0, 0, dp(activity, 4));
        return t;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
