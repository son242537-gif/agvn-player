/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A game that stands still as it starts is offered a new start; one that loads, plays or waits for the player is not. */
public class AgvnStartHangTest {
    /** Unity's hang at its logo: the main thread at nothing, its music at 16% of a core. */
    private static final AgvnSlowWatch.Sample HANGS = new AgvnSlowWatch.Sample(0, -1, 0.16, 0);

    @Before
    public void aNewGame() throws IOException {
        AgvnDoctorTest.load();
        AgvnSessionTrack.start(1_000); // forgets the last game's hang too
    }

    @Test
    public void theMainThreadOfTheGameNotOfItsHelpers() {
        Map<String, Long> before = new HashMap<>(), after = new HashMap<>();
        before.put("70/70", 90L); // wineserver, busy with this game's 3 requests a second
        before.put("100/100", 1000L);
        before.put("100/101", 50L);
        after.put("70/70", 190L);
        after.put("100/100", 1000L); // the game's main thread: not one tick in 5 s
        after.put("100/101", 130L); // its sound goes on
        assertEquals(0, AgvnLoadProbe.mainThread(before, after, 5000, 100), 0);
        assertEquals("the busiest thread of all", 0.2, AgvnLoadProbe.busiest(before, after, 5000, 100), 1e-9);
        after.put("100/100", 1050L);
        assertEquals("Kameko, still for 3.5 minutes and loading: 10% of a core", 0.1,
                AgvnLoadProbe.mainThread(before, after, 5000, 100), 1e-9);
        assertEquals("no look before this one", -1, AgvnLoadProbe.mainThread(new HashMap<>(), after, 5000, 100), 0);
        assertEquals("no game", -1, AgvnLoadProbe.mainThread(before, new HashMap<>(), 5000, 100), 0);
        after.put("200/200", 90_000L);
        assertEquals("another program is the game now, and has no look before", -1,
                AgvnLoadProbe.mainThread(before, after, 5000, 100), 0);
    }

    @Test
    public void onlyAMainThreadThatDoesNothingAtAllIsAtRest() {
        assertTrue(AgvnStartHang.atRest(HANGS));
        assertFalse("it loads, slowly", AgvnStartHang.atRest(new AgvnSlowWatch.Sample(0, -1, 0.1, 0.1)));
        assertFalse("another thread of it loads", AgvnStartHang.atRest(new AgvnSlowWatch.Sample(0, -1, 0.6, 0)));
        assertFalse("it draws", AgvnStartHang.atRest(new AgvnSlowWatch.Sample(30, -1, 0.1, 0)));
        assertFalse("not known", AgvnStartHang.atRest(new AgvnSlowWatch.Sample(0, -1, 0.1)));
        assertFalse("its frames go past the app", AgvnStartHang.atRest(new AgvnSlowWatch.Sample(-1, -1, 0.1, 0)));
    }

    @Test
    public void onlyAGameThatHasNotGotPastItsStart() {
        assertTrue("nothing on the screen yet, any game", AgvnStartHang.starts(false, false, false, false, 0));
        assertTrue("Unity's window, black", AgvnStartHang.starts(true, true, false, true, 0));
        assertTrue("Unity's logo", AgvnStartHang.starts(true, true, true, false, 5_000));
        assertFalse("Unity's window with \"Play!\" waits for a press", AgvnStartHang.starts(true, true, false, false, 0));
        assertFalse("Unity, after a minute of frames: it plays", AgvnStartHang.starts(true, true, true, false, 60_000));
        assertFalse("another game may show a picture that nothing changes", AgvnStartHang.starts(false, true, true, false, 5_000));
    }

    @Test
    public void askedOnceAfterFortySeconds() {
        for (int i = 1; i < AgvnStartHang.POLLS; i++) assertFalse("poll " + i, AgvnStartHang.count(HANGS, true, true));
        assertFalse(AgvnStartHang.hung());
        assertTrue(AgvnStartHang.count(HANGS, true, true));
        assertTrue(AgvnStartHang.hung());
        assertFalse("once", AgvnStartHang.count(HANGS, true, true));
        AgvnStartHang.count(new AgvnSlowWatch.Sample(24, -1, 0.4, 0.4), true, false);
        assertFalse("it went on after all", AgvnStartHang.hung());
        for (int i = 0; i < AgvnStartHang.POLLS; i++) assertFalse("not again", AgvnStartHang.count(HANGS, true, true));
        assertTrue("but its end tells how it was", AgvnStartHang.hung());
        AgvnSessionTrack.start(2_000);
        assertFalse("the next game", AgvnStartHang.hung());
    }

    @Test
    public void aSlowLoadInBetweenBeginsTheCountAnew() {
        for (int round = 0; round < 5; round++) {
            for (int i = 1; i < AgvnStartHang.POLLS; i++) assertFalse(AgvnStartHang.count(HANGS, true, true));
            assertFalse(AgvnStartHang.count(new AgvnSlowWatch.Sample(0, -1, 0.1, 0.1), true, false));
        }
    }

    /** The bar for a black screen comes at 20 s and changes settings: a new start alone would seem to prove them right. */
    @Test
    public void theBarForABlackScreenWaitsForAUnityGameAtRest() {
        AgvnStartHang.count(HANGS, true, true);
        assertFalse(AgvnStartHang.goesFirst());
        AgvnStartHang.count(HANGS, true, true);
        assertTrue(AgvnStartHang.goesFirst());
        AgvnStartHang.count(new AgvnSlowWatch.Sample(0, -1, 0.1, 0.1), true, false);
        assertTrue("asked or not, no other bar over it", AgvnStartHang.goesFirst());
        AgvnStartHang.count(new AgvnSlowWatch.Sample(3, -1, 0.1, 0.1), true, false);
        assertFalse("it draws", AgvnStartHang.goesFirst());

        AgvnSessionTrack.start(2_000);
        for (int i = 0; i < AgvnStartHang.POLLS; i++) AgvnStartHang.count(HANGS, false, true);
        assertFalse("other games: as before", AgvnStartHang.goesFirst());
    }

    @Test
    public void aHungStartThePlayerJustLeavesIsNoGoodRun() {
        AgvnEvidence ev = new AgvnEvidence(); // the logo for 12 s, then still for 50; nobody pressed anything
        ev.started = ev.bigWindowSeen = ev.windowSeen = ev.playerQuit = true;
        ev.seconds = 65;
        ev.shownS = 12;
        ev.frozenS = 50;
        ev.frozenCpu = 0.16;
        assertTrue("as it read before: its settings were kept as good", ev.good());
        ev.hung = true;
        assertFalse(ev.good());
        assertEquals("froze-waiting", found(ev));
        assertTrue("counted as a start that failed (AgvnAutoFix)", AgvnAutoRules.atStart(ev));
        ev.readMb = 210;
        assertEquals("one that read on is told so", "froze-loading", found(ev));
    }

    @Test
    public void aNewStartFirstThenUnitysCollector() {
        for (String id : Arrays.asList("froze-waiting", "swapchain-frozen")) assertEquals(id,
                Arrays.asList(AgvnStartHang.FIX, AgvnUnityGc.FIX), AgvnDoctorTest.catalog.byId(id).fixes.subList(0, 2));
        List<String> reported = AgvnDoctorTest.catalog.byId("report-freeze").fixes;
        assertFalse("a trial must change something", reported.contains(AgvnStartHang.FIX));
        assertTrue(reported.indexOf(AgvnUnityGc.FIX) < reported.indexOf("emulator-stable"));

        assertFalse("the app never does it unasked", AgvnAutoRules.FIXES.contains(AgvnStartHang.FIX)
                || AgvnAutoRules.SLOWER.contains(AgvnStartHang.FIX) || AgvnAutoRules.FIXES.contains(AgvnUnityGc.FIX));
        assertTrue("it costs RAM", AgvnAutoRules.SLOWER.contains(AgvnUnityGc.FIX));
        assertTrue(AgvnFixes.fits(AgvnStartHang.FIX, AgvnHtmlGame.RUNNER_HTML));
        assertFalse(AgvnFixes.fits(AgvnUnityGc.FIX, AgvnHtmlGame.RUNNER_HTML));
    }

    @Test
    public void whereItHangs() throws IOException {
        assertTrue(read("AgvnSlowWatch").contains("AgvnStartHang.sampled(activity, shortcut, window.get(window.size() - 1));"));
        assertTrue(read("AgvnBlackScreen").contains("Step.OFFER && AgvnStartHang.goesFirst()) step = AgvnBlackScreenRules.Step.WAIT;"));
        assertTrue(read("AgvnDoctor").contains("ev.hung = AgvnStartHang.hung();"));
        assertTrue("no trial of it: the player would be asked whether it helped",
                read("AgvnRepair").contains("fix.changesGame() && !fix.id.equals(AgvnStartHang.FIX)) left.add(fix);"));
        String start = read("AgvnStartHang");
        assertTrue("kept as tried until the game runs well",
                start.contains("if (fix.id.equals(FIX)) AgvnFixApply.apply(a, s, fix, state);"));
        assertTrue("then the game ends at once", start.indexOf("AgvnDoctor.requestRelaunch(a, s);") < start.indexOf("a.agvnExitNow();"));
        assertFalse("never without a tap", start.contains("AgvnAutoStart"));
    }

    private static String found(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        return f == null ? null : f.id();
    }

    private static String read(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")),
                StandardCharsets.UTF_8);
    }
}
