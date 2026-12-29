/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.widget.TouchpadView;

/**
 * When a finger drags something in the game (TouchpadView). From then on it has the mouse to itself: a palm or the other
 * thumb touching the screen used to break the drag. Near the finger it made a scroll, and the pointer stood still until
 * every finger was off; far from it the pointer jumped between the two; a short touch clicked right; and the thing dragged
 * was let go where the second finger was. A finger that lands during a drag is not looked at until it lifts.
 *
 * <p>With the simulated touchscreen, nor is one that lay far from it as the drag began. The finger that moves drags, not
 * the one that pressed: a palm lying on the screen pressed first, and beside it no drag worked. The price: a finger that
 * holds an item, not moving yet, loses it to another one far away that slides for longer than a tap takes. Until then the
 * two look the same. Two fingers near each other scroll. Pure Java (JVM-testable).
 */
public final class AgvnTouchDrag {
    /** The finger that was down before the last one landed, until the two turn the wheel. */
    private Object holder;
    /** The most fingers that were down together since the first of them landed. */
    private int most;

    /** A finger landed; {@code other} was down already, null if none was; {@code fingers} are down now. */
    public void landed(Object other, int fingers) {
        holder = other;
        most = fingers > 1 ? Math.max(most, fingers) : fingers;
    }

    /**
     * False while the fingers of a touch lift that had three or more down: the tap of four opens the app's menu, and its
     * last two fingers are no right click, nor its last one a left click.
     */
    public boolean clicks() {
        return most <= 2;
    }

    /** Two fingers near each other turned the wheel: the pointer stays where it is until the next touch. */
    public void scrolled() {
        holder = null;
    }

    /**
     * True for the finger that was there first and is left alone ({@code fingers} down: 1) after another one touched near
     * it and turned no wheel. That was no scroll: the pointer follows it again as it drags what it holds. Not for the one
     * that touched: the item would jump to it.
     */
    public boolean goesOn(Object finger, int fingers) {
        return finger == holder && fingers == 1;
    }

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
