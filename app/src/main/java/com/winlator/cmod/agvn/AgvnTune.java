/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * "Để app thử từng cách và đo", a button of the bar over a slow Windows game ({@link AgvnSlowBar}): the player saw which
 * fixes there are, but not whether one helped. One change goes on the game, which starts again; once it has played for
 * some minutes its slowest one is compared with the one the bar spoke of ({@link AgvnTuneRules}). Clearly faster: the
 * change stays, with a way back here and in "Tự sửa lỗi". Else it goes back, and the next one is offered. Nothing begins
 * without the player's tap, and a game that is not slow never sees it. It cannot know whether the player went back to
 * the place that was slow, so the bar asks for that.
 * <p>An instance watches one session, on {@link AgvnSlowWatch}'s thread.
 */
final class AgvnTune {
    private final XServerDisplayActivity activity;
    private final Shortcut shortcut;
    private final Runnable exitGame;
    private final AgvnTuneRules.Meter meter = new AgvnTuneRules.Meter();
    private boolean looked, measures, done;

    AgvnTune(XServerDisplayActivity activity, Shortcut shortcut, Runnable exitGame) {
        this.activity = activity;
        this.shortcut = shortcut;
        this.exitGame = exitGame;
    }

    /**
     * What the button of the slow game's bar begins with; null for none: another fix is on trial, a "Chạy nhẹ" game, no
     * frame rate, or a phone slow from heat. Off the UI thread.
     */
    static AgvnFixes.Fix first(Shortcut s, String problem, Map<String, String> params, List<AgvnFixes.Fix> fixes, Properties state) {
        if (!problem.startsWith("slow") || !AgvnRepair.trying(state).isEmpty() || fps(params) <= 0 || hot()
                || AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) return null;
        return AgvnTuneRules.next(state, fixes);
    }

    static double fps(Map<String, String> params) {
        return Double.parseDouble(params.getOrDefault("fps", "-1"));
    }

    /** Puts {@code fix} on the game, whose slow minute ran at {@code fps}, to be measured from its next start on. */
    static void start(Activity a, Shortcut s, String problem, double fps, AgvnFixes.Fix fix, Runnable exitGame) {
        Properties state = AgvnGoodConfig.load(a, s);
        if (!AgvnRepair.trying(state).isEmpty()) return; // begun from "Tự sửa lỗi" while the bar was up
        AgvnRepair.begin(state, AgvnTuneRules.SYMPTOM, AgvnRepair.snapshot(s));
        if (!AgvnFixApply.apply(a, s, fix, state)) return;
        AgvnRepair.trying(state, fix);
        AgvnTuneRules.measure(state, problem, fps, settings(s));
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự chỉnh khi chậm: thử " + fix.id + " – " + fix.label + ", trước đó " + one(fps) + " FPS");
        AgvnWarningBar.show(a, a.getString(R.string.agvn_doctor_restart_title, fix.label), a.getString(R.string.agvn_nc_tune_restart),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_restart_now, () -> {
                    AgvnDoctor.requestRelaunch(a, s);
                    exitGame.run();
                }),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_restart_later, null));
    }

    /** One poll. True while this session measures a change, and after: the bar over a slow game then stays away. */
    boolean sample(List<AgvnSlowWatch.Sample> window, boolean warm, int fpsCap) {
        if (!looked) {
            looked = true;
            measures = begins();
        }
        if (!measures || done) return measures;
        double fps = window.get(window.size() - 1).fps;
        if (!warm || !meter.feed(fps, !AgvnGamePause.isPaused() && !hot())) return true;
        done = true;
        judge(AgvnSlowWatch.verdict(window, fpsCap, AgvnSlowWatch.SLOW_FPS));
        return true;
    }

    /** The game started with the change on trial, and nothing else is different. */
    private boolean begins() {
        Properties state = AgvnGoodConfig.load(activity, shortcut);
        if (!AgvnTuneRules.on(state) || !AgvnRepair.ran(state, shortcut.getExtra("lastRunAt"))) return false;
        return same(state);
    }

    /** False when the player set the game up anew: these are its settings then, and tell nothing of the change. */
    private boolean same(Properties state) {
        if (settings(shortcut).equals(state.getProperty(AgvnTuneRules.WITH))) return true;
        AgvnSessionLog.event("Tự chỉnh khi chậm: cài đặt của game đã đổi, không đo " + AgvnRepair.label(state) + " nữa");
        AgvnTuneRules.keep(state, AgvnRepair.before(state), AgvnRepair.snapshot(shortcut));
        AgvnRepair.clear(state);
        AgvnGoodConfig.save(activity, shortcut, state);
        return false;
    }

    /** {@code slow}: the problem the game's last minute still shows, or null. */
    private void judge(String slow) {
        Properties state = AgvnGoodConfig.load(activity, shortcut);
        if (!AgvnTuneRules.on(state) || !same(state)) return; // answered in "Tự sửa lỗi" meanwhile
        double before = AgvnTuneRules.before(state), after = meter.slowest();
        boolean better = AgvnTuneRules.better(before, after);
        String label = AgvnRepair.label(state), problem = slow != null ? slow : state.getProperty(AgvnTuneRules.MEASURE);
        AgvnSessionLog.event("Tự chỉnh khi chậm: " + label + ": " + one(before) + " → " + one(after) + " FPS, "
                + (better ? "giữ cách này" : "không nhanh hơn rõ, trả cấu hình về như trước"));
        AgvnFixMemory.trial(activity, state, better);
        AgvnTuneRules.measured(state);
        if (better) {
            AgvnTuneRules.keep(state, AgvnRepair.before(state), AgvnRepair.snapshot(shortcut));
        } else {
            AgvnRepairEnd.putBack(shortcut, state);
            AgvnTuneRules.wentBack(state);
        }
        AgvnRepair.clear(state);
        AgvnGoodConfig.save(activity, shortcut, state);
        AgvnProblemCatalog.Finding f = better && slow == null ? null
                : AgvnDoctor.catalog(activity).finding(problem, Collections.emptyMap());
        AgvnFixes.Fix next = f == null ? null : AgvnTuneRules.next(state, AgvnFixes.applicable(activity, shortcut, f, state));
        activity.runOnUiThread(() -> tell(better, label, before, after, problem, next));
    }

    private void tell(boolean better, String label, double before, double after, String problem, AgvnFixes.Fix next) {
        int was = (int) Math.round(before), is = (int) Math.round(after);
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        if (next != null) choices.add(new AgvnWarningBar.Choice(activity.getString(R.string.agvn_nc_tune_next, next.label),
                () -> start(activity, shortcut, problem, better ? after : before, next, exitGame)));
        if (better) choices.add(new AgvnWarningBar.Choice(R.string.agvn_nc_tune_undo, () -> undo(activity, shortcut, true)));
        choices.add(new AgvnWarningBar.Choice(better ? R.string.agvn_nc_tune_keep : R.string.agvn_nc_tune_stop, null));
        AgvnWarningBar.show(activity, activity.getString(better ? R.string.agvn_nc_tune_better : R.string.agvn_nc_tune_same, was, is),
                activity.getString(better ? R.string.agvn_nc_tune_better_detail : R.string.agvn_nc_tune_same_detail, label),
                choices.toArray(new AgvnWarningBar.Choice[0]));
    }

    /** What "Tự sửa lỗi" shows first for a game that has a change kept here; null for any other. */
    static Runnable wayBack(Activity a, Shortcut s) {
        return AgvnTuneRules.canUndo(AgvnGoodConfig.load(a, s), s::getExtra) ? () -> undo(a, s, a instanceof XServerDisplayActivity) : null;
    }

    private static void undo(Activity a, Shortcut s, boolean playing) {
        Properties state = AgvnGoodConfig.load(a, s);
        AgvnTuneRules.undo(state, s::getExtra, s::putExtra);
        if (playing) AgvnTuneRules.wentBack(state);
        s.saveData();
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự chỉnh khi chậm: người chơi trả lại cấu hình trước khi app tự chỉnh");
        Toast.makeText(a, R.string.agvn_nc_tune_undone, Toast.LENGTH_LONG).show();
    }

    /** A session ended or was killed ({@link AgvnDoctor}), with a {@code problem} the doctor asks about or not. */
    static void ended(Context ctx, Shortcut s, Properties state, boolean problem) {
        boolean changed = AgvnTuneRules.over(state);
        if (AgvnTuneRules.on(state) && AgvnRepair.ran(state, s.getExtra("lastRunAt"))) {
            changed = true;
            if (AgvnTuneRules.goesBack(state, problem)) AgvnSessionLog.event("Tự chỉnh khi chậm: chưa đo được "
                    + AgvnRepairEnd.putBack(s, state) + (problem ? " vì game gặp lỗi" : " sau " + AgvnTuneRules.UNTOLD_MOST
                    + " lần chơi ngắn") + ", trả cấu hình về như trước");
        }
        if (changed) AgvnGoodConfig.save(ctx, s, state);
    }

    /** The phone is slow from heat, or the app holds a lower FPS limit for it: no frame rate tells of a change. */
    private static boolean hot() {
        return AgvnHeatWatch.hot() || AgvnHeatFps.held() > 0;
    }

    private static String settings(Shortcut s) {
        return AgvnAutoRules.settings(s.container.id, AgvnGoodConfig.asRun(AgvnRepair.snapshot(s), s.container));
    }

    private static String one(double fps) {
        return String.format(Locale.ROOT, "%.1f", fps);
    }
}
