/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;

/**
 * The column of buttons in a Windows game's menu (left_sidebar.xml). It stands still while the panel beside it scrolls, so
 * its buttons share the height there is, and "Thoát" at the bottom is always in view. They were 436 dp high together, more
 * than most phones have on their side, and scrolled away with the panel, where nothing said that there was more below.
 */
public final class AgvnMenuRail extends LinearLayout {
    public AgvnMenuRail(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int buttons = 0;
        for (int i = 0; i < getChildCount(); i++) if (getChildAt(i).getId() != NO_ID) buttons++; // the gap above "Thoát" has none
        int height = AgvnMenuFit.button(MeasureSpec.getSize(heightSpec) - getPaddingTop() - getPaddingBottom(), buttons,
                getResources().getDisplayMetrics().density);
        for (int i = 0; i < getChildCount(); i++) if (getChildAt(i).getId() != NO_ID) getChildAt(i).getLayoutParams().height = height;
        super.onMeasure(widthSpec, heightSpec);
    }

    /** The word under ⏸ or ▶, whose icon the activity changes. */
    public static void paused(ViewGroup button, boolean paused) {
        ((TextView) button.getChildAt(1)).setText(paused ? R.string.agvn_nc_menu_resume : R.string.agvn_nc_menu_pause);
    }
}
