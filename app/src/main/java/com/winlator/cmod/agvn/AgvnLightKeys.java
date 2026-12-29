/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The on-screen keys of a "Chạy nhẹ" game ({@link AgvnLightLayout}), placed and sized as the Windows controls of the
 * same game type ({@link AgvnLightGeometry}). Several fingers work at once (walk while dashing); a touch that starts
 * outside every key goes to the game. While editing ({@link AgvnLightEditor}), a tap selects a key and a drag moves it.
 */
@SuppressLint("ViewConstructor")
final class AgvnLightKeys extends View {
    /** Gets each binding (KEY_..., MOUSE_...) pressed and released once, however many fingers hold it. */
    interface Sink {
        void press(String binding, boolean down);
    }

    private static final String[] NOTHING = new String[0];

    private final AgvnLightLayout layout;
    private final AgvnLightHold presses;
    private final AgvnLightPainter painter;
    /** Pointer id -> {element index, bindings it presses}. */
    private final SparseArray<Object[]> held = new SparseArray<>();
    /** Bindings whose keys look held with no finger on them ({@link #light}). */
    private final Set<String> lit = new HashSet<>();
    /** The arrow pads have eight directions ({@link AgvnLightTools.Host#eightWay}); a key vibrates as a finger lands on it. */
    boolean eightWay, vibrates;
    private boolean editing, changed;
    /** The player changed a key, or let go of one that was moved. */
    Runnable edited = () -> {};
    private int selected = -1, dragId = -1;
    private float grabDx, grabDy;

    AgvnLightKeys(Context context, AgvnLightLayout layout, Sink sink) {
        super(context);
        painter = new AgvnLightPainter(context);
        this.layout = layout;
        presses = new AgvnLightHold(sink, this::postDelayed, SystemClock::uptimeMillis);
    }

    /** The frames a second the game draws, as last measured ({@link AgvnLightHold#fps}). */
    void gameFps(int fps) {
        presses.fps(fps);
    }

    /**
     * The keys are see-through (the player's opacity, a view alpha): drawn with the alpha in each shape, not into a
     * layer as big as the screen, which Android made at every frame the game drew (120 a second on a 120 Hz screen).
     */
    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        painter.draw(canvas, layout, getWidth(), getHeight(), this::pressedBy, editing ? selected : -1);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (editing) return editTouch(ev);
        int action = ev.getActionMasked(), index = ev.getActionIndex(), id = ev.getPointerId(index);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                float x = ev.getX(index), y = ev.getY(index);
                int i = AgvnLightGeometry.hit(layout.elements, x, y, getWidth(), getHeight());
                if (i < 0) return action != MotionEvent.ACTION_DOWN; // a first touch elsewhere is the game's
                hold(id, i, bindingsAt(i, x, y));
                if (vibrates) AgvnKeyTouch.tick(getContext());
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int p = 0; p < ev.getPointerCount(); p++) {
                    Object[] h = held.get(ev.getPointerId(p));
                    int i = h != null ? (int) h[0] : -1;
                    if (i >= 0 && layout.elements.get(i).pad) hold(ev.getPointerId(p), i, bindingsAt(i, ev.getX(p), ev.getY(p)));
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                Object[] h = held.get(id);
                if (h != null && stays((int) h[0])) presses.latch((int) h[0], (String[]) h[1]);
                hold(id, -1, NOTHING);
                held.remove(id);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                lift();
                break;
            default:
                break;
        }
        return true;
    }

    /** What a touch at (x, y) on key {@code i} presses: the pad's direction (none at its centre), or the button's keys. */
    private String[] bindingsAt(int i, float x, float y) {
        AgvnLightLayout.Element e = layout.elements.get(i);
        List<String> out = new ArrayList<>();
        if (e.pad) {
            for (int part : AgvnLightGeometry.padParts(e, x, y, getWidth(), getHeight(), eightWay && !e.fourWay))
                if (part < e.bindings.length) out.add(e.bindings[part]);
        } else {
            out.addAll(Arrays.asList(e.bindings));
        }
        out.removeIf("NONE"::equals);
        return out.toArray(NOTHING);
    }

    /** Key {@code i} is a button with "Giữ". */
    private boolean stays(int i) {
        return !layout.elements.get(i).pad && layout.elements.get(i).toggle;
    }

    /** Pointer {@code id} now holds {@code bindings} of key {@code element} (-1: nothing): releases the old, presses the new. */
    private void hold(int id, int element, String[] bindings) {
        Object[] old = held.get(id);
        if (element >= 0) held.put(id, new Object[]{element, bindings});
        presses.change(old != null ? (String[]) old[1] : NOTHING, bindings, element < 0);
        invalidate();
    }

    /** Every finger lets go of its key, without a tap: one with "Giữ" stays as it was. */
    private void lift() {
        for (int i = held.size() - 1; i >= 0; i--) hold(held.keyAt(i), -1, NOTHING);
        held.clear();
        presses.flush();
    }

    /** Lets go of every key, as when the game goes to the background with a finger still down, or its menu opens. */
    void releaseAll() {
        lift();
        presses.unlatch();
        invalidate();
    }

    /** A dialog, another app or the notifications: the engines forget the keys that are down, so a lit one would lie. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) releaseAll();
    }

    private String[] pressedBy(int element) {
        for (int i = 0; i < held.size(); i++) {
            Object[] h = held.valueAt(i);
            if ((int) h[0] == element && ((String[]) h[1]).length > 0) return (String[]) h[1];
        }
        if (presses.latched(element).length > 0) return presses.latched(element);
        for (String b : layout.elements.get(element).bindings) if (lit.contains(b)) return new String[]{b};
        return NOTHING;
    }

    /** The keys of {@code binding} look held from now on, or no more: a locked "Tua nhanh", "Tự chạy" while it is on. */
    void light(String binding, boolean on) {
        if (on) lit.add(binding);
        else lit.remove(binding);
        invalidate();
    }

    /** Edit mode: keys only change (the game gets nothing); returns to play with {@code false}. */
    void setEditing(boolean on) {
        releaseAll();
        editing = on;
        changed = false;
        selected = -1;
        dragId = -1;
        invalidate();
    }

    /** True when an edit changed a key ({@link AgvnLightEditor}) or moved one. */
    boolean changed() {
        return changed;
    }

    /** The editor changed the keys: redraws. */
    void markChanged() {
        changed = true;
        invalidate();
        edited.run();
    }

    /** "Hoàn tác" put other keys here; {@code changed}: not yet those the editing began with. */
    void restored(boolean changed) {
        this.changed = changed;
        select(-1);
    }

    /** The key being edited, or -1. */
    int selected() {
        return selected;
    }

    /** Selects key {@code i} (-1: none), e.g. one just added, so the tools act on it. */
    void select(int i) {
        selected = i >= 0 && i < layout.elements.size() ? i : -1;
        invalidate();
    }

    private boolean editTouch(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            selected = AgvnLightGeometry.hit(layout.elements, ev.getX(), ev.getY(), getWidth(), getHeight());
            dragId = selected >= 0 ? ev.getPointerId(0) : -1;
            if (selected >= 0) {
                AgvnLightLayout.Element e = layout.elements.get(selected);
                grabDx = ev.getX() - e.x * getWidth();
                grabDy = ev.getY() - e.y * getHeight();
            }
            invalidate();
        } else if (action == MotionEvent.ACTION_MOVE && dragId >= 0) {
            int p = ev.findPointerIndex(dragId);
            // the key under the finger went (another finger pressed "Xóa"): nothing to move, where it once crashed
            if (p < 0 || selected < 0 || selected >= layout.elements.size()) return true;
            float[] at = AgvnLightGeometry.moved(ev.getX(p), ev.getY(p), grabDx, grabDy, getWidth(), getHeight());
            AgvnLightLayout.Element e = layout.elements.get(selected);
            e.x = at[0];
            e.y = at[1];
            changed = true;
            invalidate();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            dragId = -1;
            edited.run();
        }
        return true;
    }
}
