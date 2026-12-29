/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.xserver.Window;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A 32-bit game that crashed on WOWBox64: a thread that spins, a black screen, and no end (POCO, 29/12/2026). */
public class AgvnBox64SpinTest {
    private static final AgvnBlackScreenRules.Look NO_WINDOW = AgvnBlackScreenRules.Look.NO_WINDOW,
            BLACK = AgvnBlackScreenRules.Look.BLACK, PICTURE = AgvnBlackScreenRules.Look.PICTURE;

    /** Polls of 5 s, oldest first: frames per second and the busiest thread's share of a core, in turn. */
    private static List<AgvnSlowWatch.Sample> polls(double... fpsAndCpu) {
        List<AgvnSlowWatch.Sample> window = new ArrayList<>();
        for (int i = 0; i < fpsAndCpu.length; i += 2)
            window.add(new AgvnSlowWatch.Sample((float) fpsAndCpu[i], -1, fpsAndCpu[i + 1]));
        return window;
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")),
                StandardCharsets.UTF_8);
    }

    @Test
    public void aThreadThatSpinsWithNothingDrawn() {
        assertFalse("its first poll tells no load yet", AgvnBox64Spin.spins(polls(5, -1)));
        assertFalse("5 s of it may be the game's start", AgvnBox64Spin.spins(polls(5, -1, 0, 0.99)));
        assertTrue("the sample on the POCO", AgvnBox64Spin.spins(polls(5, -1, 0, 0.84, 0, 0.99, 0, 0.99)));
        assertFalse("it has just done something else", AgvnBox64Spin.spins(polls(0, 0.99, 0, 0.99, 0, 0.4)));
        assertFalse("it waits", AgvnBox64Spin.spins(polls(0, 0.05, 0, 0.05, 0, 0.05)));
        assertFalse("a slow game, but it draws", AgvnBox64Spin.spins(polls(8, 0.99, 8, 0.99, 8, 0.99)));
        assertFalse("nothing polled", AgvnBox64Spin.spins(polls()));
    }

    @Test
    public void onlyWhereWowbox64RunsThe32BitCode() {
        assertTrue(AgvnBox64Spin.runs("proton-9.0-arm64ec", "Box64"));
        assertTrue("the launcher takes WOWBox64 for any name but FEXCore's", AgvnBox64Spin.runs("proton-9.0-arm64ec", ""));
        assertFalse("FEXCore runs it already", AgvnBox64Spin.runs("proton-9.0-arm64ec", "fexcore"));
        assertFalse("Box64 runs all of an x86-64 Wine", AgvnBox64Spin.runs("proton-9.0-x86_64", "Box64"));
        assertFalse(AgvnBox64Spin.runs(null, "Box64"));
    }

    @Test
    public void withoutAWindowItIsAskedOnlyWhenItSpins() {
        AgvnBox64Spin.reset();
        assertEquals("a game that has not come up is not asked, as before", NO_WINDOW, AgvnBox64Spin.look(NO_WINDOW));
        assertEquals(PICTURE, AgvnBox64Spin.look(PICTURE));
        assertEquals("the screen is black", BLACK, AgvnBox64Spin.look(NO_WINDOW, true, false));
        assertEquals("its window is one the app does not find", NO_WINDOW, AgvnBox64Spin.look(NO_WINDOW, true, true));
        assertEquals(PICTURE, AgvnBox64Spin.look(PICTURE, true, false));
        AgvnBlackScreenRules rules = new AgvnBlackScreenRules(0);
        for (long t = 2000; t <= 78_000; t += AgvnBlackScreenRules.POLL_MS)
            assertEquals(AgvnBlackScreenRules.Step.WAIT, rules.next(NO_WINDOW, t, false, false, false));
        rules = new AgvnBlackScreenRules(0); // what the bar gets once the game is known to spin, from second 20 here
        for (long t = 2000; t < 20_000; t += AgvnBlackScreenRules.POLL_MS) rules.next(NO_WINDOW, t, false, false, false);
        assertEquals(AgvnBlackScreenRules.Step.WAIT, rules.next(BLACK, 20_000, false, false, false));
        assertEquals(AgvnBlackScreenRules.Step.WAIT, rules.next(BLACK, 22_000, false, false, false));
        assertEquals(AgvnBlackScreenRules.Step.OFFER, rules.next(BLACK, 24_000, false, false, false));
    }

    @Test
    public void aWindowOfTheGamesThatIsStillThere() {
        AgvnOwnWindow.reset();
        assertFalse(AgvnOwnWindow.open());
        Window form = new Window(1, null, 0, 0, 640, 480, null), desktop = new Window(2, null, 0, 0, 1280, 720, null);
        form.attributes.setMapped(true);
        desktop.attributes.setMapped(true);
        AgvnOwnWindow.know(form, true);
        AgvnOwnWindow.know(desktop, false);
        assertTrue("Wine's desktop drew after it", AgvnOwnWindow.open());
        form.attributes.setMapped(false);
        assertFalse("it closed", AgvnOwnWindow.open());
        AgvnOwnWindow.reset();
    }

    @Test
    public void theBarOffersItFirstAndTheReportEarly() throws Exception {
        String bar = source("AgvnBlackScreen");
        assertTrue(bar.contains("rules.next(AgvnBox64Spin.look(look(ROWS)), elapsed, refused, box, loading)"));
        int bigger = bar.indexOf("bigger = null; // the app saw the game end on that screen");
        int fex = bar.indexOf("AgvnBox64Spin.blackFix(activity, s, state)");
        assertTrue("a screen Wine refused has a sign of its own", bigger > 0 && bigger < fex);
        assertTrue("before what has none", fex < bar.indexOf("AgvnRenpyWine.blackFix(activity, s, state)"));
        assertTrue("asked about afterwards", bar.contains("offerTrial(s, fex, R.string.agvn_nc_black_fexcore_detail"));
        assertTrue(source("AgvnSlowWatch").contains("AgvnBox64Spin.sampled(shortcut, window);"));
        AgvnDoctorTest.load();
        List<String> black = AgvnDoctorTest.catalog.byId("report-black").fixes;
        assertEquals("then the next one after it", Arrays.asList("exe-64", AgvnBox64Spin.FIX, "present-wait-off"),
                black.subList(black.indexOf("exe-64"), black.indexOf("present-wait-off") + 1));
        String fixes = source("AgvnRepairFixes");
        assertTrue(fixes.contains("case AgvnBox64Spin.FIX: // both set the 32-bit emulator"));
        assertFalse("nothing on \"Chạy nhẹ\"", AgvnFixes.fits(AgvnBox64Spin.FIX, AgvnHtmlGame.RUNNER_RGSS));
        assertTrue(AgvnFixes.fits(AgvnBox64Spin.FIX, AgvnHtmlGame.RUNNER_WINE));
    }
}
