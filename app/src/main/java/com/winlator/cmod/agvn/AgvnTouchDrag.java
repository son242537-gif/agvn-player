/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.widget.TouchpadView;

/**
 * When a finger drags something in the game (TouchpadView). From then on it has the mouse to itself: a palm or the other
 * thumb touching the screen used to break the drag. Near the finger it made a scroll, and the pointer stood still until
 * every finger was off; far from it the pointer jumped between the two; a short touch clicked right; and the thing dragged
 * was let go where the second finger was. A finger that lands during a drag is not looked at until it lifts, nor is, with
 * the simulated touchscreen, one that lay there as the drag began. Pure Java (JVM-testable).
 */
public final class AgvnTouchDrag {
    private AgvnTouchDrag() {}

    /**
     * True when a finger that moves the pointer drags: the left button is down ({@code pressed}) and the finger went
     * farther ({@code travel}) than a tap does ({@code tapSlop}). One that rests is no drag, so a tap of a second finger
     * beside it stays the right click; nor is one down for less time ({@code downMs}) than a tap takes, as the first
     * finger of a two-finger scroll moves before the second lands.
     */
    public static boolean begins(boolean pressed, float travel, int tapSlop, long downMs) {
        return pressed && travel > tapSlop && downMs > TouchpadView.MAX_TAP_MILLISECONDS;
    }
}
