/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import org.junit.Before;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** One game of the library, what the app tries on it by itself, and how its sessions end ({@link AgvnAutoFix}'s tests). */
abstract class AgvnAutoFixGame {
    /** What each fix the app may try by itself sets on the game (AgvnFixApply, AgvnRepairFixes). */
    static final Map<String, String> SETS = new HashMap<>();
    static {
        for (String id : Arrays.asList("dxvk-other", "dxvk-old")) SETS.put(id, "dxwrapperConfig");
        for (String id : Arrays.asList("wined3d", "dxvk-back")) SETS.put(id, "dxwrapper");
        for (String id : Arrays.asList("driver-other", AgvnGpuAlloc.FIX, AgvnPresentSync.FIX_NO_WAIT, "present-sync",
                AgvnGoodParts.FIX))
            SETS.put(id, "graphicsDriverConfig");
        for (String id : Arrays.asList("ue-wait", "godot-renderer", "godot-angle", "godot-undo")) SETS.put(id, "execArgs");
        for (String id : Arrays.asList("render-auto", "wrapper-constants", "wrapper-clip", AgvnMediaFoundation.FIX,
                AgvnLargeAddress.FIX, AgvnLockFixes.ORDER, AgvnLockFixes.ESYNC, AgvnUnityGc.FIX,
                AgvnTurnipChips.EARLY)) SETS.put(id, "envVars");
        for (String id : Arrays.asList(AgvnEmulatorNoExec.FIX, AgvnBox64Spin.FIX)) SETS.put(id, "emulator");
        SETS.put("emulator-stable", "fexcorePreset");
        SETS.put("wincomponent", "wincomponents");
        SETS.put("unity-quality-own", AgvnUnityQuality.EXTRA_OWN);
        SETS.put("quality-up", "screenSize");
        SETS.put("restore-good", "envVars");
    }

    /** The library entry's extras and the doctor's state of one game. */
    final Map<String, String> game = new HashMap<>();
    Properties state = new Properties();
    AgvnProblemCatalog catalog;

    @Before
    public void aGameOfTheLibrary() throws IOException {
        try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath(),
                StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        game.put("screenSize", "1280x720");
        game.put("envVars", "WINEDEBUG=-all");
        game.put("execArgs", "-nolog");
    }

    /** A session that ended with {@code problem}: the fix the library's box then names for the next start, or null. */
    String fails(String problem, AgvnEvidence ev) {
        AgvnAutoRules.count(state, problem, Collections.emptyMap(), AgvnAutoRules.surelyAtStart(ev), settings());
        return box(problem);
    }

    /** The library's box over {@code problem}, its buttons as AgvnFixes makes them for a game all of them fit. */
    String box(String problem) {
        List<AgvnFixes.Fix> fixes = new ArrayList<>();
        for (String id : catalog.byId(problem).fixes) if (!AgvnGoodConfig.tried(state).contains(id)) fixes.add(fix(id));
        AgvnFixes.Fix next = AgvnAutoRules.next(state, problem, settings(), fixes, false);
        if (next != null) AgvnAutoRules.plan(this::put, state, next);
        return next == null ? null : next.id;
    }

    /** "Chơi". */
    int tap() {
        if (extra(AgvnAutoRules.EXTRA).isEmpty()) return 0;
        return AgvnAutoRules.start(this::extra, this::put, state, this::settings, () -> AgvnGoodConfig.snapshot(this::extra),
                false, fix -> {
                    Map<String, String> was = AgvnGoodConfig.snapshot(this::extra);
                    put(SETS.get(fix.id), fix.to);
                    AgvnGoodConfig.addTried(state, fix.id, was, AgvnGoodConfig.snapshot(this::extra));
                    return true;
                });
    }

    int ends(AgvnEvidence ev, boolean problem) {
        int says = AgvnAutoRules.end(this::put, state, ev, problem, settings());
        if (says >= 0) return says;
        game.values().removeIf(String::isEmpty);
        return says;
    }

    String settings() {
        return AgvnAutoRules.settings(1, AgvnGoodConfig.snapshot(this::extra));
    }

    String extra(String name) {
        String value = game.get(name);
        return value != null ? value : "";
    }

    void put(String name, String value) {
        if (value != null) game.put(name, value);
        else game.remove(name);
    }

    static AgvnEvidence crash(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.crashed = ev.endedByGame = ev.started = ev.windowSeen = true;
        ev.seconds = seconds;
        return ev;
    }

    /** Its logo for {@code shown} seconds, then nothing for 50 s while the player taps on. */
    static AgvnEvidence froze(int shown) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.windowSeen = ev.playerQuit = true;
        ev.seconds = shown + 53;
        ev.shownS = shown;
        ev.frozenS = 50;
        ev.frozenPresses = 9;
        return ev;
    }

    static AgvnEvidence never() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.seconds = 9;
        return ev;
    }

    static AgvnEvidence good(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.windowSeen = ev.bigWindowSeen = ev.playerQuit = true;
        ev.seconds = seconds;
        return ev;
    }

    static AgvnEvidence left(int seconds) {
        return good(seconds);
    }

    static AgvnEvidence stopped(AgvnEvidence ev) {
        ev.stopped = true;
        return ev;
    }

    static AgvnFixes.Fix fix(String id) {
        return new AgvnFixes.Fix(id, id, id);
    }
}
