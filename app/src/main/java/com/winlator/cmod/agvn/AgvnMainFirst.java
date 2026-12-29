/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.os.Process;
import android.util.TypedValue;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * "Ưu tiên luồng chính của game" in the in-game menu: the main thread of a Windows game runs at nice {@link #NICE}, so
 * Android puts it on the strong cores more readily. Per game, off by default, a trial: on the POCO F8 Pro another app's
 * main thread at this priority was on cpu6-7 in 35 of 40 looks, where this app's at 0 stayed on cpu5, but nobody has
 * measured the FPS with it and without. So the session's events say what it did ({@link AgvnMainFirstLog}).
 *
 * <p>Only the priority: HyperOS takes back a thread pinned to cores within a second, more than 600 times a minute. It
 * is set once per main thread, so one the game sets later stays, and given back when the switch goes off. Android lets
 * an app raise its threads this far, and the game runs as the app's user. {@link AgvnSlowWatch} polls it off the UI
 * thread, every 5 s.
 */
public final class AgvnMainFirst {
    static final String EXTRA = "agvnMainFirst";
    static final int NICE = -2;
    /** A main thread that uses less of a core waits most of the time: a stronger core gives it nothing. */
    static final double BUSY = 0.3;

    private final Shortcut shortcut;
    private final AgvnMainFirstLog log = new AgvnMainFirstLog();
    private int raised, own; // the thread raised (0 = none), and the priority it had
    private boolean refused;

    AgvnMainFirst(Shortcut shortcut) {
        this.shortcut = shortcut;
    }

    /** One poll. {@code pid}: the game's process, whose number its main thread has too; null = not known yet. */
    void sampled(String pid, AgvnSlowWatch.Sample sample) {
        String stat = pid == null ? "" : AgvnMemoryProbe.read(new File("/proc/" + pid + "/task/" + pid + "/stat"));
        int nice = AgvnMainFirstLog.field(stat, AgvnMainFirstLog.NICE), tid = pid == null ? 0 : Integer.parseInt(pid);
        if (nice == AgvnMainFirstLog.UNKNOWN) return; // the game just ended
        boolean on = on(shortcut);
        if (AgvnSessionTrack.started()) {
            String before = log.add(on, sample.fps, sample.main, AgvnMainFirstLog.field(stat, AgvnMainFirstLog.CORE), nice);
            if (before != null) AgvnSessionLog.event(before);
        }
        if (raised != 0 && (!on || raised != tid)) {
            if (raised == tid && nice == NICE) set(tid, own);
            raised = 0;
        }
        if (!raises(on, raised == tid || refused, nice, sample.main)) return;
        refused = !set(tid, NICE);
        if (refused) AgvnSessionLog.event("Ưu tiên luồng chính của game: máy không cho");
        own = nice;
        raised = tid;
    }

    /** The game ends: what the last stretch gave, when the switch was used. */
    void ended() {
        String last = log.end();
        if (last != null) AgvnSessionLog.event(last);
    }

    /** True for a main thread to raise now; {@code done}: it was already, or the phone refused. */
    static boolean raises(boolean on, boolean done, int nice, double main) {
        return on && !done && nice > NICE && main >= BUSY;
    }

    private static boolean set(int tid, int nice) {
        try {
            Process.setThreadPriority(tid, nice);
            return true;
        } catch (IllegalArgumentException | SecurityException e) { // gone, or refused
            return false;
        }
    }

    private static boolean on(Shortcut game) {
        return "1".equals(game.getExtra(EXTRA));
    }

    /** The switch and what it does, in the colors of the FPS limit's own rows. */
    public static final class Row extends LinearLayout {
        private final CheckBox box;

        public Row(Context context, int primary, int onSurface, int onSurfaceVariant) {
            super(context);
            setOrientation(VERTICAL);
            setVisibility(GONE);
            box = new CheckBox(context);
            box.setText(R.string.agvn_nc_main_first);
            box.setTextColor(onSurface);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            box.setButtonTintList(ColorStateList.valueOf(primary));
            addView(box);
            TextView hint = new TextView(context);
            hint.setText(R.string.agvn_nc_main_first_hint);
            hint.setTextColor(onSurfaceVariant);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            addView(hint);
        }

        /** The game is known once the menu is in the game's screen. A click only: showing the state changes nothing. */
        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Context c = getContext();
            while (c instanceof ContextWrapper && !(c instanceof XServerDisplayActivity))
                c = ((ContextWrapper) c).getBaseContext();
            Shortcut game = c instanceof XServerDisplayActivity ? ((XServerDisplayActivity) c).agvnShortcut() : null;
            if (game == null) return;
            box.setChecked(on(game));
            box.setOnClickListener(v -> {
                game.putExtra(EXTRA, box.isChecked() ? "1" : null);
                game.saveData();
            });
            setVisibility(VISIBLE);
        }
    }
}
