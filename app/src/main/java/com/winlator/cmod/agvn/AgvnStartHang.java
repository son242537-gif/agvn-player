/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.view.View;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * A Windows game that stands still as it starts: a bar offers "Mở lại game" in one tap. A Unity 6000.3 game stopped for
 * good at its logo in 1 start of 13, any other start was well: its garbage collector waits for a thread that never
 * answers ({@link AgvnUnityGc}). The player saw a dead logo, and the app offered six changes to the game's settings, none
 * of which can help there.
 *
 * <p>The sign is the CPU counter of the game's main thread: it does not move, for {@link #POLLS} of
 * {@link AgvnSlowWatch}'s polls, no other thread works, no frame comes and no data is taken in. A game that loads,
 * however slowly, runs on its main thread: Kameko, still for 3.5 minutes, took 10% of a core ({@link AgvnFrozenRest}).
 * Only while the game starts: before it showed anything of its own, or, for a Unity game, within a minute of its first
 * frame. A picture that nothing changes may be all another game has to show, and Unity's start window waits for a
 * press.
 *
 * <p>It asks and never does it alone: some games are black for minutes while they load, and would begin anew. Once a
 * session. A game that stands still again before it has run well is not helped by yet another start: the bar then names the
 * next fix of "froze-waiting", tried as "Tự sửa lỗi" tries it ({@link AgvnRepair}).
 */
final class AgvnStartHang {
    /** The fix "Mở lại game", which changes nothing of the game's. */
    static final String FIX = "start-again";
    private static final String PROBLEM = "froze-waiting", QUIET = "hangQuiet";
    /** Polls in a row that find the game at rest: 40 s to ask; 10 s, and the bar for a black screen lets this one go first. */
    static final int POLLS = 8, SOON = 2;
    /** Under this share of a core the main thread did nothing: its counter counts in steps of 10 ms. */
    static final double NOTHING = 0.005;
    private static volatile int rests;
    private static volatile boolean first;
    private static volatile View bar;
    private static boolean asked, answers;

    private AgvnStartHang() {}

    /** A game starts (AgvnSessionTrack.start). */
    static void reset() {
        rests = 0;
        first = asked = answers = false;
        bar = null;
    }

    /** The game stands still, as far as the last poll tells: also why its session ended, for {@link AgvnEvidence}. */
    static boolean hung() {
        return rests >= POLLS;
    }

    /**
     * The bar for a black screen waits for this one: a Unity game that stands still black. Its fix would come with a new
     * start, which alone mostly helps, and would stay on the game for that.
     */
    static boolean goesFirst() {
        return first;
    }

    /** {@link AgvnSlowWatch} polled the game, on its own thread. */
    static void sampled(XServerDisplayActivity a, Shortcut s, AgvnSlowWatch.Sample poll) {
        long now = System.currentTimeMillis();
        boolean rests = atRest(poll), unity = rests && "UNITY".equals(AgvnEngineLogs.engine(s));
        if (!AgvnFrozenRest.still(poll)) hide(a); // it draws
        if (count(poll, unity, rests && starts(unity, now) && !waits(now))) ask(a, s, poll);
    }

    /** One more poll, in which the game {@code stands} still as it starts, or not: true when it is time to ask. */
    static boolean count(AgvnSlowWatch.Sample poll, boolean unity, boolean stands) {
        if (!AgvnFrozenRest.still(poll)) first = false;
        rests = stands ? rests + 1 : 0;
        if (rests == SOON) first = unity;
        if (rests < POLLS || asked) return false;
        asked = true;
        return true;
    }

    /** The main thread ran nothing, no thread worked and no frame came. Pure Java. */
    static boolean atRest(AgvnSlowWatch.Sample poll) {
        return AgvnFrozenRest.still(poll) && poll.main >= 0 && poll.main < NOTHING && poll.cpu < AgvnFrozenRest.REST;
    }

    private static boolean starts(boolean unity, long now) {
        long shown = AgvnSessionTrack.firstFrameMs();
        return starts(unity, AgvnOwnWindow.seen(), AgvnOwnWindow.framed(), AgvnBlackScreen.blank(),
                shown == 0 ? 0 : now - AgvnSessionTrack.msSinceFrame(now) - shown);
    }

    /**
     * The game has not got past its start: it has {@code seen} nothing of its own on the screen, or it is a Unity game
     * whose frames ({@code framed}; its window is {@code blank} before them) came for less than a minute. Pure Java.
     */
    static boolean starts(boolean unity, boolean seen, boolean framed, boolean blank, long shownMs) {
        return !seen || unity && (framed || blank) && shownMs < AgvnEvidence.GOOD_AFTER_S * 1000;
    }

    /** Something else explains the rest: a message box, a crash, a refused screen, data that comes in, the app's own ⏸. */
    private static boolean waits(long now) {
        List<String> wine = AgvnWineTail.get().lines();
        answers |= AgvnBlackScreenRules.boxShown(wine) || AgvnBlackScreenRules.refused(wine); // the tail forgets
        return answers || !AgvnWineTail.get().crash().isEmpty() || AgvnSessionTrack.engineCrash() != null
                || AgvnGamePause.isPaused() || AgvnStillLoading.now(now)
                || AgvnFileLoad.loadingNow(SystemClock.uptimeMillis(), AgvnBlackScreenRules.LOADING_SAMPLE_MS);
    }

    static AgvnFixes.Fix fix(Context a) {
        return new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_start_again), null);
    }

    /** Off the UI thread: the fixes read the game's folder. */
    private static void ask(XServerDisplayActivity a, Shortcut s, AgvnSlowWatch.Sample poll) {
        Properties state = AgvnGoodConfig.load(a, s);
        AgvnProblemCatalog.Finding f = AgvnDoctor.catalog(a).finding(PROBLEM, Collections.emptyMap());
        boolean again = AgvnGoodConfig.tried(state).contains(FIX), quiet = "1".equals(state.getProperty(QUIET));
        List<AgvnFixes.Fix> left = !again ? Collections.singletonList(fix(a))
                : f == null ? Collections.emptyList() : AgvnRepair.left(a, s, f, state);
        AgvnSessionLog.event("Game đứng hẳn lúc nạp: " + POLLS * AgvnSlowWatch.POLL_S + " giây không vẽ khung nào, luồng"
                + " chính của game không chạy chút nào (luồng bận nhất " + Math.round(poll.cpu * 100) + "% một nhân), cũng"
                + " không nạp thêm gì. " + (again ? "Đã mở lại một lần mà vẫn vậy. " : "")
                + (left.isEmpty() ? "Không còn cách nào để hỏi" : "Hỏi: " + left.get(0).label)
                + (quiet ? " (không hiện thanh: game đã chọn \"Để vậy, không hỏi lại\")" : ""));
        if (left.isEmpty()) first = false;
        else if (!quiet) a.runOnUiThread(() -> show(a, s, f, left.get(0), again));
    }

    private static void show(XServerDisplayActivity a, Shortcut s, AgvnProblemCatalog.Finding f, AgvnFixes.Fix fix,
            boolean again) {
        if (!hung()) return; // it went on after all
        int seconds = (int) (POLLS * AgvnSlowWatch.POLL_S);
        bar = AgvnWarningBar.show(a, a.getString(again ? R.string.agvn_nc_hang_again_title : R.string.agvn_nc_hang_title),
                again ? a.getString(R.string.agvn_nc_hang_again_detail) : a.getString(R.string.agvn_nc_hang_detail, seconds),
                new AgvnWarningBar.Choice(fix.label, () -> startAgain(a, s, f, fix)),
                new AgvnWarningBar.Choice(R.string.agvn_black_wait, null),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_keep, () -> {
                    Properties state = AgvnGoodConfig.load(a, s);
                    state.setProperty(QUIET, "1");
                    AgvnGoodConfig.save(a, s, state);
                }));
    }

    /** One tap. The game ends at once: a main thread at rest answers no request to close, and has nothing to save yet. */
    private static void startAgain(XServerDisplayActivity a, Shortcut s, AgvnProblemCatalog.Finding f, AgvnFixes.Fix fix) {
        Properties state = AgvnGoodConfig.load(a, s);
        if (fix.id.equals(FIX)) AgvnFixApply.apply(a, s, fix, state);
        else if (PROBLEM.equals(AgvnRepair.symptom(state)) && !AgvnRepair.trying(state).isEmpty())
            AgvnRepair.next(a, s); // the fix on trial did not help: it goes back, and this one comes
        else if (!AgvnRepair.start(a, s, f, fix)) return;
        AgvnDoctor.requestRelaunch(a, s);
        a.agvnExitNow();
    }

    private static void hide(Activity a) {
        View shown = bar;
        if (shown == null) return;
        bar = null;
        a.runOnUiThread(() -> {
            if (shown.getParent() != null) AgvnWarningBar.hide(a);
        });
    }
}
