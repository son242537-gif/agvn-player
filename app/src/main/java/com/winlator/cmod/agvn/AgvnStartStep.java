/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import java.util.Map;

/**
 * Which step a Windows game's start stopped at, told in the player's words at the library ({@link AgvnDoctorDialog})
 * and in su-kien.txt. "The game does not start" said the same of Wine that never came up and of a game that closed on
 * its title screen, though the first needs other settings of the app and the second mostly another way to draw.
 */
final class AgvnStartStep {
    /** Finding parameters: the step, and after how many seconds the game ended. They travel with it to the library. */
    static final String STEP = "startStep", SECONDS = "startSeconds";
    static final String WINE = "wine", WINDOW = "window", PICTURE = "picture", SHOWN = "shown";

    private AgvnStartStep() {}

    /** Puts the step into {@code ev}'s parameters; {@code desktop}: Wine's own desktop drew, so Windows was up. */
    static void into(AgvnEvidence ev, boolean desktop) {
        String step = of(ev, desktop);
        if (step == null) return;
        ev.params.put(STEP, step);
        ev.params.put(SECONDS, String.valueOf(ev.seconds));
    }

    /**
     * Pure: the step, or null for a session that did not fail as it started: one that played for a minute, one the
     * player left with its picture there, one Android ended, a "Chạy nhẹ" game, or one whose frames the app cannot see.
     */
    static String of(AgvnEvidence ev, boolean desktop) {
        if (ev.unseen || ev.killedReason >= 0 || !ev.runner.isEmpty()) return null;
        if (ev.started) return ev.endedEarly() ? SHOWN : null;
        boolean window = ev.windowSeen || ev.bigWindowSeen;
        if (window) return ev.playerQuit || ev.seconds < AgvnEvidence.GOOD_AFTER_S ? PICTURE : null;
        return desktop || ev.crashed ? WINDOW : WINE; // a crash in Wine's log: a program ran
    }

    /** The words for the step in {@code params}, 0 for none. {@link R.string#agvn_nc_step_shown} takes the seconds. */
    static int text(Map<String, String> params) {
        String step = params.get(STEP);
        if (step == null) return 0;
        switch (step) {
            case WINE: return R.string.agvn_nc_step_wine;
            case WINDOW: return R.string.agvn_nc_step_window;
            case PICTURE: return R.string.agvn_nc_step_picture;
            case SHOWN: return R.string.agvn_nc_step_shown;
            default: return 0;
        }
    }

    /** For su-kien.txt, after the problem: the step and {@code times} ({@link AgvnLaunchSteps#reached}); "" for none. */
    static String note(Map<String, String> params, String times) {
        String step = params.get(STEP);
        if (step == null) return "";
        String what = WINE.equals(step) ? "Wine chưa hiện gì" : WINDOW.equals(step) ? "Wine đã chạy, game chưa hiện cửa sổ"
                : PICTURE.equals(step) ? "game có cửa sổ, chưa lên hình" : "game đã lên hình rồi tắt";
        return " (dừng ở bước: " + what + ", giây " + params.get(SECONDS) + "; " + times + ")";
    }
}
