/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.util.List;

/**
 * What "Khung đọc" ({@link AgvnReadFrame}) looks like: a row with the speaker and the keys, and below it the sentence, or
 * the list of the last ones. A view of the game's own window, not a dialog, as Ren'Py stops drawing behind one: above the
 * on-screen keys, below the bar and the menu.
 */
final class AgvnReadFrameView {
    private static final int TEXT = 0xFFF4F7FA, NAME = 0xFF8FD3FF, MUTED = 0xFF9FA5B1, BACK = 0xE6101014, ROW = 0xFF1A1A20, LIT = 0xFF1F6F43;

    private final AgvnLightTools tools;
    private final AgvnReadFrame frame;
    private final Activity a;
    private final LinearLayout root;
    private final TextView name, voice, more;
    private final Limited scroll;
    private boolean list;

    AgvnReadFrameView(AgvnLightTools tools, AgvnReadFrame frame) {
        this.tools = tools;
        this.frame = frame;
        a = tools.activity;
        root = column();
        root.setBackground(shape(BACK, 14));
        root.setClickable(true); // a touch on it is none of the game's
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        name = text("", 15, NAME);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        head.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        key(head, "A−", R.string.agvn_nc_lines_smaller, () -> frame.resize(false));
        key(head, "A+", R.string.agvn_nc_lines_larger, () -> frame.resize(true));
        voice = key(head, "🔊", R.string.agvn_nc_lines_aloud, frame::turnAloud);
        key(head, "📋", R.string.agvn_nc_lines_copy, () -> frame.copy(null));
        more = key(head, "▾", R.string.agvn_nc_lines_all, frame::turnList);
        key(head, "✕", R.string.agvn_nc_lines_off, frame::off);
        root.addView(head, wide());
        scroll = new Limited(a);
        root.addView(scroll, wide());
        ViewGroup content = a.findViewById(android.R.id.content);
        content.addView(root, content.indexOfChild(tools.keys) + 1, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) content.post(this::place); // the phone was turned
        });
    }

    void hide() {
        root.setVisibility(View.GONE);
        scroll.removeAllViews();
    }

    /** {@code line} null: nothing is said now. */
    void line(AgvnLines.Line line, int sp, boolean aloud) {
        TextView text = line != null ? text(line.what, sp, TEXT) : null;
        if (text != null) text.setOnClickListener(v -> frame.turnList());
        show(false, line != null ? line.who : "", text, aloud);
    }

    void list(List<AgvnLines.Line> lines, int sp, boolean aloud) {
        LinearLayout all = column();
        for (AgvnLines.Line line : lines) {
            LinearLayout row = column();
            row.setBackground(shape(ROW, 10));
            if (!line.who.isEmpty()) row.addView(text(line.who, 14, NAME));
            row.addView(text(line.what, sp, TEXT));
            row.setOnClickListener(v -> frame.speak(line.what));
            row.setOnLongClickListener(v -> {
                frame.copy(line);
                return true;
            });
            LinearLayout.LayoutParams lp = wide();
            lp.bottomMargin = px(6);
            all.addView(row, lp);
        }
        all.addView(text(a.getString(R.string.agvn_nc_lines_hint), 13, MUTED));
        key(all, a.getString(R.string.agvn_nc_reading_voice_pick), R.string.agvn_nc_reading_voice_pick, () -> AgvnReadingPanel.phoneVoices(a));
        show(true, a.getString(R.string.agvn_nc_lines_title), all, aloud);
    }

    private void show(boolean list, String title, View in, boolean aloud) {
        this.list = list;
        name.setText(title);
        more.setText(list ? "▴" : "▾");
        more.setContentDescription(a.getString(list ? R.string.agvn_nc_lines_less : R.string.agvn_nc_lines_all));
        voice.setBackground(shape(aloud ? LIT : 0, 10));
        voice.setContentDescription(a.getString(aloud ? R.string.agvn_nc_lines_aloud_stop : R.string.agvn_nc_lines_aloud));
        scroll.removeAllViews();
        if (in != null) scroll.addView(in);
        root.setVisibility(View.VISIBLE);
        place();
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN)); // the end of a long page, the latest sentence of the list
    }

    /** At the top below the bar, over the middle of a wide screen; below the picture of an upright one ({@link AgvnUpright}). */
    private void place() {
        ViewGroup content = a.findViewById(android.R.id.content);
        View game = tools.isUpright() && !list ? AgvnShot.game(content) : null;
        int w = content.getWidth(), h = content.getHeight() - content.getPaddingTop();
        if (w == 0) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) root.getLayoutParams();
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.topMargin = game != null ? game.getBottom() - content.getPaddingTop() + px(6) : px(48);
        lp.width = w > h ? Math.round(w * 0.7f) : w - px(12);
        root.setLayoutParams(lp);
        scroll.most = Math.max(px(48), list ? h - lp.topMargin - px(56) : Math.round(h * (w > h ? 0.26f : 0.16f)));
        scroll.requestLayout();
    }

    private TextView key(LinearLayout in, String sign, int says, Runnable onTap) {
        TextView key = text(sign, 16, TEXT);
        key.setGravity(Gravity.CENTER);
        key.setPadding(px(6), 0, px(6), 0);
        key.setMinWidth(px(44));
        key.setMinHeight(px(44));
        key.setContentDescription(a.getString(says));
        key.setOnClickListener(v -> onTap.run());
        in.addView(key, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return key;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(a);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private static LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private TextView text(String value, int sp, int color) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(px(10), px(3), px(10), px(3));
        return t;
    }

    private GradientDrawable shape(int color, int corner) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(px(corner));
        return shape;
    }

    private int px(int dp) {
        return Math.round(dp * a.getResources().getDisplayMetrics().density);
    }

    /** As high as its text, {@link #most} at the most. */
    private static final class Limited extends ScrollView {
        int most;

        Limited(Activity a) {
            super(a);
        }

        @Override
        protected void onMeasure(int width, int height) {
            super.onMeasure(width, MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST));
        }
    }
}
