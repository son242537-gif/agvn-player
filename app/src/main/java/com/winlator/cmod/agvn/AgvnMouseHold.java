/*
 * Copyright (c) 2026 agvn.io. Adapted from Winlator-Ludashi 88d28ea (13/12/2026, Copyright (c) StevenMXZ,
 * https://github.com/StevenMXZ/Winlator-Ludashi), GNU GPL version 3; this file is under the same license.
 */
package com.winlator.cmod.agvn;

import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * "Bắt chuột ngoài": Android hands a real mouse over to the game's window, so a game's camera turns on and on instead
 * of stopping with the pointer at the edge of the screen. Some phones turn down the ask made the moment the window gets
 * the focus, and the mouse then stayed a pointer. It is asked for again a moment later, and whenever the mouse comes in
 * as a pointer. UI thread.
 */
public final class AgvnMouseHold {
    private static final long AGAIN_MS = 100;
    private final boolean on;
    private final BooleanSupplier windowFocus, held;
    private final Runnable hold, release;
    private final Consumer<Runnable> later;

    /** {@code on}: the setting; {@code view}: any view of the game's window. */
    public AgvnMouseHold(boolean on, View view) {
        this(on, view::hasWindowFocus, view::hasPointerCapture, view::requestPointerCapture, view::releasePointerCapture,
                again -> view.postDelayed(again, AGAIN_MS));
    }

    AgvnMouseHold(boolean on, BooleanSupplier windowFocus, BooleanSupplier held, Runnable hold, Runnable release,
                  Consumer<Runnable> later) {
        this.on = on;
        this.windowFocus = windowFocus;
        this.held = held;
        this.hold = hold;
        this.release = release;
        this.later = later;
        ask(); // a game played upright gets its views after its window got the focus
    }

    /** The game's window got the focus, or lost it. */
    public void windowFocus(boolean has) {
        if (!has) release.run();
        else if (on) {
            hold.run();
            later.accept(this::ask);
        }
    }

    /** {@code event} came in as events do that nobody holds: when it is a mouse's, the mouse is not held. */
    public void on(MotionEvent event) {
        if (event.getPointerCount() > 0 && AgvnMouseCursor.fromMouse(event.getSource(), event.getToolType(0))) ask();
    }

    void ask() {
        if (on && windowFocus.getAsBoolean() && !held.getAsBoolean()) hold.run();
    }

    /** Whether {@code event} is a held mouse's. */
    public static boolean isHeld(MotionEvent event) {
        return event.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE);
    }
}
