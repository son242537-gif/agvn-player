/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;

/**
 * The dim layer over a game stopped with ⏸ in the menu: "Đang tạm dừng, chạm để chơi tiếp". The picture stood still, every
 * touch was dropped and nothing said why, so it read as a freeze; only the phone's Back button led to the menu and its ▶.
 * The layer lies over the whole screen, the bar at the top too, and takes every touch: none reaches the stopped game, and
 * a tap goes on with it. Only a warning about RAM or heat stays above it, whose buttons work all the same. It steps aside
 * while the menu is open. On the UI thread.
 */
public final class AgvnPausedCover extends DrawerLayout.SimpleDrawerListener {
    private final Activity activity;
    private final Runnable resume;
    private boolean paused;
    /** How far the menu is open, 0 to 1. */
    private float menu;
    private TextView cover; // made at the first pause

    /** {@code resume} does what ▶ in the menu does. */
    public AgvnPausedCover(Activity activity, DrawerLayout drawer, Runnable resume) {
        this.activity = activity;
        this.resume = resume;
        drawer.addDrawerListener(this);
    }

    /** ⏸ or ▶ was pressed, or the game is being closed. */
    public void setPaused(boolean paused) {
        this.paused = paused;
        update();
    }

    /** True while the layer is on screen, taking the touches. */
    public boolean isUp() {
        return up(paused, menu);
    }

    static boolean up(boolean paused, float menu) {
        return paused && menu <= 0f;
    }

    @Override
    public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
        menu = slideOffset;
        update();
    }

    private void update() {
        if (isUp() && cover == null) {
            cover = new TextView(activity);
            cover.setText(R.string.agvn_nc_paused);
            cover.setTextColor(Color.WHITE);
            cover.setTextSize(20);
            cover.setGravity(Gravity.CENTER);
            cover.setBackgroundColor(0x99000000);
            cover.setOnClickListener(v -> resume.run());
            activity.addContentView(cover, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        if (cover != null) cover.setVisibility(isUp() ? View.VISIBLE : View.GONE);
        if (isUp()) AgvnWarningBar.toFront(activity); // one up before the pause: a tap on it went on with the game
    }
}
