/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import com.winlator.cmod.R;

/**
 * What the phone shows below the on-screen keys while the game's picture is on the TV ({@link AgvnTvScreen}): a black
 * touchpad that says how it works. It has the focus the picture had, and hands on a real keyboard's and gamepad's keys.
 */
@SuppressLint("ViewConstructor")
final class AgvnTvPad extends TextView implements ViewTreeObserver.OnGlobalFocusChangeListener {
    private final View picture;
    private final AgvnTvPointer pointer;
    private final Runnable stayed;

    AgvnTvPad(Context context, View picture, AgvnTvPointer.Game game) {
        super(context);
        this.picture = picture;
        pointer = new AgvnTvPointer(ViewConfiguration.get(context).getScaledTouchSlop(), game);
        stayed = pointer::stayed;
        setText(R.string.agvn_nc_tv_pad);
        setTextSize(14);
        setTextColor(0xFF8A919E);
        setGravity(Gravity.CENTER);
        setBackgroundColor(Color.BLACK);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
    }

    @SuppressLint("ClickableViewAccessibility") // nothing here is a click of the phone's
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked(), lifts = action == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
        float x = 0, y = 0;
        int fingers = e.getPointerCount() - (lifts >= 0 ? 1 : 0);
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i == lifts) continue;
            x += e.getX(i) / fingers;
            y += e.getY(i) / fingers;
        }
        if (action != MotionEvent.ACTION_MOVE) removeCallbacks(stayed);
        if (action == MotionEvent.ACTION_DOWN) postDelayed(stayed, AgvnTvPointer.STILL);
        pointer.size(picture.getWidth(), picture.getHeight(), getWidth());
        pointer.touch(action, fingers, x, y);
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return picture.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        boolean stick = event.isFromSource(InputDevice.SOURCE_CLASS_JOYSTICK);
        return stick ? picture.dispatchGenericMotionEvent(event) : super.dispatchGenericMotionEvent(event);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(this);
        requestFocus();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(stayed);
        getViewTreeObserver().removeOnGlobalFocusChangeListener(this);
        super.onDetachedFromWindow();
    }

    /** The keyboard of [⌨] is gone, and its field gave the focus to nobody. */
    @Override
    public void onGlobalFocusChanged(View before, View now) {
        if (now == null) requestFocus();
    }
}
