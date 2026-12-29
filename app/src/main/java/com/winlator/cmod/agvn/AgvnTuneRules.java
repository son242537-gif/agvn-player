/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The rules of {@link AgvnTune}: which change a slow game tries next, how its frame rate is measured, what counts as
 * clearly faster, and what goes back. The change on trial is a trial of {@link AgvnRepair} marked {@link #MEASURE}; what
 * was kept or did not help stays with the game's doctor state ("tune." keys). Pure Java.
 */
final class AgvnTuneRules {
    /** On a trial the app measures: the problem it is for ("slow-gpu"), the frame rate before, the settings with it. */
    static final String MEASURE = AgvnRepair.PREFIX + ".measure", FPS = MEASURE + ".fps", WITH = MEASURE + ".with";
    /** The sessions that ended before there was enough to measure. */
    private static final String UNTOLD = MEASURE + ".untold";
    private static final String TRIED = "tune.tried", WAS = "tune.was.", SET = "tune.set.", UNDONE = "tune.undone";
    /** The problem of "Tự sửa lỗi" such a trial is for: there the player can end it at any time. */
    static final String SYMPTOM = "report-slow";
    /**
     * What may be tried, in this order: the picture stays as it is until nothing else is left. Only settings that go back
     * whole; no other way to run, download or file of the game.
     */
    static final List<String> FIXES = Arrays.asList("render-gmem", "dxvk-arm64ec", "emulator-fast", "quality-down");
    /** Clearly faster: this much of what it was, and this many frames a second more. */
    static final double BETTER = 1.15, BETTER_FPS = 2;
    /** This many sessions too short to measure: the change goes back. */
    static final int UNTOLD_MOST = 3;

    private AgvnTuneRules() {}

    /**
     * The slowest steady minute of a session: the bar over a slow game speaks of such a minute, so the two compare. Three
     * minutes of play are read, and a poll that does not count (a still screen, a hot phone) starts the minute anew.
     */
    static final class Meter {
        static final int ENOUGH = 2 * AgvnSlowWatch.WINDOW + 1; // steady minutes that end 5 s apart: 3 minutes in a row
        private final ArrayDeque<Double> minute = new ArrayDeque<>();
        private int minutes;
        private double slowest = -1;

        /** True once there is enough. */
        boolean feed(double fps, boolean counts) {
            if (!counts || fps < AgvnSlowWatch.STILL_FPS) {
                minute.clear();
                return enough();
            }
            minute.addLast(fps);
            if (minute.size() > AgvnSlowWatch.WINDOW) minute.removeFirst();
            if (minute.size() == AgvnSlowWatch.WINDOW) {
                List<Double> sorted = new ArrayList<>(minute);
                Collections.sort(sorted);
                double median = sorted.get(sorted.size() / 2); // as AgvnSlowWatch.median
                slowest = minutes++ == 0 ? median : Math.min(slowest, median);
            }
            return enough();
        }

        private boolean enough() {
            return minutes >= ENOUGH;
        }

        double slowest() {
            return slowest;
        }
    }

    static boolean better(double before, double after) {
        return before > 0 && after >= before * BETTER && after >= before + BETTER_FPS;
    }

    /** The first of {@code fixes} to try and measure, not one measured on this game before; null when none is left. */
    static AgvnFixes.Fix next(Properties state, List<AgvnFixes.Fix> fixes) {
        List<String> tried = Arrays.asList(state.getProperty(TRIED, "").split(";"));
        for (String id : FIXES)
            for (AgvnFixes.Fix fix : fixes)
                if (fix.id.equals(id) && !tried.contains(AgvnFailedFix.key(fix.id, fix.to))) return fix;
        return null;
    }

    /** The trial just put on ({@link AgvnRepair#trying(Properties, AgvnFixes.Fix)}) is one the app measures. */
    static void measure(Properties state, String problem, double fps, String settings) {
        state.setProperty(MEASURE, problem);
        state.setProperty(FPS, String.valueOf(fps));
        state.setProperty(WITH, settings);
    }

    static boolean on(Properties state) {
        return state.containsKey(MEASURE) && !AgvnRepair.trying(state).isEmpty();
    }

    static double before(Properties state) {
        try {
            return Double.parseDouble(state.getProperty(FPS, ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** The trial is no longer one the app measures: it ended, or the player's answer goes for it. */
    static void forget(Properties state) {
        for (String key : new String[]{MEASURE, FPS, WITH, UNTOLD}) state.remove(key);
    }

    /** The change on trial was measured, and is not tried on this game again by itself, faster or not. */
    static void measured(Properties state) {
        String key = AgvnFailedFix.key(AgvnRepair.trying(state), state.getProperty(AgvnRepair.TO)), was = state.getProperty(TRIED, "");
        if (!Arrays.asList(was.split(";")).contains(key)) state.setProperty(TRIED, was.isEmpty() ? key : was + ";" + key);
    }

    /**
     * A session with the trial on ended and it was not measured: true when the change has to go back, as the game had a
     * problem with it or no session was long enough.
     */
    static boolean goesBack(Properties state, boolean problem) {
        int untold = Integer.parseInt(state.getProperty(UNTOLD, "0")) + 1;
        state.setProperty(UNTOLD, String.valueOf(untold));
        return problem || untold >= UNTOLD_MOST;
    }

    /**
     * The settings {@code before} the trial became {@code now} for good: what differs is kept to go back to
     * ({@link #undo}), and of a setting changed twice the first value, unless the player changed it in between.
     */
    static void keep(Properties state, Map<String, String> before, Map<String, String> now) {
        for (String key : AgvnRepair.keys()) {
            String was = before.getOrDefault(key, ""), is = now.getOrDefault(key, "");
            if (AgvnGoodConfig.IN_GAME.contains(key) || was.equals(is)) continue;
            if (!was.equals(state.getProperty(SET + key))) state.setProperty(WAS + key, was);
            state.setProperty(SET + key, is);
        }
    }

    /** Some setting of the game is still as {@link #keep} left it. */
    static boolean canUndo(Properties state, Function<String, String> extra) {
        for (String key : AgvnRepair.keys()) if (isOurs(state, extra, key)) return true;
        return false;
    }

    /** Every setting that is still as {@link #keep} left it goes back; what the player changed since stays. */
    static void undo(Properties state, Function<String, String> extra, BiConsumer<String, String> put) {
        for (String key : AgvnRepair.keys()) {
            if (isOurs(state, extra, key)) put.accept(key, AgvnGoodConfig.own(Collections.singletonMap(key, state.getProperty(WAS + key)), key));
            state.remove(WAS + key);
            state.remove(SET + key);
        }
    }

    private static boolean isOurs(Properties state, Function<String, String> extra, String key) {
        String set = state.getProperty(SET + key);
        return set != null && set.equals(extra.apply(key));
    }

    /** The game runs with settings that went back meanwhile: its session leaves no good ones ({@link AgvnDoctor}). */
    static void wentBack(Properties state) {
        state.setProperty(UNDONE, "1");
    }

    static boolean isBack(Properties state) {
        return state.containsKey(UNDONE);
    }

    /** The session is over. True when {@code state} changed. */
    static boolean over(Properties state) {
        return state.remove(UNDONE) != null;
    }
}
