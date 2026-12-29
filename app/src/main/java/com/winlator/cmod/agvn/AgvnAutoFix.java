/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * A Windows game that the same problem stopped at its start twice in a row gets the first of the problem's fixes that
 * fits at the player's next "Chơi", by itself ({@link AgvnAutoRules}). The app knew most problems, but showed their fixes
 * as buttons only: a player who presses none meets the same end again and again. The library's box says beforehand what
 * comes ({@link #plan}), the start says it again, and then:
 * <ul>
 *   <li>the game plays for a minute: the fix stays;</li>
 *   <li>it fails: its settings go back, the box says so and names the next fix;</li>
 *   <li>nothing told (the player left at once): the fix stays on trial for the next start.</li>
 * </ul>
 * It is a trial of {@link AgvnRepair}, marked {@link AgvnRepair#AUTO}, that asks the player nothing. When it may begin
 * is {@link AgvnAutoStart}'s to say.
 */
final class AgvnAutoFix {
    /** What the library's question carries: the words of the fix that was tried and went back. */
    static final String UNDONE = "autoUndone";

    private AgvnAutoFix() {}

    /**
     * A session that ran with the settings {@code ran} ended with problem {@code f} (AgvnDoctor; the caller saves
     * {@code state}). One the app was closed over ({@code timed} false) tells only that the game had not come up. A trial
     * that is on is judged by {@link #ended}.
     */
    static void failed(Shortcut s, Properties state, AgvnProblemCatalog.Finding f, AgvnEvidence ev, Map<String, String> ran,
            boolean timed) {
        boolean up = !"1".equals(s.getExtra(AgvnSafeStart.EXTRA_PENDING));
        if (!AgvnRepair.trying(state).isEmpty() || !timed && (up || ev.killedReason >= 0)) return;
        boolean start = !timed || AgvnAutoRules.surelyAtStart(ev);
        AgvnAutoRules.count(state, f.id(), f.params, start && unchanged(s, ran), settings(s));
    }

    /**
     * For the library's box over problem {@code f} with its buttons {@code fixes}: what was tried by itself and went back,
     * and what the next "Chơi" tries, which is written down here; "" for neither.
     */
    static String plan(Activity a, Shortcut s, AgvnProblemCatalog.Finding f, List<AgvnFixes.Fix> fixes, Properties state) {
        String undone = f.params.get(UNDONE);
        String said = undone == null ? "" : a.getString(R.string.agvn_nc_auto_undone, undone);
        if (!AgvnAutoStart.on(s) || AgvnSafeStart.tries(s::getExtra)) return said; // the start without "Tra tệp nhanh" comes first
        boolean ranWell = AgvnGoodConfig.hasGood(state) && unchanged(s, AgvnGoodConfig.good(state));
        AgvnFixes.Fix next = AgvnAutoRules.next(state, f.id(), settings(s), fixes, ranWell);
        if (next == null) return said;
        AgvnAutoRules.plan(s::putExtra, state, next);
        AgvnGoodConfig.save(a, s, state);
        s.saveData();
        return (said.isEmpty() ? "" : said + "\n") + a.getString(R.string.agvn_nc_auto_next, next.label);
    }

    /**
     * A start, before the game's settings are read; {@code own}: the app made it itself, so nothing new is tried. The
     * line for the session's events, or null.
     */
    static String atLaunch(Activity a, Shortcut s, boolean own) {
        String now = s.getExtra(AgvnAutoRules.EXTRA);
        boolean library = AgvnSafeStart.tries(s::getExtra); // its trial goes first, alone
        if (now.isEmpty() || now.equals(AgvnAutoRules.DUE) && (own || library || !AgvnAutoStart.on(s))) return null;
        Properties state = AgvnGoodConfig.load(a, s);
        String label = AgvnRepair.label(state);
        int did = AgvnAutoRules.start(s::getExtra, s::putExtra, state, () -> settings(s), () -> AgvnRepair.snapshot(s),
                library, fix -> AgvnFixApply.apply(a, s, fix, state));
        AgvnGoodConfig.save(a, s, state); // the activity saves the game after this
        if (did == 0) return null;
        String line = did > 0 ? a.getString(R.string.agvn_nc_auto_trying, AgvnRepair.label(state))
                : a.getString(R.string.agvn_nc_auto_undone, label);
        Toast.makeText(a, line, Toast.LENGTH_LONG).show();
        return "Tự sửa lỗi (" + AgvnRepair.symptom(state) + " đã làm hỏng " + AgvnAutoRules.times(state) + " lần mở): " + line;
    }

    /**
     * The end of a session with the app's own trial on, before the doctor reads it ({@code ran}: the settings it ran
     * with). True when the fix went back: the library then says so, and nothing else is asked. Else the session is read as
     * any other, the fix kept on the game when it got going with it.
     */
    static boolean ended(Context ctx, Shortcut s, AgvnEvidence ev, Map<String, String> ran) {
        Properties state = AgvnGoodConfig.load(ctx, s);
        if (!AgvnAutoRules.on(state) || AgvnDoctorStore.relaunchAsked(ctx, s, AgvnSessionTrack.startMs())) return false;
        String label = AgvnRepair.label(state);
        boolean problem = AgvnDoctor.catalog(ctx).find(ev) != null;
        Properties trial = new Properties();
        trial.putAll(state); // the verdict forgets which fix it was
        int says = 0;
        if (AgvnRepairEnd.ranWithTrial(s, state, ran) && unchanged(s, ran)) {
            says = AgvnAutoRules.end(s::putExtra, state, ev, problem, settings(s));
        } else { // the player set the game up anew: these are its settings now
            AgvnRepair.clear(state);
            s.putExtra(AgvnAutoRules.EXTRA, null);
        }
        if (says < 0) AgvnFailedFix.ended(state, ran, AgvnRepairEnd.endedTooSoon(ev, problem), AgvnUpdater.installedCode(ctx));
        AgvnGoodConfig.save(ctx, s, state);
        s.saveData();
        if (says != 0) AgvnSessionLog.event("Tự sửa lỗi: app tự thử \"" + label + "\", game "
                + (says > 0 ? "chạy được " + ev.seconds + " giây: giữ cách này"
                : "vẫn hỏng lúc mở (sau " + ev.seconds + " giây): trả cấu hình về như trước"));
        if (says != 0) AgvnFixMemory.trial(ctx, trial, says > 0);
        if (says >= 0) return false;
        Map<String, String> params = AgvnAutoRules.params(state);
        params.put(UNDONE, label);
        AgvnProblemCatalog.Finding f = AgvnDoctor.catalog(ctx).finding(AgvnAutoRules.problem(state), params);
        if (f != null) AgvnDoctorStore.ask(ctx, s, f);
        return true;
    }

    /** The player reports a problem over a game that plays with the app's own fix: that one helped, and stays. */
    static boolean helped(Properties state) {
        long now = System.currentTimeMillis();
        return AgvnAutoRules.on(state) && AgvnSessionTrack.started() && AgvnSessionTrack.seconds(now) >= AgvnEvidence.GOOD_AFTER_S
                && AgvnSessionTrack.msSinceFrame(now) < AgvnEvidence.FROZEN_S * 1000;
    }

    /** The game's settings are those of {@code before} still. */
    private static boolean unchanged(Shortcut s, Map<String, String> before) {
        return AgvnGoodConfig.changed(AgvnGoodConfig.asRun(before, s.container),
                AgvnGoodConfig.asRun(AgvnGoodConfig.snapshot(s), s.container)).isEmpty();
    }

    private static String settings(Shortcut s) {
        return AgvnAutoRules.settings(s.container.id, AgvnGoodConfig.asRun(AgvnRepair.snapshot(s), s.container));
    }
}
