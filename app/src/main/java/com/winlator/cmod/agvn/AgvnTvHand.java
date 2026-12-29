/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/**
 * What {@link AgvnTvPointer} does to the game on the TV ({@link AgvnTvScreen}): a finger's events and a hovering mouse's,
 * as the picture would get them on the phone, and the ring that shows where. UI thread.
 */
final class AgvnTvHand implements AgvnTvPointer.Game {
    /** The ring is out of the picture's way when no finger has moved it for so long. */
    private static final int RING_MS = 3000;

    private final AgvnLightTools.Host host;
    private final View picture;
    /** Around the point, seen on any picture from across a room. */
    final View ring;
    private final Runnable hide, lift = this::lift;
    private long downTime;
    /** A finger is down in the game, there; it is a tap's. */
    private boolean down, tapping;
    private float downX, downY;

    /** {@code screen}: all of the TV. */
    AgvnTvHand(AgvnLightTools.Host host, View picture, FrameLayout screen) {
        this.host = host;
        this.picture = picture;
        int size = Math.max(24, screen.getResources().getDisplayMetrics().heightPixels / 30);
        GradientDrawable look = new GradientDrawable();
        look.setShape(GradientDrawable.OVAL);
        look.setColor(0x99FFFFFF);
        look.setStroke(Math.max(2, size / 8), Color.BLACK);
        ring = new View(screen.getContext());
        ring.setBackground(look);
        ring.setLayoutParams(new FrameLayout.LayoutParams(size, size));
        ring.setVisibility(View.INVISIBLE);
        hide = () -> ring.setVisibility(View.INVISIBLE);
    }

    @Override
    public void moved(float x, float y, boolean pressed) {
        point(x, y);
        send(pressed ? MotionEvent.ACTION_MOVE : MotionEvent.ACTION_HOVER_MOVE, x, y);
    }

    private void point(float x, float y) {
        ring.setTranslationX(x - ring.getLayoutParams().width / 2f);
        ring.setTranslationY(y - ring.getLayoutParams().height / 2f);
        ring.setVisibility(View.VISIBLE);
        ring.removeCallbacks(hide);
        ring.postDelayed(hide, RING_MS);
    }

    @Override
    public void finger(boolean lands, float x, float y) {
        if (lands) lift(); // the tap before ends first
        point(x, y);
        send(lands ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP, x, y);
    }

    @Override
    public void tap(float x, float y) {
        finger(true, x, y);
        tapping = true;
        picture.postDelayed(lift, AgvnTouchMouse.HOLD); // a game may look only once a frame
    }

    private void lift() {
        picture.removeCallbacks(lift);
        if (tapping) end();
    }

    /** No finger stays down in the game: its picture goes back to the phone. */
    void end() {
        if (down) send(MotionEvent.ACTION_UP, downX, downY);
    }

    @Override
    public void mouse(int action, float x, float y) {
        point(x, y);
        host.mouse(action, x, y);
    }

    private void send(int action, float x, float y) {
        if (picture.getParent() == null) return; // the page crashed
        boolean hovers = action == MotionEvent.ACTION_HOVER_MOVE;
        long now = SystemClock.uptimeMillis();
        if (action == MotionEvent.ACTION_DOWN) downTime = now;
        else if (!hovers && !down) return; // it was lifted already
        if (!hovers) down = action != MotionEvent.ACTION_UP;
        if (action == MotionEvent.ACTION_UP) tapping = false;
        downX = x;
        downY = y;
        MotionEvent.PointerProperties by = new MotionEvent.PointerProperties();
        by.toolType = hovers ? MotionEvent.TOOL_TYPE_MOUSE : MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords at = new MotionEvent.PointerCoords();
        at.x = x;
        at.y = y;
        at.pressure = hovers ? 0 : 1;
        MotionEvent event = MotionEvent.obtain(hovers ? now : downTime, now, action, 1, new MotionEvent.PointerProperties[] {by},
                new MotionEvent.PointerCoords[] {at}, 0, 0, 1, 1, 0, 0,
                hovers ? InputDevice.SOURCE_MOUSE : InputDevice.SOURCE_TOUCHSCREEN, 0);
        if (hovers) picture.dispatchGenericMotionEvent(event);
        else picture.dispatchTouchEvent(event);
        event.recycle();
    }
}
