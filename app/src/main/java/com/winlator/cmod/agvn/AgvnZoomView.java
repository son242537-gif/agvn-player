/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.CompoundButton;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.XrActivity;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.widget.TouchpadView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * "Phóng to bằng hai ngón" in the menu of every game, to read a PC game's small letters on a phone; off as a game starts.
 * What the game draws on is a view, and Android enlarges any: no engine and no renderer has to know of it. While it is on
 * the game's fingers pass here first: {@link AgvnZoom} says whose they are, and what the game may still get waits here.
 * Android brings a touch to the right point of an enlarged view; TouchpadView, which reads a Windows game's touches and
 * keeps its size, asks {@link #x} and {@link #y}. While it is off, {@link #mouse} may have two fingers. UI thread.
 */
public final class AgvnZoomView {
    private final Activity activity;
    /** While true the fingers are none of the picture's: a menu is open. */
    private final BooleanSupplier away;
    private final AgvnZoom zoom;
    /** The touches come with the window's numbers, else with those of the picture's place. */
    private final boolean inWindow;
    private final View.OnLayoutChangeListener resized = (v, l, t, r, b, ol, ot, or, ob) -> place();
    private final Runnable stayed = this::stayed, lift = this::give;
    /** "Hai ngón như chuột" of a "Chạy nhẹ" game: what gets the wheel and the right button; null while that is off. */
    Mouse mouse;
    private boolean zooms;
    /** What the game draws on, null while two fingers do nothing here. */
    private View game;
    private final List<MotionEvent> held = new ArrayList<>();
    /** The game has the finger of a tap down: what is held ends it. */
    private boolean tapping;
    private Predicate<MotionEvent> rest;

    interface Mouse {
        /** A mouse action of {@link AgvnLightActions}, done at once, at a point of what the game draws on. */
        void at(int action, float x, float y);
    }

    AgvnZoomView(Activity activity, boolean inWindow, BooleanSupplier away) {
        this.activity = activity;
        this.inWindow = inWindow;
        this.away = away;
        zoom = new AgvnZoom(ViewConfiguration.get(activity).getScaledTouchSlop());
    }

    /** The switch in a Windows game's sidebar, below "Kính lúp". */
    public static void attach(XServerDisplayActivity activity) {
        CompoundButton row = activity.findViewById(R.id.SWZoom);
        if (row == null) return;
        if (XrActivity.isEnabled(activity)) row.setVisibility(View.GONE); // a headset shows the picture its own way
        AgvnZoomView zoom = new AgvnZoomView(activity, false, () -> false);
        row.setOnCheckedChangeListener((v, on) -> {
            ((DrawerLayout) activity.findViewById(R.id.DrawerLayout)).closeDrawers();
            zoom.set(on);
            TouchpadView touches = activity.agvnTouchpadView();
            touches.agvnZoom = on ? zoom : null;
            // on "Bàn di chuột" a tap clicks where the pointer is, which may be out of sight: it clicks what it is on
            AgvnTouchMode way = AgvnTouchMode.of(activity.agvnShortcut());
            boolean right = AgvnTouchMode.holdsRight(activity.agvnShortcut());
            if (way == AgvnTouchMode.PAD) touches.setAgvnTouchMode(on ? AgvnTouchMode.TAP : way, right);
        });
    }

    boolean on() {
        return zooms;
    }

    void set(boolean on) {
        if (on == on()) return;
        if (on) {
            game = AgvnShot.game(activity.findViewById(android.R.id.content));
            if (game == null) return;
            zooms = true;
            game.addOnLayoutChangeListener(resized);
            AppUtils.showToast(activity, R.string.agvn_nc_zoom_on);
        } else {
            drop();
            zoom.reset();
            place();
            game.removeOnLayoutChangeListener(resized);
            game = null;
            zooms = false;
        }
    }

    /** Where a touch at {@code x} is on the picture as it is without the zoom. */
    public float x(float x) {
        return on() ? zoom.x(x - side(0)) + side(0) : x;
    }

    public float y(float y) {
        return on() ? zoom.y(y - side(1)) + side(1) : y;
    }

    /** A touch of the game's screen; {@code to}: the way it goes without the zoom. */
    public boolean dispatch(MotionEvent ev, Predicate<MotionEvent> to) {
        int action = ev.getActionMasked(), tool = ev.getToolType(0); // a pen or a mouse has no second finger to wait for
        if (!on() && mouse == null || tool > MotionEvent.TOOL_TYPE_FINGER || !AgvnTouchGroups.isTouch(action)) return to.test(ev);
        if (tapping) give(); // the tap before ends first
        if (!on() && action == MotionEvent.ACTION_DOWN) game = AgvnShot.game(activity.findViewById(android.R.id.content));
        if (game == null) return to.test(ev);
        zoom.wheel = !on();
        if (away.getAsBoolean()) {
            drop();
            return to.test(ev);
        }
        rest = to;
        int[] ids = new int[ev.getPointerCount()];
        float[] x = new float[ids.length], y = new float[ids.length];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = ev.getPointerId(i);
            x[i] = ev.getX(i) - side(0);
            y[i] = ev.getY(i) - side(1);
        }
        zoom.size(game.getWidth(), game.getHeight());
        AgvnZoom.To whose = zoom.touch(action, ev.getActionIndex(), ids, x, y);
        if (whose == AgvnZoom.To.GAME) {
            give();
            return to.test(ev);
        }
        if (whose == AgvnZoom.To.PICTURE) {
            drop();
            if (on()) place();
            else roll(zoom.notches());
        } else if (whose == AgvnZoom.To.TAP && !on() && zoom.landed() == 2) {
            drop();
            mouse.at(AgvnLightActions.RIGHT_CLICK, zoom.midX(), zoom.midY());
        } else if (action != MotionEvent.ACTION_MOVE) {
            if (lands(action) && zoom.fingers() == 1) {
                drop();
                game.postDelayed(stayed, zoom.patience());
            }
            held.add(MotionEvent.obtain(ev));
            if (whose == AgvnZoom.To.TAP) tap();
        }
        return true;
    }

    private void roll(int notches) {
        int way = notches > 0 ? AgvnLightActions.SCROLL_UP : AgvnLightActions.SCROLL_DOWN;
        for (int i = Math.abs(notches); i > 0; i--) mouse.at(way, zoom.midX(), zoom.midY());
    }

    private void stayed() {
        if (away.getAsBoolean()) drop();
        else if (zoom.stayed()) give();
    }

    /** The fingers of a tap go down, and up a moment later: a game may look only once a frame. */
    private void tap() {
        List<MotionEvent> ends = new ArrayList<>(held);
        ends.removeIf(ev -> lands(ev.getActionMasked()));
        held.removeAll(ends);
        give();
        held.addAll(ends);
        tapping = true;
        game.postDelayed(lift, AgvnTouchMouse.HOLD);
    }

    private static boolean lands(int action) {
        return action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN;
    }

    /** What waited goes to the game. */
    private void give() {
        quiet();
        List<MotionEvent> events = new ArrayList<>(held);
        held.clear();
        for (MotionEvent ev : events) {
            rest.test(ev);
            ev.recycle();
        }
    }

    /** The game never hears of what waited, but a finger it has down it hears lift. */
    private void drop() {
        if (tapping) give();
        quiet();
        for (MotionEvent ev : held) ev.recycle();
        held.clear();
    }

    private void quiet() {
        tapping = false;
        game.removeCallbacks(stayed);
        game.removeCallbacks(lift);
    }

    private void place() {
        zoom.size(game.getWidth(), game.getHeight());
        game.setPivotX(0);
        game.setPivotY(0);
        game.setScaleX(zoom.scale());
        game.setScaleY(zoom.scale());
        game.setTranslationX(zoom.left());
        game.setTranslationY(zoom.top());
    }

    /** Where the picture's place begins, across (0) or down (1), in the touches' numbers. */
    private float side(int way) {
        View in = (View) game.getParent(); // none once a page that crashed was taken off the screen
        if (!inWindow || in == null) return 0;
        int[] at = new int[2];
        in.getLocationInWindow(at);
        return at[way] + (way == 0 ? game.getLeft() : game.getTop());
    }
}
