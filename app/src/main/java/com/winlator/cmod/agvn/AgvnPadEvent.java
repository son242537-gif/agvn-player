/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.MotionEvent;

import com.winlator.cmod.inputcontrols.GamepadState;

/** A gamepad's joystick event for a game that reads the events itself ({@link AgvnPadInput}), without what the map took. */
final class AgvnPadEvent {
    private AgvnPadEvent() {}

    /**
     * {@code event} with the sticks, d-pad and triggers the player changed as {@code out} has them. The others stay as the
     * gamepad sent them, with every axis the app does not know.
     */
    static MotionEvent without(MotionEvent event, AgvnPadMap map, float dead, GamepadState out) {
        int n = event.getPointerCount();
        MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[n];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[n];
        for (int i = 0; i < n; i++) {
            properties[i] = new MotionEvent.PointerProperties();
            event.getPointerProperties(i, properties[i]);
            coords[i] = new MotionEvent.PointerCoords();
            event.getPointerCoords(i, coords[i]);
        }
        MotionEvent.PointerCoords c = coords[0];
        boolean still = dead > AgvnPadMap.DEAD;
        if (still || map.changes(AgvnPadMap.LEFT)) {
            c.setAxisValue(MotionEvent.AXIS_X, out.thumbLX);
            c.setAxisValue(MotionEvent.AXIS_Y, out.thumbLY);
        }
        if (still || map.flip || map.changes(AgvnPadMap.RIGHT)) {
            c.setAxisValue(MotionEvent.AXIS_Z, out.thumbRX);
            c.setAxisValue(MotionEvent.AXIS_RZ, out.thumbRY);
        }
        if (map.changes(AgvnPadMap.DPAD)) {
            c.setAxisValue(MotionEvent.AXIS_HAT_X, out.getDPadX());
            c.setAxisValue(MotionEvent.AXIS_HAT_Y, out.getDPadY());
        }
        if (map.changed(AgvnPadMap.L2)) {
            c.setAxisValue(MotionEvent.AXIS_LTRIGGER, 0);
            c.setAxisValue(MotionEvent.AXIS_BRAKE, 0);
        }
        if (map.changed(AgvnPadMap.R2)) {
            c.setAxisValue(MotionEvent.AXIS_RTRIGGER, 0);
            c.setAxisValue(MotionEvent.AXIS_GAS, 0);
        }
        return MotionEvent.obtain(event.getDownTime(), event.getEventTime(), event.getAction(), n, properties, coords,
                event.getMetaState(), event.getButtonState(), event.getXPrecision(), event.getYPrecision(),
                event.getDeviceId(), event.getEdgeFlags(), event.getSource(), event.getFlags());
    }
}
