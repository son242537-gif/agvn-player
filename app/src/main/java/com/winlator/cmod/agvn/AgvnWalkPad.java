/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Trái đi, phải xoay" (maintainer's word, 11/12/2026, as the APK ports of 3D games do): while a 3D game holds the
 * cursor, a finger that lands on the left half of the screen, off every control, is a walking stick that grows
 * where it lands; every other finger turns the camera, as before ({@link AgvnLook#finger}). A finger keeps its job
 * from landing to lifting, wherever it is dragged, and one finger walks at a time. While the game shows its cursor
 * (a menu, a dialogue) no stick grows: the left half is touched as always. Pure Java (JVM-testable).
 */
public final class AgvnWalkPad {
    /** The stick's reach at size 1: 120 px of a screen 1080 high, as the ports'. */
    static final float RADIUS_SHARE = 120f / 1080f;
    static final float DEAD_ZONE = 0.12f;
    /** A direction's key goes down when its share of the tilt passes tan(22.5°): eight even ways. */
    static final float AXIS = 0.4142f;
    public static final float MIN_SIZE = 0.5f, MAX_SIZE = 2f;

    private int owner = -1;
    private float centerX, centerY, x, y, travel;
    private long downMs;

    /**
     * A finger landed at ({@code x}, {@code y}) of a screen {@code width} wide, off every control: true when it is
     * the walking stick from now on. {@code on}: the player's setting; {@code locked}: the game holds the cursor.
     */
    public boolean down(int id, float x, float y, int width, boolean on, boolean locked, long nowMs) {
        if (!on || !locked || owner != -1 || width <= 0 || x >= width / 2f) return false;
        owner = id;
        centerX = this.x = x;
        centerY = this.y = y;
        travel = 0;
        downMs = nowMs;
        return true;
    }

    public boolean owns(int id) {
        return owner != -1 && owner == id;
    }

    public boolean held() {
        return owner != -1;
    }

    /** The walking finger moved to ({@code x}, {@code y}). */
    public void move(float x, float y) {
        travel += Math.abs(x - this.x) + Math.abs(y - this.y);
        this.x = x;
        this.y = y;
    }

    /** The finger lifted or was taken away: true when it was a tap (short and still), which clicks where it landed. */
    public boolean up(long nowMs, float slop) {
        boolean tap = owner != -1 && AgvnLookControl.isTap(nowMs - downMs, travel, slop);
        owner = -1;
        return tap;
    }

    public float centerX() {
        return centerX;
    }

    public float centerY() {
        return centerY;
    }

    /** The tilt from where the finger landed: each part -1..1, no longer than 1, (0, 0) inside the dead zone. */
    public float[] tilt(float radius) {
        return tilt(x - centerX, y - centerY, radius);
    }

    static float[] tilt(float dx, float dy, float radius) {
        if (radius <= 0) return new float[] {0, 0};
        float vx = dx / radius, vy = dy / radius, length = (float) Math.hypot(vx, vy);
        if (length < DEAD_ZONE) return new float[] {0, 0};
        if (length > 1f) {
            vx /= length;
            vy /= length;
        }
        return new float[] {vx, vy};
    }

    /** The keys a tilt holds: up, right, down, left (a stick's own order). The screen's y grows downwards. */
    static boolean[] keys(float vx, float vy) {
        float ax = Math.abs(vx), ay = Math.abs(vy);
        boolean sideways = ax > 0 && ax >= ay * AXIS, upright = ay > 0 && ay >= ax * AXIS;
        return new boolean[] {upright && vy < 0, sideways && vx > 0, upright && vy > 0, sideways && vx < 0};
    }

    /** The stick's reach in pixels on a screen {@code height} high, at the player's {@code size}. */
    public static float radius(int height, float size) {
        return RADIUS_SHARE * Math.max(1, height) * Math.max(MIN_SIZE, Math.min(MAX_SIZE, size));
    }

    /** The size at a slider's {@code step} (0..{@link AgvnCameraSettings#STEPS}): 0.5 to 2, 1 at the middle. */
    public static float sizeAt(int step) {
        int s = Math.max(0, Math.min(AgvnCameraSettings.STEPS, step));
        return s == AgvnCameraSettings.MIDDLE ? 1f : (float) Math.pow(2, (s - AgvnCameraSettings.MIDDLE) / 10.0);
    }

    public static int stepOf(float size) {
        double step = AgvnCameraSettings.MIDDLE
                + 10 * Math.log(Math.max(MIN_SIZE, Math.min(MAX_SIZE, size))) / Math.log(2);
        return (int) Math.max(0, Math.min(AgvnCameraSettings.STEPS, Math.round(step)));
    }
}
