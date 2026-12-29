/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

/**
 * "Gửi nhật ký" in a Windows game's sidebar, under "Xem log" (HUD panel), with or without the log settings on: the
 * game's logs as they are now, while it keeps running ({@link AgvnLogShare}). At the end of every panel "Hướng dẫn": how
 * to play, on the spot ({@link AgvnGuideActivity}); the sidebar opens with the panel used last. Styled as its own buttons.
 */
public final class AgvnSidebarLogs {
    private static final int[] PANELS =
            {R.id.LLSubGraphics, R.id.LLSubScreen, R.id.LLSubInput, R.id.LLSubFPS, R.id.LLSubTaskManager};

    private AgvnSidebarLogs() {}

    /** Called once after the sidebar is set up. */
    public static void attach(XServerDisplayActivity activity) {
        View logs = activity.findViewById(R.id.BTItemLogs);
        if (logs == null || !(logs.getParent() instanceof ViewGroup)) return;
        Shortcut shortcut = activity.agvnShortcut();
        if (shortcut != null) add(activity, logs, R.drawable.ic_sidebar_logs, R.string.agvn_logs_send, () -> AgvnLogShare.share(activity, shortcut));
        for (int id : PANELS) {
            ViewGroup panel = activity.findViewById(id), rows = (ViewGroup) panel.getChildAt(0); // a ScrollView around them
            add(activity, rows.getChildAt(rows.getChildCount() - 1), R.drawable.ui_ic_help, R.string.agvn_guide_title,
                    () -> AgvnGuideActivity.open(activity, AgvnGuideContent.PLAY));
        }
    }

    /** A button right under {@code above}; it closes the sidebar, then does {@code action}. */
    private static void add(XServerDisplayActivity activity, View above, int image, int label, Runnable action) {
        float dp = activity.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackgroundResource(R.drawable.sidebar_action);
        row.setPadding((int) (12 * dp), 0, (int) (12 * dp), 0);
        ImageView icon = new ImageView(activity);
        icon.setImageResource(image);
        icon.setColorFilter(0xFFDDF6FF);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams((int) (24 * dp), (int) (24 * dp));
        iconLp.setMarginEnd((int) (8 * dp));
        row.addView(icon, iconLp);
        TextView text = new TextView(activity);
        text.setText(label);
        text.setTextColor(0xFFDDF6FF);
        text.setTextSize(14);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(text);
        row.setOnClickListener(v -> {
            View drawer = activity.findViewById(R.id.DrawerLayout);
            if (drawer instanceof DrawerLayout) ((DrawerLayout) drawer).closeDrawers();
            action.run();
        });
        ViewGroup parent = (ViewGroup) above.getParent();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * dp));
        lp.topMargin = (int) (12 * dp);
        parent.addView(row, parent.indexOfChild(above) + 1, lp);
    }
}
