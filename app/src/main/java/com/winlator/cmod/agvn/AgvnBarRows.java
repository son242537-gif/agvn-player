/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * The buttons of the bar over a Windows game, side by side. Those that do not fit the screen's width go on a next row,
 * each row centred: on a phone held upright the last ones ("Tự sửa", "✕ Thoát") had no room left and did not show.
 */
final class AgvnBarRows extends ViewGroup {
    private final int gap;
    /** Of each button: its width with its margins, and its row. */
    private int[] widths = {}, rows = {};

    AgvnBarRows(Context context) {
        super(context);
        gap = (int) (6 * getResources().getDisplayMetrics().density);
    }

    /** The row of each button, on a screen {@code most} wide. */
    static int[] rows(int[] widths, int most) {
        int[] rows = new int[widths.length];
        int row = 0, used = 0;
        for (int i = 0; i < widths.length; i++) {
            if (used > 0 && used + widths[i] > most) {
                row++;
                used = 0;
            }
            used += widths[i];
            rows[i] = row;
        }
        return rows;
    }

    /** How wide row {@code row} is. */
    static int width(int[] widths, int[] rows, int row) {
        int width = 0;
        for (int i = 0; i < widths.length; i++) if (rows[i] == row) width += widths[i];
        return width;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int count = getChildCount(), widest = 0, height = 0;
        widths = new int[count];
        for (int i = 0; i < count; i++) {
            View button = getChildAt(i);
            measureChildWithMargins(button, widthSpec, 0, heightSpec, 0);
            MarginLayoutParams margins = (MarginLayoutParams) button.getLayoutParams();
            widths[i] = button.getMeasuredWidth() + margins.leftMargin + margins.rightMargin;
            height = Math.max(height, button.getMeasuredHeight());
        }
        rows = rows(widths, MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(widthSpec));
        int last = count > 0 ? rows[count - 1] : 0;
        for (int row = 0; row <= last; row++) widest = Math.max(widest, width(widths, rows, row));
        setMeasuredDimension(widest, height + last * (height + gap));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int row = -1, x = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View button = getChildAt(i);
            if (rows[i] != row) {
                row = rows[i];
                x = (getWidth() - width(widths, rows, row)) / 2;
            }
            int buttonX = x + ((MarginLayoutParams) button.getLayoutParams()).leftMargin, y = row * (button.getMeasuredHeight() + gap);
            button.layout(buttonX, y, buttonX + button.getMeasuredWidth(), y + button.getMeasuredHeight());
            x += widths[i];
        }
    }
}
