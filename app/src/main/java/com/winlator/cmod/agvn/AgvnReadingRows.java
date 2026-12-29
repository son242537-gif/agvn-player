/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.util.function.Consumer;

/**
 * What "Chữ và giọng đọc" ({@link AgvnReadingPanel}) looks like: a panel on the left of the game's own window, dark as
 * the "Chạy nhẹ" menu ({@link AgvnLightMenu}), and its rows. The game's picture beside it is not dimmed: the player
 * looks at the game's text there while changing it. On an upright screen ({@link AgvnUpright}) the panel is below it.
 */
final class AgvnReadingRows {
    private static final int TEXT = 0xFFDDF6FF, MUTED = 0xFF9FA5B1, ROW = 0xFF1A1A20, PANEL = 0xF2121216, OUTLINE = 0xFF454850;

    final FrameLayout root;
    private final Activity a;
    private final LinearLayout panel;

    /** @param beside a tap on the game beside the panel */
    AgvnReadingRows(Activity a, Runnable beside) {
        this.a = a;
        root = new FrameLayout(a);
        root.setOnClickListener(v -> beside.run());
        panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(px(14), px(14), px(14), px(14));
        panel.setClickable(true); // taps on the panel stay on it
        GradientDrawable bg = shape(PANEL, 22);
        bg.setStroke(Math.max(1, px(1)), OUTLINE);
        panel.setBackground(bg);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(panel);
        DisplayMetrics screen = a.getResources().getDisplayMetrics();
        View game = screen.heightPixels > screen.widthPixels ? AgvnShot.game(a.findViewById(android.R.id.content)) : null;
        int width = Math.min(px(330), (int) (screen.widthPixels * (game != null ? 0.9f : 0.48f))); // as the menu
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START);
        lp.setMargins(px(10), px(10) + (game != null ? game.getBottom() : 0), 0, px(10));
        root.addView(scroll, lp);
        a.addContentView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** The panel with its title and nothing under it yet. */
    void start(int title, int hint) {
        panel.removeAllViews();
        panel.addView(text(a.getString(title), 16, TEXT, true));
        panel.addView(text(a.getString(hint), 12, MUTED, false));
    }

    void remove() {
        ((ViewGroup) root.getParent()).removeView(root);
    }

    /** A row, with how it is set now at its end ("" for none). */
    LinearLayout row(int label, String value, Runnable onTap) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(10), 0, px(6), 0);
        row.setMinimumHeight(px(48));
        row.setBackground(shape(ROW, 14));
        row.addView(text(a.getString(label), 14, TEXT, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!value.isEmpty()) {
            TextView shown = text(value, 13, MUTED, false);
            shown.setGravity(Gravity.END);
            row.addView(shown, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        if (onTap != null) row.setOnClickListener(v -> onTap.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(6);
        panel.addView(row, lp);
        return row;
    }

    /** "Cỡ chữ  −  100%  +"; {@code onStep} gets true for +. */
    void steps(int label, int percent, Consumer<Boolean> onStep) {
        LinearLayout row = row(label, "", null);
        TextView value = text(percent + "%", 14, TEXT, false);
        value.setMinWidth(px(48));
        value.setGravity(Gravity.CENTER);
        row.addView(sign("−", a.getString(R.string.agvn_nc_reading_less, a.getString(label)), () -> onStep.accept(false)));
        row.addView(value);
        row.addView(sign("+", a.getString(R.string.agvn_nc_reading_more, a.getString(label)), () -> onStep.accept(true)));
    }

    private View sign(String sign, String says, Runnable onTap) {
        TextView b = text(sign, 20, TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setMinWidth(px(44));
        b.setMinHeight(px(48));
        b.setContentDescription(says);
        b.setOnClickListener(v -> onTap.run());
        return b;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(px(4), px(2), px(4), px(2));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable shape(int color, int corner) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(px(corner));
        return bg;
    }

    private int px(int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }
}
