/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;
import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.widget.InputControlsView;
import com.winlator.cmod.widget.TouchpadView;
import com.winlator.cmod.xserver.XServer;

/**
 * The walking stick of "Trái đi, phải xoay" ({@link AgvnWalkPad}) on the controls' view: it takes the finger before
 * the touchpad does, so that finger never turns the camera, holds the keys of the layout's own walking stick (W A S D
 * when the layout has none, a gamepad's left stick when that is what the layout's stick is), and draws itself where
 * the finger landed. Called by InputControlsView on the UI thread.
 */
public final class AgvnWalkTouch {
    private static final Binding[] WASD = {Binding.KEY_W, Binding.KEY_D, Binding.KEY_S, Binding.KEY_A};

    private final InputControlsView view;
    private final AgvnWalkPad pad = new AgvnWalkPad();
    private final boolean[] held = new boolean[4];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Binding[] bindings = WASD;
    private boolean told;

    public AgvnWalkTouch(InputControlsView view) {
        this.view = view;
    }

    /** A finger landed off every control: true when it walks from now on (the touchpad is not told of it). */
    public boolean down(int id, float x, float y) {
        XServer xServer = view.getXServer();
        if (xServer == null) return false;
        AgvnCameraSettings s = xServer.agvnLook.settings();
        boolean locked = xServer.agvnMouseLook.locked();
        if (!pad.down(id, x, y, view.getWidth(), s.walk, locked, SystemClock.uptimeMillis())) return false;
        bindings = bindings(view.getProfile());
        if (!told) {
            told = true;
            AgvnSessionLog.event("Trái đi, phải xoay: ngón ở nửa trái thành cần đi (" + bindings[0] + " " + bindings[3]
                    + " " + bindings[2] + " " + bindings[1] + "), các ngón khác xoay camera");
        }
        redraw();
        return true;
    }

    /** True when {@code id} is the walking finger: it moved to (x, y). */
    public boolean move(int id, float x, float y) {
        if (!pad.owns(id)) return false;
        redraw();
        pad.move(x, y);
        float[] tilt = pad.tilt(radius());
        if (bindings[0].isGamepad()) {
            view.handleStickInput(bindings[0], tilt[0], tilt[1]);
        } else {
            boolean[] keys = AgvnWalkPad.keys(tilt[0], tilt[1]);
            for (int i = 0; i < 4; i++) key(i, keys[i]);
        }
        redraw();
        return true;
    }

    /** True when {@code id} was the walking finger: its keys come up, and a tap clicks where it landed. */
    public boolean up(int id) {
        if (!pad.owns(id)) return false;
        float slop = Math.max(8, Math.min(view.getWidth(), view.getHeight()) / 40f);
        float x = pad.centerX(), y = pad.centerY();
        boolean tap = pad.up(SystemClock.uptimeMillis(), slop);
        letGo();
        TouchpadView touchpad = view.getTouchpadView();
        if (tap && touchpad != null) touchpad.agvnTapAt(x, y);
        return true;
    }

    /** The touches were taken away (the sidebar, the editor, the controls hidden): nothing stays held. */
    public void release() {
        if (!pad.held()) return;
        pad.up(0, -1);
        letGo();
    }

    public void draw(Canvas canvas) {
        if (!pad.held()) return;
        float r = radius(), cx = pad.centerX(), cy = pad.centerY();
        float[] tilt = pad.tilt(r);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, r * 0.04f));
        paint.setColor(0x66ffffff);
        canvas.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55ffffff);
        canvas.drawCircle(cx + tilt[0] * r, cy + tilt[1] * r, r * 0.45f, paint);
    }

    private void letGo() {
        if (bindings[0].isGamepad()) view.handleStickInput(bindings[0], 0f, 0f);
        else for (int i = 0; i < 4; i++) key(i, false);
        redraw();
    }

    private void key(int i, boolean down) {
        if (held[i] == down) return;
        held[i] = down;
        view.handleInputEvent(bindings[i], down);
    }

    private float radius() {
        XServer xServer = view.getXServer();
        float size = xServer != null ? xServer.agvnLook.settings().walkSize : 1f;
        return AgvnWalkPad.radius(view.getHeight(), size);
    }

    private void redraw() {
        float r = radius() * 1.6f;
        view.invalidate((int) (pad.centerX() - r), (int) (pad.centerY() - r), (int) (pad.centerX() + r) + 1,
                (int) (pad.centerY() + r) + 1);
    }

    /** The four keys of the layout's first stick that is not the mouse (the player's own keys); else W A S D. */
    static Binding[] bindings(ControlsProfile profile) {
        if (profile == null) return WASD;
        for (ControlElement e : profile.getElements()) {
            if (e.getType() != ControlElement.Type.STICK) continue;
            Binding[] four = {e.getBindingAt(0), e.getBindingAt(1), e.getBindingAt(2), e.getBindingAt(3)};
            boolean keys = true, pad = four[0].isGamepad();
            for (Binding b : four) keys &= b.isKeyboard();
            if (keys || pad) return four;
        }
        return WASD;
    }
}
