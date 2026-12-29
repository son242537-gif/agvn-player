/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;

/**
 * A finger on the picture of an RPG Maker XP/VX/VX Ace game as the game's left mouse button ({@link AgvnRgssSurface}),
 * for the games whose scripts read the mouse. mkxp-z leaves out the mouse events SDL makes of a touch and gives a game
 * nothing of the touch itself, so a tap did nothing (report of 05/12/2026).
 * <p>One finger at a time, as SDL has it for Ren'Py: it points, presses and drags, and a second one must not throw the
 * pointer across the picture. A game reads the button once a frame, so a press shorter than {@link #HOLD} is let go
 * when that has passed. No key is sent: a tap never confirms by itself.
 * <p>On the main thread only.
 */
final class AgvnTouchMouse {
    /** Milliseconds a press lasts at least: longer than a frame of a slow game. */
    static final int HOLD = 100;

    /** Where the mouse goes. */
    interface Out {
        /** The left button's {@code action} (ACTION_DOWN, ACTION_MOVE, ACTION_UP) at a point of the picture's view. */
        void mouse(int action, float x, float y);

        /** Calls {@link AgvnTouchMouse#release} after {@code ms} milliseconds, in place of a call still to come. */
        void releaseIn(long ms);
    }

    private static final int NONE = -1;
    private final Out out;
    /** The pointer id of the finger that is the mouse. */
    private int finger = NONE;
    /** The button is down for the game: also for a while after a quick tap. */
    private boolean pressed;
    private long pressedAt;
    private float x, y;

    AgvnTouchMouse(Out out) {
        this.out = out;
    }

    /**
     * One finger of a touch event: {@code action} is the event's (masked), {@code id} the pointer's it is about (every
     * pointer's for a move or a cancel) and {@code time} the event's.
     */
    void touch(int action, int id, float x, float y, long time) {
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (action == MotionEvent.ACTION_DOWN) finger = NONE; // a new gesture, however the last one ended
                if (finger != NONE) return;
                release(); // of a tap right before: the game gets two presses
                finger = id;
                pressed = true;
                pressedAt = time;
                send(MotionEvent.ACTION_DOWN, x, y);
                break;
            case MotionEvent.ACTION_MOVE:
                if (id == finger) send(MotionEvent.ACTION_MOVE, x, y);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                if (id != finger) return;
                finger = NONE;
                this.x = x;
                this.y = y;
                if (time - pressedAt < HOLD) out.releaseIn(HOLD - (time - pressedAt));
                else release();
                break;
        }
    }

    /** Lets the button go where the finger last was, unless a finger holds it. */
    void release() {
        if (!pressed || finger != NONE) return;
        pressed = false;
        out.mouse(MotionEvent.ACTION_UP, x, y);
    }

    private void send(int action, float x, float y) {
        this.x = x;
        this.y = y;
        out.mouse(action, x, y);
    }
}
