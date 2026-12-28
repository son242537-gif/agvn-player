/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import com.winlator.cmod.agvn.sdl.SDLActivity;
import com.winlator.cmod.agvn.sdl.SDLSurface;

/**
 * SDL's picture of an RPG Maker XP/VX/VX Ace game, where a finger is the mouse ({@link AgvnTouchMouse}) and not SDL's
 * touch. What gets here is the game's alone: the on-screen keys and the layout editor take theirs first
 * ({@link AgvnTouchSplit}). A real mouse goes SDL's own way.
 */
final class AgvnRgssSurface extends SDLSurface implements AgvnTouchMouse.Out {
    private final AgvnTouchMouse finger = new AgvnTouchMouse(this);
    private final Runnable release = finger::release;

    AgvnRgssSurface(Context context) {
        super(context);
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        int source = event.getSource(); // the two SDL takes for a mouse
        if (source == InputDevice.SOURCE_MOUSE || source == (InputDevice.SOURCE_MOUSE | InputDevice.SOURCE_TOUCHSCREEN)) {
            return super.onTouch(v, event);
        }
        int action = event.getActionMasked();
        boolean all = action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_CANCEL; // of every finger
        for (int i = all ? 0 : event.getActionIndex(); i < event.getPointerCount(); i++) {
            finger.touch(action, event.getPointerId(i), event.getX(i), event.getY(i), event.getEventTime());
            if (!all) break;
        }
        return true;
    }

    /** As a real mouse: mkxp-z reads no other. Kept on the picture, or SDL takes the mouse for gone. */
    @Override
    public void mouse(int action, float x, float y) {
        int buttons = action == MotionEvent.ACTION_UP ? 0 : MotionEvent.BUTTON_PRIMARY;
        SDLActivity.onNativeMouse(buttons, action, Math.max(0, Math.min(x, mWidth - 1)),
                Math.max(0, Math.min(y, mHeight - 1)), false);
    }

    @Override
    public void releaseIn(long ms) {
        removeCallbacks(release);
        postDelayed(release, ms);
    }
}
