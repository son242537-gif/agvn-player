/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;

/**
 * "Tua nhanh" ({@link AgvnFastForward}) on the screen of a "Chạy nhẹ" game. As long as the game runs fast, a sign at the
 * top right says so ("Đang tua x3"), since a player can forget a locked key; a tap on the sign ends a lock too, also
 * where the keys are hidden. The speed is picked in the menu ({@link #speedRow}) and kept for each game; the lock is
 * not, and ends when the game goes to the background or its keys are edited. UI thread.
 */
final class AgvnFastKey {
    private static final int SIGN_TEXT = 0xFFFFD54F;

    private final AgvnLightTools tools;
    private final AgvnFastForward.Lock lock = new AgvnFastForward.Lock();
    /** How many times as fast, and whether the runner has been told so, by a held key or a locked one. */
    private int speed;
    private boolean on, locked;
    private TextView sign;

    AgvnFastKey(AgvnLightTools tools) {
        this.tools = tools;
        speed = AgvnFastForward.speed(tools.host.fastSpeeds(), tools.prefs.fastSpeed(tools.game));
    }

    /** The key went down or came up. */
    void key(boolean down) {
        lock.key(down, SystemClock.uptimeMillis());
        update();
    }

    /** Back to the game's own speed, however it was made fast. */
    void stop() {
        lock.stop();
        update();
    }

    private void update() {
        if (lock.on() != on) tools.host.fastForward(lock.on() ? speed : 1);
        if (lock.locked() != locked) {
            // minutes of it may draw fewer pictures a second: no slow game for "Tự sửa lỗi"
            if (lock.locked()) tools.slow.stop();
            else tools.slow.start();
            tools.keys.lit = lock.locked() ? AgvnFastForward.BINDING : null;
            tools.keys.invalidate();
        }
        on = lock.on();
        locked = lock.locked();
        if (sign == null && !on) return;
        if (sign == null) sign = makeSign();
        sign.setText(tools.activity.getString(locked ? R.string.agvn_nc_fast_locked : R.string.agvn_nc_fast_on, speed));
        sign.setClickable(locked); // while a finger holds the key, touches there are the game's
        sign.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    private TextView makeSign() {
        float dp = tools.activity.getResources().getDisplayMetrics().density;
        TextView view = new TextView(tools.activity);
        view.setTextSize(13);
        view.setTextColor(SIGN_TEXT);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setGravity(Gravity.CENTER);
        view.setPadding((int) (10 * dp), (int) (5 * dp), (int) (10 * dp), (int) (5 * dp));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(AgvnBarButton.BG_NORMAL);
        bg.setCornerRadius(10 * dp);
        view.setBackground(bg);
        view.setOnClickListener(v -> stop());
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        lp.setMargins(0, (int) (8 * dp), (int) (8 * dp), 0);
        tools.activity.addContentView(view, lp);
        // EasyRPG Player lets go of every key as its window gets the focus back (a dialog, the notifications): told again
        view.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (focused && locked) tools.host.fastForward(speed);
        });
        return view;
    }

    /** "Tốc độ tua" of the menu: shows the speed, and a tap takes the next one the runner has, at once. */
    void speedRow(LinearLayout row) {
        TextView value = new TextView(tools.activity);
        value.setTextSize(16);
        value.setTextColor(SIGN_TEXT);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setText("x" + speed);
        row.addView(value);
        row.setOnClickListener(v -> {
            speed = AgvnFastForward.next(tools.host.fastSpeeds(), speed);
            tools.prefs.setFastSpeed(tools.game, speed);
            value.setText("x" + speed);
            if (on) tools.host.fastForward(speed);
            update();
        });
    }
}
