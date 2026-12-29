/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.graphics.Rect;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;

import java.util.ArrayList;
import java.util.List;

/**
 * The fingers on the on-screen controls of a Windows game, by {@link AgvnKeyZone}: which controls a finger takes hold of
 * as it lands, and the key it slides on to. Called by InputControlsView on the UI thread.
 */
public final class AgvnKeyTouch {
    /** How long a key vibrates when that is on: a tick; the 50 ms it was ran on into the next key. */
    private static final int TICK_MS = 20;

    private AgvnKeyTouch() {}

    /** The controls that take a finger landing at (x, y), of those that no other finger holds. */
    public static List<ControlElement> under(List<ControlElement> controls, float x, float y) {
        AgvnKeyZone[] zones = new AgvnKeyZone[controls.size()];
        for (int i = 0; i < zones.length; i++) if (controls.get(i).agvnHeldBy(-1)) zones[i] = zone(controls.get(i));
        boolean[] takes = AgvnKeyZone.under(zones, x, y);
        List<ControlElement> under = new ArrayList<>(2);
        for (int i = 0; i < takes.length; i++) if (takes[i]) under.add(controls.get(i));
        return under;
    }

    /** Finger {@code id} moved to (x, y): true when it went from its key to another one, which it now holds instead. */
    public static boolean slide(List<ControlElement> controls, int id, float x, float y) {
        int from = -1, to = -1;
        for (int i = 0; i < controls.size(); i++) {
            ControlElement e = controls.get(i);
            if (!e.agvnSlides()) continue;
            if (e.agvnHeldBy(id)) from = i;
            else if (e.agvnHeldBy(-1) && e.containsPoint(x, y)) to = i;
        }
        if (from < 0 || to < 0) return false; // nearly every move ends here
        AgvnKeyZone[] zones = new AgvnKeyZone[controls.size()];
        for (int i = 0; i < zones.length; i++) zones[i] = zone(controls.get(i));
        if (!AgvnKeyZone.slid(zones, from, to, x, y)) return false;
        controls.get(from).handleTouchUp(id);
        return controls.get(to).handleTouchDown(id, x, y);
    }

    /** The short vibration of a key that goes down. */
    public static void tick(Context context) {
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator())
            vibrator.vibrate(VibrationEffect.createOneShot(TICK_MS, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    private static AgvnKeyZone zone(ControlElement e) {
        Rect box = e.getBoundingBox();
        ControlElement.Type type = e.getType();
        boolean key = type == ControlElement.Type.BUTTON, stick = type == ControlElement.Type.STICK;
        AgvnKeyZone.Kind kind = key ? AgvnKeyZone.Kind.KEY
                : stick || type == ControlElement.Type.D_PAD ? AgvnKeyZone.Kind.PAD : AgvnKeyZone.Kind.AREA;
        Binding[] bindings = new Binding[e.getBindingCount()];
        for (int i = 0; i < bindings.length; i++) bindings[i] = e.getBindingAt(i);
        return new AgvnKeyZone(e.getX(), e.getY(), box.width() / 2, box.height() / 2,
                stick || (key && e.getShape() == ControlElement.Shape.CIRCLE), kind, e.agvnSlides(), bindings);
    }
}
