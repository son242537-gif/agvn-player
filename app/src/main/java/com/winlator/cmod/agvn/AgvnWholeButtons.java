/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Dialog;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/**
 * An AlertDialog whose buttons are all in view. When they have no room side by side Android puts them under each other,
 * and next to a long message it gives them the height of one and a half: a phone 360 dp wide showed the first, half of the
 * second, and nothing said that a third can be scrolled to. Here the message scrolls instead. AppCompat's dialog and the
 * platform's are built the same way; a phone maker's own dialog without that ScrollView stays as it is.
 */
final class AgvnWholeButtons {
    private AgvnWholeButtons() {}

    /** Shows {@code dialog}, one with a message and two or three buttons. */
    static void show(Dialog dialog) {
        dialog.show();
        View button = dialog.findViewById(android.R.id.button1);
        if (button == null || !(button.getParent() instanceof LinearLayout)) return;
        LinearLayout bar = (LinearLayout) button.getParent();
        if (!(bar.getParent() instanceof ScrollView)) return;
        ScrollView panel = (ScrollView) bar.getParent();
        bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> { // again after the phone is turned
            int[] heights = new int[bar.getChildCount()];
            for (int i = 0; i < heights.length; i++)
                heights[i] = bar.getChildAt(i).getVisibility() == View.GONE ? 0 : bar.getChildAt(i).getHeight();
            int needed = height(bar.getOrientation() == LinearLayout.VERTICAL, bar.getPaddingTop() + bar.getPaddingBottom(), heights);
            if (needed != panel.getMinimumHeight()) panel.post(() -> panel.setMinimumHeight(needed)); // not within a layout
        });
        bar.requestLayout();
    }

    /** What the buttons need when they are {@code stacked}; 0 for a row of them, which Android gives its room. */
    static int height(boolean stacked, int padding, int... buttons) {
        if (!stacked) return 0;
        int sum = padding;
        for (int button : buttons) sum += button;
        return sum;
    }
}
