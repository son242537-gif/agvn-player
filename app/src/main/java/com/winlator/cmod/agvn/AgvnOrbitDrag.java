/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Kéo để xoay" ({@link AgvnCameraSettings#drag}): a finger's drag as a mouse drag with a button held, for a game that
 * turns its camera while a mouse button is down and does not hold the cursor (an orbit camera around a character).
 * A touch was sent as the cursor at the finger: the camera could turn only as far as the screen is wide, and each new
 * touch put the cursor back under the finger with the button going down at the same moment, so the game turned the
 * camera back by the way the cursor had come (maintainer, 04/12/2026). Here the cursor goes to the finger first, with
 * no button; once the finger has moved past a tap's reach the button goes down where the cursor is, and the finger's
 * movement goes to the game as the mouse's movement ({@link AgvnLook}), not as a place; the button comes up with the
 * finger. A finger that did not move is a tap, clicked as before. Pure Java: what to do, not the doing.
 */
final class AgvnOrbitDrag {
    private boolean armed, down, press;
    private float travel, waitX, waitY;

    /** A finger went down: a new drag may start, unless one is under way (a second finger). */
    synchronized void fingerDown() {
        if (down) return;
        armed = false;
        travel = waitX = waitY = 0;
    }

    /** The cursor is where the drag starts (at the finger, or where it was for a camera zone): moves count from now. */
    synchronized void arm() {
        armed = true;
    }

    /**
     * The finger moved (dx, dy) pixels; {@code slop}: the farthest a tap moves. The movement to turn the camera by,
     * what waited included, or null while it is still a tap or the cursor is not placed yet.
     */
    synchronized float[] move(float dx, float dy, float slop) {
        travel += Math.abs(dx) + Math.abs(dy);
        waitX += dx;
        waitY += dy;
        if (!armed || travel <= slop) return null;
        if (!down) down = press = true;
        float[] by = {waitX, waitY};
        waitX = waitY = 0;
        return by;
    }

    /** True once per drag, before its first turn: the button goes down now. */
    synchronized boolean takePress() {
        boolean p = press;
        press = false;
        return p;
    }

    /** The finger lifted or the touch was taken away: true when the button is down and comes up now. */
    synchronized boolean end() {
        boolean was = down;
        down = press = armed = false;
        travel = waitX = waitY = 0;
        return was;
    }

    synchronized boolean dragging() {
        return down;
    }
}
