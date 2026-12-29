/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Moves the HUD of a "Chạy nhẹ" game with a finger, as the one of Windows games: a drag takes it along, a tap goes on to
 * the game beneath it ({@link AgvnTapThrough}). Its place is kept for all these games as a share of the free screen, so it
 * is at the same side on an upright screen or another phone, and stays there as its line grows. UI thread; the static
 * methods are pure Java.
 */
final class AgvnLightHudDrag implements View.OnTouchListener {
    /** A press up to this long (ms) is a tap. */
    private static final long TAP = 300;

    private final View hud;
    private final AgvnLightPrefs prefs;
    /** While true the finger moves the enlarged picture ({@link AgvnZoomView}), not the HUD. */
    private final BooleanSupplier zoomed;
    /** Across and down, 0 to 1; null: where the HUD was put. */
    private float[] at;
    private MotionEvent down;
    private float left, top;
    private boolean dragging;

    /** {@code hud} is in its parent already. */
    @SuppressLint("ClickableViewAccessibility") // it has no click: the tap is the game's
    AgvnLightHudDrag(View hud, AgvnLightPrefs prefs, BooleanSupplier zoomed) {
        this.hud = hud;
        this.prefs = prefs;
        this.zoomed = zoomed;
        at = read(prefs.hudAt());
        hud.setOnTouchListener(this);
        View.OnLayoutChangeListener place = (v, l, t, r, b, ol, ot, or, ob) -> place();
        hud.addOnLayoutChangeListener(place); // its line has another length
        ((View) hud.getParent()).addOnLayoutChangeListener(place); // the screen has another shape
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View v, MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (zoomed.getAsBoolean()) return false;
            down = MotionEvent.obtain(ev);
            left = hud.getX();
            top = hud.getY();
            dragging = false;
            return true;
        }
        if (down == null) return false;
        float dx = ev.getRawX() - down.getRawX(), dy = ev.getRawY() - down.getRawY();
        if (action == MotionEvent.ACTION_MOVE) {
            dragging |= Math.hypot(dx, dy) > ViewConfiguration.get(hud.getContext()).getScaledTouchSlop();
            if (!dragging) return true;
            View screen = (View) hud.getParent();
            at = new float[]{share(left + dx, screen.getWidth() - hud.getWidth()),
                    share(top + dy, screen.getHeight() - hud.getHeight())};
            place();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (dragging) prefs.setHudAt(write(at));
            else if (action == MotionEvent.ACTION_UP && ev.getEventTime() - ev.getDownTime() < TAP)
                AgvnTapThrough.pass(hud, down, ev);
            down.recycle();
            down = null;
        }
        return true;
    }

    private void place() {
        if (at == null || hud.getWidth() == 0) return;
        View screen = (View) hud.getParent();
        if (screen == null) return;
        hud.setX(at[0] * Math.max(0, screen.getWidth() - hud.getWidth()));
        hud.setY(at[1] * Math.max(0, screen.getHeight() - hud.getHeight()));
    }

    /** Where {@code start} is in {@code room}, the pixels the HUD can move: 0 to 1. */
    static float share(float start, float room) {
        return room <= 0 ? 0 : AgvnLightLayout.clamp(start / room, 0f, 1f);
    }

    static String write(float[] at) {
        return String.format(Locale.ROOT, "%.4f,%.4f", at[0], at[1]);
    }

    /** What {@link #write} wrote; null for anything else. */
    static float[] read(String text) {
        String[] parts = text != null ? text.split(",") : new String[0];
        if (parts.length != 2) return null;
        try {
            float x = Float.parseFloat(parts[0]), y = Float.parseFloat(parts[1]);
            return x >= 0 && x <= 1 && y >= 0 && y <= 1 ? new float[]{x, y} : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
