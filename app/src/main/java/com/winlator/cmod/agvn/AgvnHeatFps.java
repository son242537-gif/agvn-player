/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.widget.XServerRendererView;

/**
 * "Tự hạ FPS khi nóng" under "Giới hạn FPS" in the in-game menu, one switch for every game, off by default: while the phone
 * is hot the running game's limit is one step lower, and the player's own comes back once it has cooled
 * ({@link AgvnHeatStep}). The limit kept for the game stays as it is. A game that runs a step per frame
 * ({@link AgvnFrameLock}) is never touched and does not show the switch: a lower limit slows the whole game down.
 * {@link AgvnHeatWatch} gives the samples.
 */
public final class AgvnHeatFps {
    private static final String PREF = "agvn_heat_fps";
    /** The limit held for heat in the running game, for the menu; 0 = none. */
    private static volatile int held;
    /** The running game's step, for {@link #chosen}. */
    private static volatile AgvnHeatStep running = new AgvnHeatStep();

    private final XServerDisplayActivity activity;
    private final AgvnHeatStep step = new AgvnHeatStep();

    AgvnHeatFps(XServerDisplayActivity activity) {
        this.activity = activity;
        held = 0;
        running = step;
    }

    /** One sample, on the watch's thread. {@code reading}: the temperatures, for the session's events. */
    void sample(long nowMs, boolean hot, boolean cool, String reading) {
        XServerRendererView view = activity.getXServerView();
        if (view == null) return;
        boolean on = on(activity) && fits(activity.agvnShortcut());
        int limit, next, before = held;
        synchronized (step) {
            limit = view.getFpsLimit();
            next = on ? step.next(nowMs, limit, AgvnSlowWatch.minuteFps(), hot, cool) : step.giveBack(limit);
            held = step.held();
            if (next != limit) view.setFpsLimit(next);
        }
        if (before == held) return;
        if (held > 0) AgvnSessionLog.event("Tự hạ FPS khi nóng: " + name(limit) + " → " + name(held) + " (" + reading + ")");
        else if (next == limit) AgvnSessionLog.event("Người chơi đổi giới hạn FPS lúc máy nóng: app để yên tới hết lần chơi");
        else AgvnSessionLog.event("Giới hạn FPS trở lại " + name(next)
                + (on ? ", máy đã nguội (" + reading + ")" : ", người chơi tắt tự hạ khi nóng"));
    }

    /** The player's "Giới hạn FPS" as the menu gives it, on the main thread: {@code view} gets it, or the lower one held. */
    public static void chosen(XServerRendererView view, int limit) {
        AgvnHeatStep step = running;
        synchronized (step) { // not in the middle of a sample
            if (view != null) view.setFpsLimit(step.chosen(limit));
        }
    }

    /** The limit now held for heat; 0 = none. */
    static int held() {
        return held;
    }

    /** A game whose limit may go down: not one that runs a step per frame, nor a program the app knows nothing of. */
    static boolean fits(Shortcut game) {
        return game != null && !AgvnFrameLock.frameLocked(game.getExtra(AgvnGameImporter.EXTRA_ENGINE));
    }

    private static boolean on(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean(PREF, false);
    }

    private static String name(int fps) {
        return fps > 0 ? fps + " FPS" : "không giới hạn";
    }

    /** The switch, and below it what it does or, while the phone is hot, what it is doing. */
    public static final class Row extends LinearLayout {
        private final CheckBox box;
        private final TextView hint;

        /** In the colors of the FPS limit's own rows. */
        public Row(Context context, int primary, int onSurface, int onSurfaceVariant) {
            super(context);
            setOrientation(VERTICAL);
            box = new CheckBox(context);
            box.setText(R.string.agvn_nc_heat_fps);
            box.setTextColor(onSurface);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            box.setButtonTintList(ColorStateList.valueOf(primary));
            box.setVisibility(GONE);
            addView(box);
            hint = new TextView(context);
            hint.setTextColor(onSurfaceVariant);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            hint.setVisibility(GONE);
            addView(hint);
            box.setOnCheckedChangeListener((button, on) ->
                    PreferenceManager.getDefaultSharedPreferences(getContext()).edit().putBoolean(PREF, on).apply());
        }

        /** The player opens this part of the menu. */
        @Override
        public void onVisibilityAggregated(boolean visible) {
            super.onVisibilityAggregated(visible);
            if (visible) post(this::refresh);
        }

        private void refresh() {
            Context c = getContext();
            while (c instanceof ContextWrapper && !(c instanceof XServerDisplayActivity))
                c = ((ContextWrapper) c).getBaseContext();
            boolean fits = c instanceof XServerDisplayActivity && fits(((XServerDisplayActivity) c).agvnShortcut());
            box.setChecked(on(getContext()));
            hint.setText(held > 0 ? getContext().getString(R.string.agvn_nc_heat_fps_held, held)
                    : getContext().getString(R.string.agvn_nc_heat_fps_hint));
            box.setVisibility(fits ? VISIBLE : GONE);
            hint.setVisibility(fits ? VISIBLE : GONE);
        }
    }
}
