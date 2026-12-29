/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

/**
 * "Cách chạm" in a Windows game's sidebar, above "Chuột tương đối": {@link AgvnTouchMode} and "Nhấn giữ là chuột phải",
 * felt at once in the game and kept for it. UI thread.
 */
public final class AgvnTouchDialog {
    private static final int FIRST_ID = 1000;

    private final XServerDisplayActivity activity;
    private final Shortcut game;
    private final TextView row;
    private AgvnTouchMode mode;
    private boolean holdRight;

    private AgvnTouchDialog(XServerDisplayActivity activity) {
        this.activity = activity;
        game = activity.agvnShortcut();
        mode = AgvnTouchMode.of(game);
        holdRight = AgvnTouchMode.holdsRight(game);
        row = new TextView(activity);
    }

    /** Once the sidebar is set up: the game's choice takes effect, and the row shows it. */
    public static void attach(XServerDisplayActivity activity) {
        AgvnTouchDialog dialog = new AgvnTouchDialog(activity);
        dialog.apply();
        dialog.addRow();
        if (dialog.mode == AgvnTouchMode.POINT || dialog.holdRight) dialog.log();
    }

    private void apply() {
        activity.agvnTouchpadView().setAgvnTouchMode(mode, holdRight);
        row.setText(activity.getString(R.string.agvn_nc_touch_row, activity.getString(mode.title)));
    }

    private void change(AgvnTouchMode to, boolean right) {
        if (to == mode && right == holdRight) return;
        mode = to;
        holdRight = right;
        apply();
        activity.agvnTouchPlay(mode == AgvnTouchMode.TAP);
        mode.keep(game, holdRight);
        log();
    }

    /** For the session's events. */
    private void log() {
        String way = mode == AgvnTouchMode.TAP ? "chạm là bấm" : mode == AgvnTouchMode.POINT ? "rê chuột" : "bàn di chuột";
        AgvnSessionLog.event("Cách chạm do người chơi chọn: " + way + (holdRight ? ", nhấn giữ là chuột phải" : ""));
    }

    private void addRow() {
        View before = activity.findViewById(R.id.SWRelativeMouse);
        if (before == null || !(before.getParent() instanceof ViewGroup)) return;
        row.setTextColor(0xFFFFFFFF);
        row.setTextSize(15);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.sidebar_card);
        row.setPadding(dp(14), 0, dp(14), 0);
        row.setMinHeight(dp(56));
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            View drawer = activity.findViewById(R.id.DrawerLayout);
            if (drawer instanceof DrawerLayout) ((DrawerLayout) drawer).closeDrawers();
            show();
        });
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        ViewGroup parent = (ViewGroup) before.getParent();
        parent.addView(row, parent.indexOfChild(before), lp);
    }

    private void show() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        note(box, R.string.agvn_nc_touch_note);
        RadioGroup modes = new RadioGroup(activity);
        for (AgvnTouchMode m : AgvnTouchMode.values()) {
            RadioButton choice = new RadioButton(activity);
            choice.setId(FIRST_ID + m.ordinal());
            choice.setText(m.title);
            LinearLayout.LayoutParams lp = new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            modes.addView(choice, lp);
            note(modes, m.note);
        }
        modes.check(FIRST_ID + mode.ordinal());
        modes.setOnCheckedChangeListener((g, id) -> {
            if (id >= FIRST_ID) change(AgvnTouchMode.values()[id - FIRST_ID], holdRight);
        });
        box.addView(modes);
        Switch hold = new Switch(activity);
        hold.setText(R.string.agvn_nc_touch_hold);
        hold.setChecked(holdRight);
        hold.setPadding(0, dp(18), 0, dp(4));
        hold.setOnCheckedChangeListener((b, on) -> change(mode, on));
        box.addView(hold);
        note(box, R.string.agvn_nc_touch_hold_note);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(box);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_nc_touch_title)
                .setView(scroll)
                .setPositiveButton(R.string.agvn_camera_done, null)
                .show();
    }

    private void note(LinearLayout box, int text) {
        TextView note = new TextView(activity);
        note.setText(text);
        note.setAlpha(0.75f);
        box.addView(note);
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
