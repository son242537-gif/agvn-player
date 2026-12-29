/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;

/**
 * The phone as the touchpad of a game whose picture is on the TV ({@link AgvnTvScreen}): the player looks at the TV and
 * not at the finger, so a finger that slides moves a pointer there, one that taps taps where the pointer is, and one that
 * stays for {@link #STILL} ms before it slides drags in the game. Two fingers are a mouse's, as in a Windows game: a tap is
 * the right button, a slide the wheel. Pure Java: MotionEvent's constants only.
 */
final class AgvnTvPointer {
    static final int STILL = AgvnZoom.HOLD;
    /** A notch of the wheel is this part of the picture's height, as {@link AgvnZoom}'s. */
    private static final float NOTCH = 100 / 720f;

    /** What the game gets, at points of its picture on the TV. */
    interface Game {
        /** The pointer is here now; {@code pressed}: it drags. */
        void moved(float x, float y, boolean pressed);

        /** A finger lands ({@code down}) or lifts. */
        void finger(boolean down, float x, float y);

        void tap(float x, float y);

        /** A mouse action of {@link AgvnLightActions}. */
        void mouse(int action, float x, float y);
    }

    private final float slop;
    private final Game game;
    private float width, height, speed = 1;
    /** The pointer; below 0: nowhere yet, it starts at the middle. */
    private float x = -1, y = -1;
    /** Where the fingers were at the last event, all of them together, and how far they slid since the last notch. */
    private float lastX, lastY, rolled;
    /** The most fingers of this touch, and whether it slid; it holds something in the game. */
    private int most;
    private boolean slid, holding;

    /** {@code slop}: how far a finger that taps may slide. */
    AgvnTvPointer(float slop, Game game) {
        this.slop = slop;
        this.game = game;
    }

    /** The picture's size on the TV; from side to side of the phone, {@code pad} wide, is from side to side of it. */
    void size(float width, float height, float pad) {
        this.width = width;
        this.height = height;
        speed = pad > 0 ? width / pad : 1;
        if (x < 0) {
            x = width / 2;
            y = height / 2;
        }
        x = Math.min(x, width);
        y = Math.min(y, height);
    }

    /** {@code fingers} on the phone after this event, in the middle of ({@code atX}, {@code atY}). */
    void touch(int action, int fingers, float atX, float atY) {
        if (action == MotionEvent.ACTION_DOWN) {
            if (holding) game.finger(false, x, y); // an end that never came
            most = 1;
            slid = holding = false;
        } else if (action == MotionEvent.ACTION_POINTER_DOWN && !holding) {
            most = Math.max(most, fingers);
            slid = false;
            rolled = 0;
        } else if (action == MotionEvent.ACTION_MOVE) {
            slide(atX, atY);
            return;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (holding) game.finger(false, x, y);
            else if (action == MotionEvent.ACTION_UP && !slid && most == 1) game.tap(x, y);
            else if (action == MotionEvent.ACTION_UP && !slid && most == 2) game.mouse(AgvnLightActions.RIGHT_CLICK, x, y);
            holding = false;
            most = 0;
        }
        lastX = atX; // a finger more or less moves their middle, and nothing else
        lastY = atY;
    }

    private void slide(float atX, float atY) {
        float dx = atX - lastX, dy = atY - lastY;
        if (!slid && Math.hypot(dx, dy) < slop) return;
        lastX = atX;
        lastY = atY;
        if (!slid) { // the way it took to tell a slide from a tap is not the pointer's
            slid = true;
            return;
        }
        if (most > 1) {
            rolled += dy * speed;
            float notch = height * NOTCH;
            for (; Math.abs(rolled) >= notch; rolled -= Math.signum(rolled) * notch)
                game.mouse(rolled > 0 ? AgvnLightActions.SCROLL_UP : AgvnLightActions.SCROLL_DOWN, x, y);
            return;
        }
        x = Math.max(0, Math.min(width, x + dx * speed));
        y = Math.max(0, Math.min(height, y + dy * speed));
        game.moved(x, y, holding);
    }

    /** {@link #STILL} ms after the first finger landed. */
    void stayed() {
        if (most != 1 || slid || holding) return;
        holding = true;
        game.finger(true, x, y);
    }
}
