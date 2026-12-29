/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.AppUtils;

/**
 * Library action "Chỉnh đồ họa", and "Đồ họa" in a game's menu ({@link AgvnQualityRow}): a 5-step slider (6 on a
 * flagship phone: Full HD) from "Mát máy" to "Đẹp hơn" that says in plain words what each step does, marks the step
 * suggested for this phone, and has "Về mức gợi ý" to go back to automatic.
 */
public final class AgvnQualityDialog {
    private AgvnQualityDialog() {}

    public static void show(Activity activity, Shortcut shortcut, Runnable onChanged) {
        float dp = activity.getResources().getDisplayMetrics().density;
        AgvnQuality.Level saved = AgvnQuality.current(shortcut);
        AgvnQuality.Level suggested = AgvnQuality.recommended(activity, shortcut);
        boolean[] auto = {saved == AgvnQuality.Level.AUTO};
        java.util.Properties doctor = AgvnGoodConfig.load(activity, shortcut); // a screen this game refused ("Tự sửa lỗi")

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * dp);
        root.setPadding(pad, (int) (8 * dp), pad, 0);

        TextView name = text(activity, 20, true);
        TextView desc = text(activity, 14, false);
        TextView detail = text(activity, 13, false);
        detail.setAlpha(0.75f);

        LinearLayout ends = new LinearLayout(activity);
        TextView cool = text(activity, 13, false);
        cool.setText(R.string.agvn_quality_cool);
        boolean light = AgvnNight.isLight(activity);
        cool.setTextColor(light ? activity.getColor(R.color.agvn_light_blue) : 0xFF6EC6FF);
        TextView pretty = text(activity, 13, false);
        pretty.setText(R.string.agvn_quality_pretty);
        pretty.setTextColor(light ? activity.getColor(R.color.agvn_light_orange) : 0xFFFFB74D);
        pretty.setGravity(Gravity.END);
        ends.addView(cool, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        ends.addView(pretty, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        SeekBar slider = new SeekBar(activity);
        slider.setMax(AgvnQuality.lastStep(DeviceTierManager.current(activity), saved));
        GradientDrawable tick = new GradientDrawable();
        tick.setShape(GradientDrawable.OVAL);
        tick.setColor(0xFFB0B0B0);
        tick.setSize((int) (8 * dp), (int) (8 * dp));
        slider.setTickMark(tick);
        slider.setProgress((auto[0] ? suggested : saved).step());

        TextView hint = text(activity, 13, false);
        hint.setText(activity.getString(R.string.agvn_quality_recommended, name(activity, suggested)));
        hint.setTextColor(light ? activity.getColor(R.color.agvn_light_yellow) : 0xFFFFD97A);
        TextView note = text(activity, 12, false);
        note.setAlpha(0.7f);

        Runnable refresh = () -> {
            AgvnQuality.Level level = auto[0] ? AgvnQuality.Level.AUTO : AgvnQuality.Level.atStep(slider.getProgress());
            AgvnQuality.Level shown = AgvnQuality.Level.atStep(slider.getProgress());
            name.setText(name(activity, shown) + (shown == suggested ? "  ★" : ""));
            desc.setText(description(activity, shown));
            LaunchPresetResolver.Effective eff = AgvnQuality.effective(activity, shortcut, level);
            String fps = eff.fps > 0 ? eff.fps + " FPS" : activity.getString(R.string.agvn_quality_fps_unlimited);
            String res = eff.resolution != null ? eff.resolution.replace('x', '×') : activity.getString(R.string.agvn_default_value);
            detail.setText(activity.getString(R.string.agvn_quality_detail, res, fps)
                    + (AgvnGoodConfig.refused(doctor, eff.resolution) ? "\n" + activity.getString(R.string.agvn_quality_refused) : ""));
            note.setText(auto[0] ? activity.getString(R.string.agvn_quality_auto_note) + "\n" + activity.getString(R.string.agvn_quality_restart_note)
                    : activity.getString(R.string.agvn_quality_restart_note));
        };
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) auto[0] = false;
                refresh.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        root.addView(name);
        root.addView(desc);
        root.addView(detail);
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gap.topMargin = (int) (14 * dp);
        root.addView(ends, gap);
        root.addView(slider);
        root.addView(hint);
        // "Làm nét hình": the app's renderer sharpens what it stretches (AgvnSharpScreen); not for "Chạy nhẹ" games
        android.widget.CheckBox sharp = new android.widget.CheckBox(activity);
        sharp.setText(R.string.agvn_sharp_switch);
        sharp.setTextSize(14);
        boolean sharpWas = AgvnSharpScreen.on(activity, shortcut.container, shortcut.getRendererFilterMode(),
                shortcut.getExtra(AgvnSharpScreen.EXTRA_CHOICE));
        sharp.setChecked(sharpWas);
        boolean[] sharpTouched = {false};
        sharp.setOnCheckedChangeListener((b, on) -> sharpTouched[0] = true);
        if (!AgvnHtmlGame.isLight(shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) root.addView(sharp);
        // A game found short of RAM here saves the most RAM whatever its step (AgvnMemorySaver): shown, and the
        // player's to turn off. It stayed on for good, unseen, after a verdict that was wrong (01/12/2026).
        android.widget.CheckBox ramSaver = new android.widget.CheckBox(activity);
        ramSaver.setText(R.string.agvn_quality_ram_saver);
        ramSaver.setTextSize(14);
        ramSaver.setChecked(true);
        boolean ramSaved = AgvnMemorySaver.ranOut(shortcut);
        if (ramSaved) root.addView(ramSaver);
        root.addView(note);
        refresh.run();
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity); // a phone on its side is too low for it
        scroll.addView(root);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_quality_title, shortcut.name))
                .setView(scroll)
                .setPositiveButton(R.string.agvn_quality_save, (d, w) -> {
                    AgvnQuality.Level level = auto[0] ? AgvnQuality.Level.AUTO : AgvnQuality.Level.atStep(slider.getProgress());
                    if (sharpTouched[0] && sharp.isChecked() != sharpWas) // a choice only when the player made one
                        shortcut.putExtra(AgvnSharpScreen.EXTRA_CHOICE, sharp.isChecked() ? "1" : "0");
                    if (ramSaved && !ramSaver.isChecked()) AgvnMemorySaver.clearRamShort(shortcut); // saved just below
                    AgvnQuality.apply(activity, shortcut, level);
                    AppUtils.showToast(activity, activity.getString(R.string.agvn_quality_applied, name(activity, AgvnQuality.Level.atStep(slider.getProgress()))));
                    if (onChanged != null) onChanged.run();
                })
                .setNeutralButton(R.string.agvn_quality_reset, null)
                .setNegativeButton(R.string.agvn_cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            auto[0] = true;
            slider.setProgress(suggested.step());
            refresh.run();
        }));
        dialog.show();
    }

    private static TextView text(Activity activity, float sp, boolean bold) {
        TextView t = new TextView(activity);
        t.setTextSize(sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static String name(Activity activity, AgvnQuality.Level level) {
        switch (level) {
            case LOWEST: return activity.getString(R.string.agvn_quality_lowest);
            case LOW: return activity.getString(R.string.agvn_quality_low);
            case HIGH: return activity.getString(R.string.agvn_quality_high);
            case HIGHEST: return activity.getString(R.string.agvn_quality_highest);
            case FULL_HD: return activity.getString(R.string.agvn_quality_full_hd);
            default: return activity.getString(R.string.agvn_quality_medium);
        }
    }

    private static String description(Activity activity, AgvnQuality.Level level) {
        switch (level) {
            case LOWEST: return activity.getString(R.string.agvn_quality_lowest_desc);
            case LOW: return activity.getString(R.string.agvn_quality_low_desc);
            case HIGH: return activity.getString(R.string.agvn_quality_high_desc);
            case HIGHEST: return activity.getString(R.string.agvn_quality_highest_desc);
            case FULL_HD: return activity.getString(R.string.agvn_quality_full_hd_desc);
            default: return activity.getString(R.string.agvn_quality_medium_desc);
        }
    }
}
