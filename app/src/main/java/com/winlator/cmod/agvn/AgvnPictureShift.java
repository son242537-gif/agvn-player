/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.math.Mathf;
import com.winlator.cmod.renderer.ViewTransformation;

/**
 * A Windows game's picture while the Android keyboard is up (moved, so that the pointer shows above the keyboard) or the
 * magnifier is on (enlarged around the pointer), and what shows at a finger then. Touches were read as if the picture stood
 * in its usual place: a tap on "OK" below a name just typed clicked up to half a screen above it, and sent the picture
 * elsewhere with the pointer. Now the renderer notes the numbers it draws with, and touches are read by the same ones.
 *
 * <p>The picture keeps still under a finger: the keyboard's move stays until the keyboard closes, and the magnifier goes on
 * to the pointer once no finger was there for {@link #SETTLE} ms, later than the second tap of two. A mouse, a stick or a
 * finger on "Bàn di chuột" pushes the pointer along, and the picture follows it as before. Called on the UI thread and on
 * the X server's. Pure Java.
 */
public final class AgvnPictureShift {
    public static final int SETTLE = 500;

    /** What the magnifier enlarges the picture around, and the height the keyboard's move is made for. */
    private int x, y, typingY;
    /** How far up the keyboard may move the picture, as a share of its height. */
    private float most = 0.5f;
    private boolean touched;
    /** {ox, oy, sx, sy} as in {@link AgvnFitMath#render}; null while the picture is in its usual place. */
    private float[] drawn;

    /** The picture is about to be drawn, with the pointer at (x, y). */
    public synchronized void pointer(int x, int y) {
        if (touched || x == this.x && y == this.y) return;
        this.x = x;
        this.y = y;
        typingY = y;
    }

    /** A finger or a pen is on the picture. */
    public synchronized void touched() {
        touched = true;
    }

    /** None was for {@link #SETTLE} ms, and the last one left the pointer at (x, y). */
    public synchronized void settled(int x, int y) {
        touched = false;
        this.x = x;
        this.y = y;
    }

    /** The keyboard opened, with the pointer at this height: where the player tapped to type. */
    public synchronized void typing(int y) {
        typingY = y;
    }

    /**
     * The keyboard that opens now covers this share of the screen's height. On a phone held sideways that is more than half:
     * moved half a screen, a field low in the picture just showed its top, and the "OK" below it was out of reach.
     */
    public synchronized void covers(float share) {
        most = Mathf.clamp(share, 0.5f, 0.75f);
    }

    /** How far up the keyboard has a picture of height {@code h} whose field is drawn at height {@code at}. */
    public synchronized float up(float at, int h) {
        return Mathf.clamp(at - h * 0.25f, 0, h * most);
    }

    public synchronized int x() {
        return x;
    }

    public synchronized int y() {
        return y;
    }

    public synchronized int typingY() {
        return typingY;
    }

    /**
     * The renderer draws a point p of the game's screen at p * s + o, where 0 to the screen's width spans the whole view;
     * {@code moved}: the keyboard or the magnifier is why.
     */
    public synchronized void drawn(boolean moved, float ox, float oy, float sx, float sy) {
        drawn = moved ? new float[]{ox, oy, sx, sy} : null;
    }

    /**
     * How far egl.cpp moves a w x h picture, enlarged {@code zoom} times: the pointer comes to the middle, with the keyboard
     * up (which goes before the magnifier) a quarter from the top, and the picture's edges stay outside. Noted as
     * {@link #drawn}; {@code view}: the picture between its black bars, null when it fills the whole view.
     */
    public synchronized float[] centred(ViewTransformation view, float zoom, boolean keyboard, int w, int h) {
        float z = keyboard ? 1 : zoom;
        float left = Mathf.clamp(x * z - w * 0.5f, 0, w * (z - 1));
        float top = keyboard ? up(typingY, h) : Mathf.clamp(y * z - h * 0.5f, 0, h * (z - 1));
        boolean moved = keyboard || z != 1;
        if (view == null) drawn(moved, -left, -top, z, z);
        else drawn(moved, view.sceneOffsetX - left * view.sceneScaleX, view.sceneOffsetY - top * view.sceneScaleY,
                z * view.sceneScaleX, z * view.sceneScaleY);
        return new float[]{left, top};
    }

    /**
     * As {@link #centred} for "Vừa màn hình", in the Vulkan renderer: {@code usual} is {ox, oy, sx, sy} of the window drawn
     * over the view ({@link AgvnFitMath#render}), {@code h} the height of the game's screen. The magnifier leaves the
     * pointer where it is. Noted as {@link #drawn}.
     */
    public synchronized float[] fitted(float[] usual, float zoom, boolean keyboard, int h) {
        float up = keyboard ? up(usual[1] + typingY * usual[3], h) : 0;
        float ox = usual[0] + x * usual[2] * (1 - zoom), oy = usual[1] - up + y * usual[3] * (1 - zoom);
        drawn(keyboard || zoom != 1, ox, oy, usual[2] * zoom, usual[3] * zoom);
        return new float[]{ox, oy, usual[2] * zoom, usual[3] * zoom};
    }

    /** The game's point that shows at (x, y) of the view, both as for {@link #drawn}; null with the picture in its usual place. */
    public synchronized float[] shown(float x, float y) {
        return drawn == null ? null : new float[]{(x - drawn[0]) / drawn[2], (y - drawn[1]) / drawn[3]};
    }
}
