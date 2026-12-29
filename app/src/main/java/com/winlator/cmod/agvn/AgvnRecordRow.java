/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;

/** "Chụp ảnh game" and "Quay video" in a Windows game's sidebar, rows as "Camera 3D" ({@link AgvnCameraDialog}).
 * The light runners' rows are in AgvnLightMenu. */
public final class AgvnRecordRow {
    private AgvnRecordRow() {}

    /** Once the sidebar is set up. */
    public static void attach(XServerDisplayActivity activity) {
        add(activity, R.string.agvn_record_toggle, () -> AgvnRecordActivity.toggle(activity));
        View shot = add(activity, R.string.agvn_nc_shot, () -> AgvnShot.take(activity)); // above it
        if (shot != null) shot.setOnLongClickListener(v -> {
            AgvnShot.askWhere(activity, null);
            return true;
        });
    }

    private static View add(XServerDisplayActivity activity, int name, Runnable action) {
        View after = activity.findViewById(R.id.BTSubVibration);
        if (after == null || !(after.getParent() instanceof ViewGroup)) return null;
        float dp = activity.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.sidebar_card);
        row.setPadding(Math.round(14 * dp), 0, Math.round(14 * dp), 0);
        row.setClickable(true);
        row.setFocusable(true);
        TextView text = new TextView(activity);
        text.setText(name);
        text.setTextColor(0xFFFFFFFF);
        text.setTextSize(15);
        row.addView(text);
        row.setOnClickListener(v -> {
            View drawer = activity.findViewById(R.id.DrawerLayout);
            if (drawer instanceof DrawerLayout) ((DrawerLayout) drawer).closeDrawers();
            action.run();
        });
        ViewGroup parent = (ViewGroup) after.getParent();
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(56 * dp));
        lp.topMargin = Math.round(10 * dp);
        parent.addView(row, parent.indexOfChild(after) + 1, lp);
        return row;
    }
}
