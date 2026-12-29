/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** A slow game gets one change at a time, measured before and after, kept only when clearly faster. */
public class AgvnTuneTest {
    private final Properties state = new Properties();
    private final Map<String, String> game = new HashMap<>();

    private static AgvnFixes.Fix fix(String id, String to) {
        return new AgvnFixes.Fix(id, id, to);
    }

    private static boolean feed(AgvnTuneRules.Meter meter, double fps, int polls) {
        boolean enough = false;
        for (int i = 0; i < polls; i++) enough = meter.feed(fps, true);
        return enough;
    }

    private void set(String key, String value) {
        if (value == null) game.remove(key);
        else game.put(key, value);
    }

    private String extra(String key) {
        return game.getOrDefault(key, "");
    }

    /** {@code fix} goes on the game, setting {@code key} to {@code value}, and is measured from {@code fps} on. */
    private void trial(AgvnFixes.Fix fix, String key, String value, double fps) {
        AgvnRepair.begin(state, AgvnTuneRules.SYMPTOM, new HashMap<>(game));
        game.put(key, value);
        AgvnRepair.trying(state, fix);
        AgvnTuneRules.measure(state, "slow-gpu", fps, "with");
    }

    @Test
    public void theSlowestMinuteOfThreeIsWhatCounts() {
        AgvnTuneRules.Meter meter = new AgvnTuneRules.Meter();
        assertFalse("a light place first", feed(meter, 30, 12));
        assertFalse(feed(meter, 14, 23));
        assertTrue("three minutes in a row", meter.feed(14, true));
        assertEquals("not the light place's 30", 14, meter.slowest(), 0);
    }

    @Test
    public void aStillScreenOrAHotPhoneIsNotMeasured() {
        AgvnTuneRules.Meter meter = new AgvnTuneRules.Meter();
        feed(meter, 25, 11);
        meter.feed(0, true); // it loads
        feed(meter, 25, 11);
        meter.feed(-1, true); // its frames are not seen
        feed(meter, 25, 11);
        meter.feed(9, false); // hot
        assertEquals("no steady minute yet", -1, meter.slowest(), 0);
        assertFalse(feed(meter, 25, 12));
        assertEquals(25, meter.slowest(), 0);
        assertFalse("polls that do not count never end it", meter.feed(0, true));
        assertTrue(feed(meter, 25, 40));
    }

    @Test
    public void onlyClearlyFasterCounts() {
        assertTrue(AgvnTuneRules.better(14, 17));
        assertFalse("as good as the same", AgvnTuneRules.better(14, 15.5));
        assertFalse("under 15%", AgvnTuneRules.better(18, 20.2));
        assertFalse("under 2 frames a second", AgvnTuneRules.better(7, 8.5));
        assertFalse("slower", AgvnTuneRules.better(14, 10));
        assertFalse("not measured", AgvnTuneRules.better(14, -1));
        assertFalse("not known before", AgvnTuneRules.better(-1, 30));
    }

    @Test
    public void thePictureIsLoweredLastAndNothingIsMeasuredTwice() {
        List<AgvnFixes.Fix> bar = new ArrayList<>(Arrays.asList(fix("quality-down", "LOW"), fix("wine-new", null),
                fix("render-gmem", "gmem"), fix("reset", null), fix("send-logs", null)));
        AgvnFixes.Fix first = AgvnTuneRules.next(state, bar);
        assertEquals("render-gmem", first.id);
        trial(first, "envVars", "TU_DEBUG=gmem", 14);
        AgvnTuneRules.measured(state);
        AgvnRepair.clear(state);
        assertEquals("quality-down", AgvnTuneRules.next(state, bar).id);
        trial(bar.get(0), "screenSize", "854x480", 14);
        AgvnTuneRules.measured(state);
        AgvnRepair.clear(state);
        assertNull("nothing else is the app's to try", AgvnTuneRules.next(state, bar));
        assertEquals("another step is another change", "LOWEST",
                AgvnTuneRules.next(state, Arrays.asList(fix("quality-down", "LOWEST"))).to);
    }

    @Test
    public void theTrialIsMeasuredUntilThePlayerAnswersForIt() {
        trial(fix("render-gmem", "gmem"), "envVars", "TU_DEBUG=gmem", 14);
        assertTrue(AgvnTuneRules.on(state));
        assertEquals(14, AgvnTuneRules.before(state), 0);
        assertFalse("not one of AgvnAutoFix", AgvnAutoRules.on(state));
        AgvnRepair.trying(state, fix("emulator-fast", null)); // "Vẫn còn lỗi": the next fix, asked about
        assertFalse(AgvnTuneRules.on(state));
        AgvnTuneRules.measure(state, "slow-gpu", 14, "with");
        AgvnRepair.stopTrying(state);
        assertFalse(AgvnTuneRules.on(state));
        assertFalse(state.containsKey(AgvnTuneRules.FPS));
    }

    @Test
    public void aChangeThatCannotBeMeasuredGoesBack() {
        trial(fix("render-gmem", "gmem"), "envVars", "TU_DEBUG=gmem", 14);
        assertFalse("a short session", AgvnTuneRules.goesBack(state, false));
        assertFalse(AgvnTuneRules.goesBack(state, false));
        assertTrue("the third", AgvnTuneRules.goesBack(state, false));
        AgvnRepair.clear(state);
        trial(fix("emulator-fast", null), "box64Preset", "PERFORMANCE", 14);
        assertTrue("the game had a problem with it", AgvnTuneRules.goesBack(state, true));
    }

    @Test
    public void whatWasKeptGoesBackWholeButThePlayersOwnChangesStay() {
        game.put("envVars", "A=1");
        game.put("hudMode", "1");
        Map<String, String> before = new HashMap<>(game);
        assertFalse(AgvnTuneRules.canUndo(state, this::extra));
        game.put("envVars", "A=1 TU_DEBUG=gmem");
        game.put("hudMode", "2"); // the player's, while it played
        AgvnTuneRules.keep(state, before, game);
        Map<String, String> second = new HashMap<>(game);
        game.put("screenSize", "854x480");
        game.put("envVars", "A=1 TU_DEBUG=gmem B=2");
        AgvnTuneRules.keep(state, second, game);
        assertTrue(AgvnTuneRules.canUndo(state, this::extra));
        AgvnTuneRules.undo(state, this::extra, this::set);
        assertEquals("both changes of it", "A=1", game.get("envVars"));
        assertNull("it had no size of its own", game.get("screenSize"));
        assertEquals("2", game.get("hudMode"));
        assertFalse(AgvnTuneRules.canUndo(state, this::extra));

        AgvnTuneRules.keep(state, before, second);
        game.put("envVars", "C=3");
        assertFalse("the player set it since", AgvnTuneRules.canUndo(state, this::extra));
        AgvnTuneRules.undo(state, this::extra, this::set);
        assertEquals("C=3", game.get("envVars"));
    }

    @Test
    public void aSessionWhoseChangeWentBackLeavesNoGoodSettings() {
        assertFalse(AgvnTuneRules.over(state));
        AgvnTuneRules.wentBack(state);
        assertTrue(AgvnTuneRules.isBack(state));
        assertTrue(AgvnTuneRules.over(state));
        assertFalse(AgvnTuneRules.isBack(state));
    }

    @Test
    public void whereItHangs() throws IOException {
        String watch = source("AgvnSlowWatch"), bar = source("AgvnSlowBar"), doctor = source("AgvnDoctor");
        assertTrue("a trial is measured, not asked about", watch.contains("if (tune.sample(window, warm, fpsCap) || asked || !warm) return;"));
        assertTrue("only by the player's tap", bar.contains("() -> AgvnTune.start("));
        assertTrue(source("AgvnRepairAsk").contains("AgvnTuneRules.on(state) ||"));
        assertTrue(source("AgvnRepairDialog").contains("AgvnTune.wayBack(a, s)"));
        assertTrue(doctor.contains("again || AgvnTuneRules.isBack(state)"));
        assertTrue("the good settings are kept before the session is forgotten",
                doctor.indexOf("AgvnTuneRules.isBack(state)") < doctor.lastIndexOf("AgvnTune.ended(ctx, s, state, false)"));
        assertTrue("before the library's buttons are made",
                doctor.indexOf("AgvnTune.ended(ctx, s, state, true)") < doctor.lastIndexOf("AgvnDoctorStore.ask(ctx, s, f);"));
    }

    /** A game always swiped away or killed before it was measured kept the change for good. */
    @Test
    public void aSessionThatWasSwipedAwayOrKilledCountsToo() throws IOException {
        String doctor = source("AgvnDoctor");
        assertFalse("however the session ended", doctor.contains("if (timed) AgvnTune.ended("));
        String kill = doctor.substring(doctor.indexOf("static void afterKill("), doctor.indexOf("private static void diagnose("));
        String counts = "AgvnTune.ended(ctx, s, state, false);\n                return;";
        int old = kill.indexOf(counts), untold = kill.indexOf(counts, old + 1);
        assertTrue("a day old", old > kill.indexOf("> KILL_RECENT_MS)"));
        assertTrue("nothing told of its end", untold > kill.indexOf("wine.isEmpty()"));
        assertTrue("else as any other", kill.indexOf("diagnose(ctx, s, ev,") > untold);
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")), StandardCharsets.UTF_8);
    }
}
