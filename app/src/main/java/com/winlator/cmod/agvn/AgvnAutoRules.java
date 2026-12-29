/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The rules of {@link AgvnAutoFix}, kept in the game's doctor state ("auto." keys): how often in a row the same problem
 * stopped the game at its start with the same settings, which fix the app may then try by itself, what a start does with
 * it and what the session's end says of it. Pure Java.
 */
final class AgvnAutoRules {
    /** The game's extra while its next start has something to do here: any other start reads no file. */
    static final String EXTRA = "agvnAutoFix";
    /** {@link #EXTRA}: a fix is to be tried; it runs and no end was seen yet; it stays, for an end that told nothing. */
    static final String DUE = "due", RUNS = "runs", ON = "on";
    private static final String PREFIX = "auto.", PROBLEM = "auto.problem", PARAM = "auto.param.", TIMES = "auto.times",
            SETTINGS = "auto.settings", NEXT = "auto.next", LABEL = "auto.label", TO = "auto.to";
    /** A problem stopped the game this often in a row: its next start tries a fix. */
    static final int TWICE = 2;
    /**
     * What the app may try by itself. Never the game's original settings, another Wine or way to run (its saves move with
     * it), its mods or another exe, a lower Đồ họa step, a part to download or a file in the game's folder: a fix not
     * named here is only ever a button.
     */
    static final List<String> FIXES = Arrays.asList("restore-good", AgvnGoodParts.FIX, "dxvk-other", "dxvk-old", "dxvk-back",
            "driver-other", "render-auto", "godot-renderer", "godot-angle", "godot-undo", "wrapper-constants", "wrapper-clip",
            AgvnEmulatorNoExec.FIX, AgvnBox64Spin.FIX, "wincomponent", AgvnMediaFoundation.FIX, AgvnGpuAlloc.FIX,
            AgvnPresentSync.FIX_NO_WAIT, "ue-wait", AgvnLargeAddress.FIX);
    /** The same, but they cost speed or RAM: not for a game that has run well with the very settings it now fails with. */
    static final List<String> SLOWER = Arrays.asList("emulator-stable", AgvnLockFixes.ORDER, AgvnLockFixes.ESYNC, "wined3d",
            "present-sync", "unity-quality-own", "quality-up", AgvnUnityGc.FIX, AgvnTurnipChips.EARLY);

    private AgvnAutoRules() {}

    /** The game failed as it started: not one the player or the app stopped, nor one that still took in its data. */
    static boolean atStart(AgvnEvidence ev) {
        if (ev.stopped || ev.killedReason >= 0) return false;
        if (ev.noStart() || AgvnGpuLost.atStart(ev)) return true;
        if (ev.endedEarly()) return ev.calmMs >= AgvnEvidence.CALM_MS || !ev.windowSeen;
        return (ev.frozeAtEnd() || ev.loadingOnly()) && !ev.stillLoading()
                && ev.seconds - ev.frozenS < AgvnEvidence.GOOD_AFTER_S;
    }

    /**
     * {@link #atStart}, and surely so: what the app counts before it changes a game's settings unasked. Not one that
     * showed its picture for some seconds, then nothing new while the player pressed a few times and left, or closed
     * with exit code 0: a game that draws only when it has something new looks the same ({@link AgvnEvidence#leftAlone}).
     * The library still asks about that one.
     */
    static boolean surelyAtStart(AgvnEvidence ev) {
        boolean waits = ev.loadingOnly() && !ev.frozeAtEnd() && (ev.started || ev.bigWindowSeen)
                && (ev.playerQuit || ev.exitClean);
        return atStart(ev) && (!waits || ev.endedEarly() || AgvnGpuLost.atStart(ev));
    }

    /** A session ended with {@code problem}; another one, other settings or a game that had got going begin anew. */
    static void count(Properties state, String problem, Map<String, String> params, boolean atStart, String settings) {
        int times = problem.equals(problem(state)) && settings.equals(state.getProperty(SETTINGS)) ? times(state) + 1 : 1;
        forget(state);
        if (!atStart) return;
        state.setProperty(PROBLEM, problem);
        state.setProperty(TIMES, String.valueOf(times));
        state.setProperty(SETTINGS, settings);
        for (Map.Entry<String, String> e : params.entrySet()) state.setProperty(PARAM + e.getKey(), e.getValue());
    }

    /** The game ran well ({@link AgvnGoodConfig#setGood}), or fails after its start: nothing to try unasked. */
    static void forget(Properties state) {
        for (String key : state.stringPropertyNames()) if (key.startsWith(PREFIX)) state.remove(key);
    }

    static String problem(Properties state) {
        return state.getProperty(PROBLEM, "");
    }

    static int times(Properties state) {
        return Integer.parseInt(state.getProperty(TIMES, "0"));
    }

    /** The values the problem's texts use, as the last session that failed left them. */
    static Map<String, String> params(Properties state) {
        Map<String, String> params = new LinkedHashMap<>();
        for (String key : state.stringPropertyNames())
            if (key.startsWith(PARAM)) params.put(key.substring(PARAM.length()), state.getProperty(key));
        return params;
    }

    /**
     * The first of {@code fixes} to try for {@code problem} on a game whose settings are {@code settings}; null when it is
     * not time, or none is left to the app.
     */
    static AgvnFixes.Fix next(Properties state, String problem, String settings, List<AgvnFixes.Fix> fixes, boolean ranWell) {
        if (times(state) < TWICE || !problem.equals(problem(state)) || !settings.equals(state.getProperty(SETTINGS))
                || !AgvnRepair.trying(state).isEmpty()) return null;
        Set<String> tried = problem.equals(AgvnRepair.symptom(state)) ? AgvnRepair.tried(state) : Collections.emptySet();
        for (AgvnFixes.Fix fix : fixes)
            if ((FIXES.contains(fix.id) || !ranWell && SLOWER.contains(fix.id)) && !tried.contains(fix.id)) return fix;
        return null;
    }

    /** {@code fix} is what the next start tries. */
    static void plan(BiConsumer<String, String> put, Properties state, AgvnFixes.Fix fix) {
        state.setProperty(NEXT, fix.id);
        state.setProperty(LABEL, fix.label);
        state.setProperty(TO, fix.to != null ? fix.to : "");
        put.accept(EXTRA, DUE);
    }

    /** The player took a button of the box that names the plan: the next start does what that one says, and only that. */
    static void unplan(BiConsumer<String, String> put, Properties state) {
        if (!planned(state)) return;
        for (String key : new String[]{NEXT, LABEL, TO}) state.remove(key);
        put.accept(EXTRA, null);
    }

    /** The next start tries a fix ({@link #plan}). */
    static boolean planned(Properties state) {
        return state.containsKey(NEXT);
    }

    /** The trial in {@code state} is the app's own ({@link AgvnRepair#AUTO}). */
    static boolean on(Properties state) {
        return state.containsKey(AgvnRepair.AUTO) && !AgvnRepair.trying(state).isEmpty();
    }

    /**
     * A start of a game with {@link #EXTRA} ({@code extra}, {@code put}: its extras; {@code settings}, {@code all}: its
     * settings now, as one value and each). 1: it runs with a fix on trial, the one planned, which {@code apply} puts on
     * the game, or one no end told anything of; -1: the fix went back, as its start did not come up, or as this start is
     * one without "Tra tệp nhanh" ({@code library}); 0: neither.
     */
    static int start(Function<String, String> extra, BiConsumer<String, String> put, Properties state,
            Supplier<String> settings, Supplier<Map<String, String>> all, boolean library, Predicate<AgvnFixes.Fix> apply) {
        String was = extra.apply(EXTRA);
        put.accept(EXTRA, null);
        if (was.equals(DUE)) {
            AgvnFixes.Fix fix = new AgvnFixes.Fix(state.getProperty(NEXT, ""), state.getProperty(LABEL, ""), state.getProperty(TO));
            for (String key : new String[]{NEXT, LABEL, TO}) state.remove(key);
            if (fix.id.isEmpty() || !settings.get().equals(state.getProperty(SETTINGS)) || !AgvnRepair.trying(state).isEmpty())
                return 0; // the player set the game up anew since
            AgvnRepair.begin(state, problem(state), all.get());
            if (!apply.test(fix)) return 0;
            AgvnRepair.trying(state, fix);
        } else if (!on(state) || !settings.get().equals(state.getProperty(AgvnRepair.AUTO))) {
            if (on(state)) AgvnRepair.clear(state); // the same: what is on the game now is the player's
            return 0;
        } else if ("1".equals(extra.apply(AgvnSafeStart.EXTRA_PENDING)) && (was.equals(RUNS) || library)) {
            back(put, state);
            return -1;
        }
        state.setProperty(AgvnRepair.AUTO, settings.get());
        put.accept(EXTRA, RUNS);
        return 1;
    }

    /**
     * A session with the app's own trial on ended: 1, the game got going with the fix, which stays; -1, it failed at its
     * start again, and the fix went back; 0, nothing told (the player left at once): the trial goes on. {@code problem}:
     * the doctor's list knows how it ended.
     */
    static int end(BiConsumer<String, String> put, Properties state, AgvnEvidence ev, boolean problem, String settings) {
        boolean played = ev.good() || problem && (ev.started || ev.bigWindowSeen);
        int says = problem && atStart(ev) || AgvnRepairEnd.endedTooSoon(ev, problem) ? -1
                : played && ev.seconds >= AgvnEvidence.GOOD_AFTER_S ? 1 : 0;
        put.accept(EXTRA, says == 0 ? ON : null);
        if (says < 0) back(put, state);
        else if (says > 0) AgvnRepair.clear(state);
        else state.setProperty(AgvnRepair.AUTO, settings);
        return says;
    }

    /** The settings from before the trial are back on the game; its fix stays tried. */
    private static void back(BiConsumer<String, String> put, Properties state) {
        AgvnRepair.restore(put, AgvnRepairEnd.goingBack(state));
        AgvnRepair.stopTrying(state);
    }

    /** The environment and settings a game starts with, as one value; not its keys and HUD, which change as it plays. */
    static String settings(int container, Map<String, String> now) {
        StringBuilder all = new StringBuilder().append(container);
        for (String key : AgvnRepair.keys())
            if (!AgvnGoodConfig.IN_GAME.contains(key)) all.append('\n').append(key).append('=').append(now.getOrDefault(key, ""));
        return Integer.toHexString(all.toString().hashCode());
    }
}
