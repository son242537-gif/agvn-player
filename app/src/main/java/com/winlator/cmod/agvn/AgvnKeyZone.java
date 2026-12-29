/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.inputcontrols.Binding;

/**
 * Where an on-screen control of a Windows game takes a finger, in pixels of the controls' view. It was its drawing and
 * no more: a finger just beside a key clicked in the game under it. A key, a stick and a cross now also take the finger
 * that lands a little outside, by the margin of the "Chạy nhẹ" keys ({@link AgvnLightGeometry#SLACK}), where nothing
 * else is drawn; of keys side by side the nearest one takes it. A finger may slide from a key onto another of the same
 * cross or group. Pure Java (JVM-testable); {@link AgvnKeyTouch} makes one of each control.
 */
final class AgvnKeyZone {
    /** A button; a stick or a cross; a strip of letters or a camera zone, with no edge to miss and so no margin. */
    enum Kind { KEY, PAD, AREA }

    /** A sliding finger presses the next key this well inside it, as a share of the key's half size, not at its rim. */
    static final float WELL_IN = 0.7f;
    /** Keys of one group lie within this many half sizes, centre to centre (the four letters on a 4:3 tablet: 4.2). */
    static final float GROUP = 5f;

    final int x, y, halfWidth, halfHeight;
    /** Drawn round: a button's circle, a stick. */
    final boolean round;
    final Kind kind;
    /** A plain button, held as long as the finger: not a switch, not one that turns the camera or moves the mouse. */
    final boolean slides;
    private final int cross;

    AgvnKeyZone(int x, int y, int halfWidth, int halfHeight, boolean round, Kind kind, boolean slides,
                Binding... bindings) {
        this.x = x;
        this.y = y;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.round = round;
        this.kind = kind;
        this.slides = slides;
        this.cross = cross(bindings);
    }

    /** Which of {@code keys} a finger landing at (px, py) takes hold of; null: a control another finger holds. */
    static boolean[] under(AgvnKeyZone[] keys, float px, float py) {
        boolean[] takes = new boolean[keys.length];
        boolean over = false, on = false;
        for (int i = 0; i < keys.length; i++)
            if (keys[i] != null && keys[i].kind != Kind.KEY && keys[i].box(px, py)) takes[i] = over = true;
        int nearest = -1;
        for (int i = 0; i < keys.length; i++) {
            AgvnKeyZone k = keys[i];
            if (k == null || takes[i]) continue;
            boolean box = k.kind == Kind.KEY && k.box(px, py); // with the corners around a round key
            if (!box && (over || k.kind == Kind.AREA || !k.within(px, py, AgvnLightGeometry.SLACK))) continue;
            float away = k.distance(px, py);
            if (box && away == 0) takes[i] = on = true; // two keys drawn over each other: both, as ever
            else if (nearest < 0 || away <= keys[nearest].distance(px, py)) nearest = i;
        }
        if (!on && nearest >= 0) takes[nearest] = true;
        return takes;
    }

    /** True when a finger holding {@code keys[from]} is on {@code keys[to]} of the same cross or group, at (px, py). */
    static boolean slid(AgvnKeyZone[] keys, int from, int to, float px, float py) {
        AgvnKeyZone a = keys[from], b = keys[to];
        if (from == to || !a.slides || !b.slides || a.box(px, py) || !b.within(px, py, WELL_IN)) return false;
        return a.cross != 0 || b.cross != 0 ? a.cross == b.cross : sameGroup(keys, from, to);
    }

    /** True when {@code to} is reached from {@code from} over keys that each lie next to the one before. */
    private static boolean sameGroup(AgvnKeyZone[] keys, int from, int to) {
        boolean[] in = new boolean[keys.length];
        in[from] = true;
        for (boolean more = true; more && !in[to]; ) {
            more = false;
            for (int i = 0; i < keys.length; i++) for (int j = 0; j < keys.length; j++)
                if (in[i] && !in[j] && keys[i].nextTo(keys[j])) in[j] = more = true;
        }
        return in[to];
    }

    /** Two plain keys of one size, round or square, beside each other: a gamepad's letters; no column of Esc, Tab. */
    private boolean nextTo(AgvnKeyZone other) {
        return other.slides && cross == 0 && other.cross == 0 && round == other.round && halfWidth == halfHeight
                && halfWidth == other.halfWidth && halfHeight == other.halfHeight
                && Math.hypot(x - other.x, y - other.y) <= halfWidth * GROUP;
    }

    /** The direction keys a button's keys all are: 1 arrows, 2 the number pad, 3 a gamepad's cross; else 0. */
    private static int cross(Binding... bindings) {
        int cross = 0;
        for (Binding b : bindings) {
            if (b == Binding.NONE) continue;
            int its = arrow(b);
            if (its == 0 || (cross != 0 && its != cross)) return 0;
            cross = its;
        }
        return cross;
    }

    private static int arrow(Binding b) {
        switch (b) {
            case KEY_UP: case KEY_RIGHT: case KEY_DOWN: case KEY_LEFT:
                return 1;
            case KEY_KP_1: case KEY_KP_2: case KEY_KP_3: case KEY_KP_4:
            case KEY_KP_6: case KEY_KP_7: case KEY_KP_8: case KEY_KP_9:
                return 2;
            case GAMEPAD_DPAD_UP: case GAMEPAD_DPAD_RIGHT: case GAMEPAD_DPAD_DOWN: case GAMEPAD_DPAD_LEFT:
                return 3;
            default:
                return 0;
        }
    }

    /** In the box around the drawing, as ControlElement.containsPoint has it. */
    private boolean box(float px, float py) {
        int ix = (int) (px + 0.5f), iy = (int) (py + 0.5f);
        return ix >= x - halfWidth && ix < x + halfWidth && iy >= y - halfHeight && iy < y + halfHeight;
    }

    /** In the drawing made {@code share} times its size. */
    private boolean within(float px, float py, float share) {
        float dx = Math.abs(px - x), dy = Math.abs(py - y);
        return round ? Math.hypot(dx, dy) <= halfWidth * share : dx <= halfWidth * share && dy <= halfHeight * share;
    }

    /** From the drawing's edge; 0 on it. */
    private float distance(float px, float py) {
        float dx = Math.abs(px - x), dy = Math.abs(py - y);
        if (round) return Math.max(0, (float) Math.hypot(dx, dy) - halfWidth);
        return (float) Math.hypot(Math.max(0, dx - halfWidth), Math.max(0, dy - halfHeight));
    }
}
