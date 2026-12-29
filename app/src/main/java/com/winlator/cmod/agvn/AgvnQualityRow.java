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
import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * "Đồ họa" in a Windows game's sidebar, the first row of "Hình ảnh": the library's "Chỉnh đồ họa"
 * ({@link AgvnQualityDialog}) without leaving the game to find it. A game takes its level as it starts, so with another
 * one than it runs with the player is told to save, then offered "Mở lại game ngay". UI thread.
 */
public final class AgvnQualityRow {
    /** What the dialog sets for a game's start besides its step. Not the frame limit: this menu changes that at once. */
    private static final String[] SET = {"screenSize", AgvnGameImporter.EXTRA_TEXTURE_POOL, AgvnSharpScreen.EXTRA_CHOICE,
            AgvnMemorySaver.EXTRA_RAM_SHORT};

    private final XServerDisplayActivity activity;
    private final Shortcut game;
    private final TextView row;
    private final List<String> runsWith;

    private AgvnQualityRow(XServerDisplayActivity activity, Shortcut game) {
        this.activity = activity;
        this.game = game;
        row = new TextView(activity);
        runsWith = startsWith(AgvnMemorySaver.stepOf(activity, game), game::getExtra);
    }

    /** Once the sidebar is set up. */
    public static void attach(XServerDisplayActivity activity) {
        Shortcut game = activity.agvnShortcut();
        View section = activity.findViewById(R.id.LLSubGraphics);
        if (game == null || !(section instanceof ViewGroup)) return;
        new AgvnQualityRow(activity, game).add((ViewGroup) ((ViewGroup) section).getChildAt(0));
    }

    /** What a game of this step and these settings gets as it starts, of what the dialog sets. */
    static List<String> startsWith(AgvnQuality.Level step, UnaryOperator<String> setting) {
        List<String> values = new ArrayList<>();
        values.add(step.name());
        for (String key : SET) values.add(setting.apply(key));
        return values;
    }

    /** Under the section's title. */
    private void add(ViewGroup rows) {
        name(AgvnMemorySaver.stepOf(activity, game));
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
            AgvnQualityDialog.show(activity, game, this::saved);
        });
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        rows.addView(row, 1, lp);
    }

    private void name(AgvnQuality.Level step) {
        row.setText(activity.getString(R.string.agvn_quality_title, AgvnQualityDialog.name(activity, step)));
    }

    private void saved() {
        AgvnQuality.Level step = AgvnMemorySaver.stepOf(activity, game);
        name(step);
        if (startsWith(step, game::getExtra).equals(runsWith)) return; // nothing a new start would change
        AgvnSessionLog.event("Đồ họa do người chơi đổi trong game, dùng từ lần mở sau: " + step + " " + game.getExtra("screenSize"));
        String restart = activity.getString(R.string.agvn_doctor_restart_now);
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_quality_restart),
                activity.getString(R.string.agvn_nc_quality_save_first, restart),
                new AgvnWarningBar.Choice(restart, () -> {
                    AgvnDoctor.requestRelaunch(activity, game);
                    activity.agvnExit();
                }),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_restart_later, null));
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
