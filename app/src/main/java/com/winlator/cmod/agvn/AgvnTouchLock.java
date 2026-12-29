/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.winlator.cmod.R;

/**
 * "Khóa chạm", from the menu of a game, Windows or "Chạy nhẹ": the game goes on (a story reading itself, a gamepad) and
 * no finger reaches it or the app's keys and bars, whose phone can be carried or laid down. The way out is always on
 * the screen, so that it does not read as a freeze: a line at the top centre says what to do, and holding it for
 * {@value #HOLD} ms unlocks; any touch and the phone's Back button light it up again. The lock ends with the game. A
 * warning about RAM or heat may come above it and works. On the UI thread.
 */
@SuppressLint("ViewConstructor")
public final class AgvnTouchLock extends FrameLayout {
    /** Longer than a palm or a pocket brushes over the line. */
    static final int HOLD = 800;
    private static final int BRIGHT_MS = 4000;
    private static final float DIM = 0.45f;

    private final TextView line;
    private final Holding holding = new Holding();
    private final Runnable open = this::open, dim = this::dim;
    /** Held long enough: the cover goes as the finger lifts, so that the game gets no half of its touch. */
    private boolean opened;

    private AgvnTouchLock(Activity activity) {
        super(activity);
        setFocusable(false); // a gamepad and a keyboard still play
        float dp = getResources().getDisplayMetrics().density;
        line = new TextView(activity);
        line.setTextColor(Color.WHITE);
        line.setTextSize(15);
        line.setGravity(Gravity.CENTER);
        line.setMinHeight((int) (48 * dp));
        line.setPadding((int) (18 * dp), (int) (6 * dp), (int) (18 * dp), (int) (6 * dp));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6121216);
        bg.setStroke(Math.max(1, (int) dp), 0xFF454850);
        bg.setCornerRadius(24 * dp);
        line.setBackground(bg);
        line.setOnClickListener(v -> remove()); // a screen reader's double tap; a finger's touches stay with the cover
        line.setFocusable(false);
        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        int side = (int) (16 * dp);
        lp.setMargins(side, (int) (10 * dp), side, 0);
        addView(line, lp);
    }

    /** Locks the game on screen. */
    static void lock(Activity activity) {
        if (of(activity) != null) return;
        AgvnTouchLock lock = new AgvnTouchLock(activity);
        activity.addContentView(lock, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        AgvnWarningBar.toFront(activity);
        lock.light();
    }

    /** True while the screen is locked. */
    static boolean on(Activity activity) {
        return of(activity) != null;
    }

    /** The phone's Back button: true when the lock took it, to show the way out in place of the menu. */
    public static boolean back(Activity activity) {
        AgvnTouchLock lock = of(activity);
        if (lock != null) lock.light();
        return lock != null;
    }

    private static AgvnTouchLock of(Activity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        for (int i = content != null ? content.getChildCount() - 1 : -1; i >= 0; i--)
            if (content.getChildAt(i) instanceof AgvnTouchLock) return (AgvnTouchLock) content.getChildAt(i);
        return null;
    }

    private void light() {
        line.setText(opened ? R.string.agvn_nc_lock_off : R.string.agvn_nc_lock_how);
        line.animate().cancel();
        line.setAlpha(1f);
        removeCallbacks(dim);
        postDelayed(dim, BRIGHT_MS);
    }

    private void dim() {
        if (!holding.on()) line.animate().alpha(DIM).setDuration(400).start();
    }

    private void open() {
        opened = true;
        light();
    }

    private void remove() {
        if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        return true;
    }

    @SuppressLint("ClickableViewAccessibility") // the line has a click of its own
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (opened) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) post(this::remove);
            return true;
        }
        boolean before = holding.on();
        float x = event.getX(), y = event.getY();
        holding.touch(action, x >= line.getLeft() && x < line.getRight() && y >= line.getTop() && y < line.getBottom());
        if (action == MotionEvent.ACTION_DOWN) light();
        if (holding.on() == before) return true;
        removeCallbacks(open);
        if (holding.on()) {
            line.setText(R.string.agvn_nc_lock_keep);
            postDelayed(open, HOLD);
        } else {
            light(); // let go too soon: what to do, again
        }
        return true;
    }

    /** One finger that landed on the line and has not left it since; a second one is a palm, or a hand carrying it. */
    static final class Holding {
        private boolean on;

        void touch(int action, boolean onLine) {
            if (action == MotionEvent.ACTION_DOWN) on = onLine;
            else if (action != MotionEvent.ACTION_MOVE || !onLine) on = false;
        }

        boolean on() {
            return on;
        }
    }
}
