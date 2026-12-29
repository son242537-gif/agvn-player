/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * "Phóng to bằng hai ngón" ({@link AgvnZoomView}): where a game's picture is while it is enlarged, what shows at a point,
 * and which fingers move it and which play. Two fingers that slide enlarge and move it. One finger that slides at once
 * moves it too while it is enlarged; one that taps, or stays for {@link #HOLD} ms first, plays as ever. So a finger waits
 * until it shows what it is there for: a game acts as soon as one lands (RPG Maker MV walks there, a story goes on), and
 * the first of two is one too. Two fingers that only tap play (a right click), three always do. Pure Java: MotionEvent's
 * constants only.
 */
final class AgvnZoom {
    static final float MAX = 4;
    /** How long a finger stays before it plays, and how long while nothing is enlarged: only a second one can come then. */
    static final int HOLD = 300, JOIN = 100;
    /** A notch of the wheel is this part of the picture's shorter side: TouchpadView's 100 points of a game 720 high. */
    private static final float NOTCH = 100 / 720f;

    /** Whose an event is. */
    enum To {
        /** Not known yet: the event waits. */
        WAIT,
        /** The game's: it gets what waited, and this one. */
        GAME,
        /** The same, and it was a tap, which is over. */
        TAP,
        /** The picture's: the game never hears of it, nor of what waited. */
        PICTURE
    }

    private static final class Finger {
        /** Where it is; and where it landed, or was at the last event once it moves the picture. */
        float x, y, fromX, fromY;

        Finger(float x, float y) {
            this.x = fromX = x;
            this.y = fromY = y;
        }
    }

    private final float slop;
    private final Map<Integer, Finger> fingers = new LinkedHashMap<>();
    /** What the fingers here are there for; WAIT, GAME or PICTURE. */
    private To now = To.GAME;
    /** The picture's place, how much larger than it the picture is, and where in it the picture's top left corner is. */
    private float width, height, scale = 1, left, top;
    /** Two fingers that slide turn the mouse's wheel, as TouchpadView's do, and enlarge nothing ("Hai ngón như chuột"). */
    boolean wheel;
    /** Between the fingers as the second one landed, how far they went since the last notch, and how many landed. */
    private float midX, midY, rolled;
    private int landed;

    /** {@code slop}: how far a finger that taps may slide. */
    AgvnZoom(float slop) {
        this.slop = slop;
    }

    float scale() {
        return scale;
    }

    float left() {
        return left;
    }

    float top() {
        return top;
    }

    /** The picture's place is this large now. */
    void size(float width, float height) {
        this.width = width;
        this.height = height;
        place(scale, left, top);
    }

    /** The picture back in its place, as large as it. */
    void reset() {
        forget();
        place(1, 0, 0);
    }

    /** What shows at {@code x} of the picture's place: where that is without the zoom. */
    float x(float x) {
        return (x - left) / scale;
    }

    float y(float y) {
        return (y - top) / scale;
    }

    /** The fingers here now. */
    int fingers() {
        return fingers.size();
    }

    /** The most fingers of this touch. */
    int landed() {
        return landed;
    }

    float midX() {
        return midX;
    }

    float midY() {
        return midY;
    }

    /** The notches of the wheel since the last call: over 0 up, for fingers that went down, as on Windows. */
    int notches() {
        int notches = (int) (rolled / (Math.min(width, height) * NOTCH));
        rolled -= notches * Math.min(width, height) * NOTCH;
        return notches;
    }

    /** How long the first finger waits, for {@link #stayed}. */
    int patience() {
        return scale > 1 ? HOLD : JOIN;
    }

    /** {@link #patience} is over: true when one finger waited, which plays from now on. */
    boolean stayed() {
        if (now != To.WAIT || fingers.size() != 1) return false;
        now = To.GAME;
        return true;
    }

    /**
     * A touch event (masked {@code action}) about the finger at {@code index}, with where all its fingers are in the
     * picture's place. Some may hold an on-screen key: only those that landed here count.
     */
    To touch(int action, int index, int[] ids, float[] x, float[] y) {
        if (action == MotionEvent.ACTION_DOWN) forget();
        Set<Integer> here = new HashSet<>();
        for (int i = 0; i < ids.length; i++) {
            here.add(ids[i]);
            Finger f = fingers.get(ids[i]);
            if (f == null) continue;
            f.x = x[i];
            f.y = y[i];
        }
        fingers.keySet().retainAll(here); // one whose end went elsewhere
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                fingers.put(ids[index], new Finger(x[index], y[index]));
                landed++;
                if (fingers.size() == 2) between();
                if (fingers.size() == 1) now = To.WAIT;
                else if (fingers.size() > 2 && now == To.WAIT) now = To.GAME;
                return now;
            case MotionEvent.ACTION_MOVE:
                if (now == To.PICTURE) follow();
                else if (now == To.WAIT && slid()) {
                    now = fingers.size() > 1 || scale > 1 ? To.PICTURE : To.GAME;
                    hold();
                }
                return now;
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_UP:
                boolean last = fingers.remove(ids[index]) != null && fingers.isEmpty();
                To to = last && now == To.WAIT ? To.TAP : now;
                if (last) now = To.GAME;
                return to;
            default: // Android took the touch away
                To had = now == To.WAIT ? To.PICTURE : now;
                forget();
                return had;
        }
    }

    private void forget() {
        landed = 0;
        rolled = 0;
        fingers.clear();
        now = To.GAME;
    }

    private boolean slid() {
        for (Finger f : fingers.values()) if (Math.hypot(f.x - f.fromX, f.y - f.fromY) > slop) return true;
        return false;
    }

    private void between() {
        midX = midY = 0;
        for (Finger f : fingers.values()) {
            midX += f.x / 2;
            midY += f.y / 2;
        }
    }

    /** The fingers have the picture where they are now. */
    private void hold() {
        for (Finger f : fingers.values()) {
            f.fromX = f.x;
            f.fromY = f.y;
        }
    }

    /** What was under the fingers goes with them. */
    private void follow() {
        float x = 0, y = 0, fromX = 0, fromY = 0, span = 0, fromSpan = 0;
        int n = fingers.size();
        if (wheel) {
            for (Finger f : fingers.values()) if (n == 2) rolled += (f.y - f.fromY) / n;
            hold();
            return;
        }
        for (Finger f : fingers.values()) {
            x += f.x / n;
            y += f.y / n;
            fromX += f.fromX / n;
            fromY += f.fromY / n;
        }
        for (Finger f : fingers.values()) {
            span += Math.hypot(f.x - x, f.y - y);
            fromSpan += Math.hypot(f.fromX - fromX, f.fromY - fromY);
        }
        float to = n < 2 || fromSpan < 1 ? scale : clamp(scale * span / fromSpan, 1, MAX);
        place(to, x - (fromX - left) / scale * to, y - (fromY - top) / scale * to);
        hold();
    }

    /** The picture covers its place always: none of its edges comes inside. */
    private void place(float scale, float left, float top) {
        this.scale = scale;
        this.left = clamp(left, width * (1 - scale), 0);
        this.top = clamp(top, height * (1 - scale), 0);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }
}
