/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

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
import java.util.Set;
import java.util.TreeSet;

/** A game stopped twice by the same problem: its next start tries a fix, which stays when it helps and goes when not. */
public class AgvnAutoFixTest {
    /** What each fix the app may try by itself sets on the game (AgvnFixApply, AgvnRepairFixes). */
    private static final Map<String, String> SETS = new HashMap<>();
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
    private final Map<String, String> game = new HashMap<>();
    private Properties state = new Properties();
    private AgvnProblemCatalog catalog;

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

    @Test
    public void theSecondFailureOfAKindHasTheNextStartTryAFixAndItStaysWhenTheGameRuns() {
        assertNull("once: only the buttons, as before", fails("froze-waiting", froze(5)));
        assertEquals("an ordinary start", 0, tap());
        assertEquals("the first of its fixes that the app may try", AgvnUnityGc.FIX, fails("froze-waiting", froze(5)));
        assertEquals("nothing on the game before the player taps Chơi", "WINEDEBUG=-all", game.get("envVars"));

        assertEquals(1, tap());
        assertEquals(AgvnUnityGc.FIX, game.get("envVars"));
        assertEquals(AgvnUnityGc.FIX, AgvnRepair.label(state)); // the line on the screen names it
        assertEquals("a minute of play", 1, ends(good(300), false));
        assertEquals("the fix stays", AgvnUnityGc.FIX, game.get("envVars"));
        assertTrue("and nothing of the trial is left", AgvnRepair.trying(state).isEmpty() && AgvnRepair.before(state).isEmpty());
        AgvnGoodConfig.setGood(state, AgvnGoodConfig.snapshot(this::extra));
        assertEquals(0, AgvnAutoRules.times(state));
        assertEquals("the next start is an ordinary one", 0, tap());
        assertNull("counted from one again", fails("froze-waiting", froze(5)));
    }

    @Test
    public void aFixThatDoesNotHelpGoesBackWholeAndTheNextIsTriedUntilNoneIsLeft() {
        Map<String, String> before = new HashMap<>(game);
        fails("froze-waiting", froze(5));
        List<String> tried = new ArrayList<>();
        for (String next = fails("froze-waiting", froze(5)); next != null; next = box("froze-waiting")) {
            tried.add(next);
            assertEquals(1, tap());
            assertFalse("the fix is on the game", before.equals(game));
            assertEquals(-1, ends(froze(5), true));
            assertEquals("all as before", before, game);
            assertTrue(AgvnRepair.trying(state).isEmpty());
        }
        assertEquals(Arrays.asList(AgvnUnityGc.FIX, AgvnLockFixes.ORDER, AgvnLockFixes.ESYNC, "emulator-stable",
                AgvnPresentSync.FIX_NO_WAIT), tried);
        assertEquals("only the buttons are left", 0, tap());
        assertNull("and it does not begin anew", fails("froze-waiting", froze(5)));
    }

    /** Five of the games players send logs of: what the third start tries, and what the fourth when that did not help. */
    @Test
    public void fiveGamesThatFailOften() {
        String[][] five = {
                {"godot-opengl", "godot-renderer", "godot-angle"}, // Godot, no OpenGL driver
                {"vulkan-crash", "wrapper-constants", "wrapper-clip"}, // Mali, a crash creating a shader
                {"unity-crash", "unity-quality-own", "emulator-stable"},
                {"directx", "dxvk-other", "driver-other"}, // DirectX not to its liking
                {"wine-gone", AgvnLockFixes.ESYNC, null}, // Wine that ended before the game came up
        };
        for (String[] one : five) {
            state = new Properties();
            game.remove(AgvnAutoRules.EXTRA);
            AgvnEvidence end = one[0].equals("wine-gone") ? never() : crash(12);
            assertNull(one[0], fails(one[0], end));
            assertEquals(one[1], fails(one[0], end));
            assertEquals(1, tap());
            assertEquals(-1, ends(end, true));
            assertEquals(one[2], box(one[0]));
        }
    }

    @Test
    public void anotherProblemOtherSettingsOrAGameThatGotGoingBeginAnew() {
        fails("crash", crash(12));
        assertNull("another problem", fails("froze-waiting", froze(5)));
        assertNull("and back", fails("crash", crash(12)));
        game.put("dxwrapperConfig", "version=1.10.3");
        assertNull("the player changed the settings", fails("crash", crash(12)));
        assertNull("it had played for minutes", fails("crash", crash(400)));
        assertNull("so this is the first again", fails("crash", crash(12)));
        assertNull("a phone that ended the app, or a game the app had stopped, tells nothing of the start",
                fails("crash", stopped(crash(12))));
        assertNull(fails("crash", crash(12)));
        assertEquals("dxvk-other", fails("crash", crash(12)));
    }

    @Test
    public void whatThePlayerSetsIsNeverOverruled() {
        fails("directx", crash(12));
        assertEquals("dxvk-other", fails("directx", crash(12)));
        game.put("dxwrapper", "wined3d"); // set in "Cấu hình" before the next tap
        assertEquals("the plan was for other settings", 0, tap());
        assertNull(game.get("dxwrapperConfig"));

        fails("directx", crash(12));
        fails("directx", crash(12));
        assertEquals(1, tap());
        assertEquals("told nothing", 0, ends(left(20), false));
        game.put("fexcorePreset", "PERFORMANCE"); // while the fix is on trial
        Map<String, String> now = new HashMap<>(game);
        assertEquals(0, tap());
        now.remove(AgvnAutoRules.EXTRA);
        assertEquals("all stays as the player has it", now, game);
        assertTrue(AgvnRepair.trying(state).isEmpty());
    }

    @Test
    public void anEndThatTellsNothingLeavesTheFixOnTrialAndAStartThatNeverCameUpDoesNot() {
        fails("directx", crash(12));
        fails("directx", crash(12));
        assertEquals(1, tap());
        assertEquals("the player left after 20 s", 0, ends(left(20), false));
        assertEquals("tried on", 1, tap());
        assertEquals("dxvk-other", AgvnRepair.trying(state));
        game.put(AgvnSafeStart.EXTRA_PENDING, "1"); // no frame, and the app was swiped away: no end was seen
        assertEquals(-1, tap());
        assertNull("as before the fix", game.get("dxwrapperConfig"));
        assertNull("this start is an ordinary one", game.get(AgvnAutoRules.EXTRA));
        game.remove(AgvnSafeStart.EXTRA_PENDING);
        assertEquals("the next fix after the next failure", "driver-other", fails("directx", crash(12)));
    }

    /** "Tra tệp nhanh" off is the third start's trial after two that did not come up: one thing at a time. */
    @Test
    public void theStartWithoutTheLibraryComesFirst() {
        assertFalse(AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_PENDING, "1");
        assertFalse("one miss", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_MISSES, "1");
        assertTrue("two: the next start is that trial", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "try"); // it did not come up either
        assertFalse("now a fix may be tried", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "silent"); // Wine hung: two starts without the library
        game.remove(AgvnSafeStart.EXTRA_MISSES);
        assertTrue(AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "keep");
        assertFalse("known to help: no trial", AgvnSafeStart.tries(this::extra));
    }

    @Test
    public void onlyWhatCanBeTakenBackAndNothingThatSlowsAGameThatRan() {
        Set<String> known = new TreeSet<>(), may = new TreeSet<>(AgvnAutoRules.FIXES);
        for (AgvnProblemCatalog.Problem p : catalog.all()) known.addAll(p.fixes);
        may.addAll(AgvnAutoRules.SLOWER);
        assertEquals("each id once", AgvnAutoRules.FIXES.size() + AgvnAutoRules.SLOWER.size(), may.size());
        assertEquals(new TreeSet<>(SETS.keySet()), may);
        for (String id : may) {
            assertTrue(id + ": a fix of the list, or DXVK's old one", known.contains(id));
            assertTrue(id + " goes back with the others", AgvnRepair.keys().contains(SETS.get(id)));
            assertFalse(id + " is one of Windows' settings", AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_RGSS));
        }
        for (String never : Arrays.asList("reset", "run-windows", AgvnWine10Fix.ID, AgvnWine11Fix.ID, "wine-old", "wine-mono",
                "quality-down", "mods-off", AgvnExe64.FIX, AgvnExeMain.FIX, AgvnDllProxy.FIX, AgvnMlangFix.FIX, "rgss-light",
                "easyrpg-light", "page-light", "godot-light", AgvnRenpyWine.LIGHT, "send-logs", "app-settings"))
            assertFalse(never, may.contains(never));

        List<AgvnFixes.Fix> fixes = Arrays.asList(fix("emulator-stable"), fix("mods-off"), fix("dxvk-other"));
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        assertEquals("emulator-stable", AgvnAutoRules.next(state, "crash", "s", fixes, false).id);
        assertEquals("it ran well with these very settings", "dxvk-other",
                AgvnAutoRules.next(state, "crash", "s", fixes, true).id);
        assertNull("the box is about another problem", AgvnAutoRules.next(state, "no-start", "s", fixes, false));
        assertNull("other settings", AgvnAutoRules.next(state, "crash", "t", fixes, false));
    }

    @Test
    public void theValuesOfTheProblemsTextsAreKept() {
        AgvnAutoRules.count(state, "missing-dll", Collections.singletonMap("1", "d3dx9_43.dll"), true, "s");
        assertEquals(Collections.singletonMap("1", "d3dx9_43.dll"), AgvnAutoRules.params(state));
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        assertTrue(AgvnAutoRules.params(state).isEmpty());
        assertFalse(AgvnAutoRules.settings(1, AgvnGoodConfig.snapshot(this::extra))
                .equals(AgvnAutoRules.settings(2, AgvnGoodConfig.snapshot(this::extra)))); // another Wine
        String now = settings();
        game.put("hudMode", "2");
        game.put(AgvnLayouts.EXTRA_PROFILE, "7");
        assertEquals("keys and HUD, changed while playing, are no other settings", now, settings());
    }

    @Test
    public void wherItHangs() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String doctor = read(dir + "AgvnDoctor.java");
        int own = doctor.indexOf("AgvnAutoFix.ended(ctx, s, ev, now)) return;");
        assertTrue("the app's own trial is judged before the player's", own > 0 && own < doctor.indexOf("AgvnRepairEnd.afterGame(ctx, s, ev, now)) return;"));
        int counted = doctor.indexOf("AgvnAutoFix.failed(s, state, f, ev, now, timed);");
        assertTrue("counted before the library asks", counted > 0 && counted < doctor.lastIndexOf("AgvnDoctorStore.ask(ctx, s, f);"));
        assertTrue("the player's trial alone is asked about", read(dir + "AgvnRepairAsk.java").contains("|| AgvnAutoRules.on(state)) return;"));
        assertTrue(read(dir + "AgvnRepairEnd.java").contains("if (AgvnAutoRules.on(state)) return false;"));
        assertTrue("one place for all the app does by itself", read(dir + "AgvnAutoStart.java").contains("AgvnAutoFix.atLaunch(a, s, own)"));
        assertTrue("the player can say no in the same box", read(dir + "AgvnDoctorDialog.java").contains("AgvnAutoStart.set(a, s, false);"));
    }

    /** A session that ended with {@code problem}: the fix the library's box then names for the next start, or null. */
    private String fails(String problem, AgvnEvidence ev) {
        AgvnAutoRules.count(state, problem, Collections.emptyMap(), AgvnAutoRules.atStart(ev), settings());
        return box(problem);
    }

    /** The library's box over {@code problem}, its buttons as AgvnFixes makes them for a game all of them fit. */
    private String box(String problem) {
        List<AgvnFixes.Fix> fixes = new ArrayList<>();
        for (String id : catalog.byId(problem).fixes) if (!AgvnGoodConfig.tried(state).contains(id)) fixes.add(fix(id));
        AgvnFixes.Fix next = AgvnAutoRules.next(state, problem, settings(), fixes, false);
        if (next != null) AgvnAutoRules.plan(this::put, state, next);
        return next == null ? null : next.id;
    }

    /** "Chơi". */
    private int tap() {
        if (extra(AgvnAutoRules.EXTRA).isEmpty()) return 0;
        return AgvnAutoRules.start(this::extra, this::put, state, this::settings, () -> AgvnGoodConfig.snapshot(this::extra),
                false, fix -> {
                    Map<String, String> was = AgvnGoodConfig.snapshot(this::extra);
                    put(SETS.get(fix.id), fix.to);
                    AgvnGoodConfig.addTried(state, fix.id, was, AgvnGoodConfig.snapshot(this::extra));
                    return true;
                });
    }

    private int ends(AgvnEvidence ev, boolean problem) {
        int says = AgvnAutoRules.end(this::put, state, ev, problem, settings());
        if (says >= 0) return says;
        game.values().removeIf(String::isEmpty);
        return says;
    }

    private String settings() {
        return AgvnAutoRules.settings(1, AgvnGoodConfig.snapshot(this::extra));
    }

    private String extra(String name) {
        String value = game.get(name);
        return value != null ? value : "";
    }

    private void put(String name, String value) {
        if (value != null) game.put(name, value);
        else game.remove(name);
    }

    private static AgvnEvidence crash(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.crashed = ev.endedByGame = ev.started = ev.windowSeen = true;
        ev.seconds = seconds;
        return ev;
    }

    /** Its logo for {@code shown} seconds, then nothing for 50 s while the player taps on. */
    private static AgvnEvidence froze(int shown) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.windowSeen = ev.playerQuit = true;
        ev.seconds = shown + 53;
        ev.shownS = shown;
        ev.frozenS = 50;
        ev.frozenPresses = 9;
        return ev;
    }

    private static AgvnEvidence never() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.seconds = 9;
        return ev;
    }

    private static AgvnEvidence good(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.windowSeen = ev.bigWindowSeen = ev.playerQuit = true;
        ev.seconds = seconds;
        return ev;
    }

    private static AgvnEvidence left(int seconds) {
        return good(seconds);
    }

    private static AgvnEvidence stopped(AgvnEvidence ev) {
        ev.stopped = true;
        return ev;
    }

    private static AgvnFixes.Fix fix(String id) {
        return new AgvnFixes.Fix(id, id, id);
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
