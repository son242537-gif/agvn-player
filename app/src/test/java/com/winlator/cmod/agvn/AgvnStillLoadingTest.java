/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;

/** A game that shows nothing yet but still takes in its data is neither black nor frozen; one that hangs is. */
public class AgvnStillLoadingTest {
    private static final long START = 10_000_000;
    private static final AgvnBlackScreenRules.Look BLACK = AgvnBlackScreenRules.Look.BLACK;
    private static final AgvnBlackScreenRules.Step WAIT = AgvnBlackScreenRules.Step.WAIT,
            OFFER = AgvnBlackScreenRules.Step.OFFER;

    @BeforeClass
    public static void load() throws IOException {
        if (AgvnDoctorTest.catalog == null) AgvnDoctorTest.load();
    }

    /**
     * A game that drew its window for 4 s, then stayed black to {@code endS}, looked at every 2 s; its memory grows by
     * {@code mbPerPoll} from sample to sample until {@code untilS}. Returns when its bar was asked for, -1 for never.
     */
    private static long play(double mbPerPoll, long untilS, long endS) {
        AgvnSessionTrack.start(START);
        for (int i = 0; i < 40; i++) AgvnSessionTrack.onFrame(START + 1000 + i * 100);
        for (int i = 0; i < 6; i++) AgvnSessionTrack.onPress();
        AgvnBlackScreenRules rules = new AgvnBlackScreenRules(0);
        long asked = -1;
        int samples = 0; // one every 5 s, and the time it takes
        for (long t = 2000; t <= endS * 1000; t += AgvnBlackScreenRules.POLL_MS) {
            for (; samples * 5200L <= t; samples++)
                AgvnSessionTrack.used(START + samples * 5200L, Math.round(300 + mbPerPoll * Math.min(samples, untilS / 5.2)));
            boolean loading = AgvnStillLoading.now(START + t);
            if (asked < 0 && rules.next(BLACK, t, false, false, loading) == OFFER) asked = t / 1000;
        }
        return asked;
    }

    /** What "Tự sửa lỗi" finds when that game ends after {@code endS}. */
    private static String found(long endS, boolean playerQuit) {
        AgvnSessionTrack.noteEnd(START + endS * 1000);
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = playerQuit;
        ev.endedByGame = !playerQuit;
        ev.seconds = endS;
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.shownS = AgvnSessionTrack.shownSecondsAtEnd();
        ev.frozenPresses = AgvnSessionTrack.pressesWithoutFrame();
        ev.lines.addAll(AgvnSwapchainStuckTest.REPORT);
        AgvnStillLoading.into(ev, AgvnSessionTrack.endMs());
        assertFalse("not a good run either way", ev.good());
        if (!playerQuit) ev.lowRamFreeMb = 180;
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        return f != null ? f.id() : null;
    }

    @Test
    public void aGameThatDecryptsItsPackagesIntoRamIsLoading() {
        // Wolf RPG Pro on a POCO (13/12/2026): 1.4 GB in 4 minutes, black, about 35 MB between two samples
        assertEquals(-1, play(35, 240, 238));
        for (long quit : new long[]{45, 95, 183}) { // the player gave up: "swapchain-frozen" before
            play(35, 240, quit);
            assertEquals("froze-loading", found(quit, true));
        }
        assertEquals("a phone a third as fast", -1, play(12, 700, 238));
        assertEquals("froze-loading", found(238, true));
    }

    @Test
    public void aGameThatOpensThousandsOfSmallFilesIsLoading() {
        // another Wolf RPG game (09/12/2026): 1,118 icons in 95 s, its threads near rest; the player quit after 50 s
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.playerQuit = true;
        ev.seconds = 55;
        ev.shownS = 3;
        ev.frozenS = 50;
        ev.frozenPresses = 7;
        ev.frozenCpu = 0.12;
        ev.filesOpened = 1118 * 15 / 95;
        ev.lines.addAll(AgvnSwapchainStuckTest.REPORT);
        assertEquals("froze-loading", AgvnDoctorTest.catalog.find(ev).id());
        assertEquals("mở 176 tệp, RAM tăng 0 MB, đọc 0 MB trong 15 giây cuối", AgvnStillLoading.basis(ev));
        ev.filesOpened = 3;
        assertEquals("one that hangs", "swapchain-frozen", AgvnDoctorTest.catalog.find(ev).id());
        ev.lines.clear();
        assertEquals("froze-waiting", AgvnDoctorTest.catalog.find(ev).id());
    }

    @Test
    public void aGameThatHangsIsStillTold() {
        assertEquals(20, play(0, 0, 90));
        assertEquals("swapchain-frozen", found(90, true));
        assertEquals("the app's own memory creeps up", 20, play(1, 90, 90));
        assertEquals("swapchain-frozen", found(90, true));
        long asked = play(120, 40, 90); // it loaded for 40 s, then hung
        assertTrue("asked at " + asked, asked > 40 && asked <= 62);
        assertEquals("swapchain-frozen", found(90, true));
    }

    @Test
    public void aGameThatNeverStopsLoadingIsToldInTheEnd() {
        long most = AgvnStillLoading.MOST_MS / 1000;
        AgvnBlackScreenRules rules = new AgvnBlackScreenRules(0);
        for (long t = 2; t <= most + 2; t += 2) assertEquals(WAIT, rules.next(BLACK, t * 1000, false, false, true));
        assertEquals(OFFER, rules.next(BLACK, (most + 4) * 1000, false, false, true));
        play(35, most, most);
        assertEquals("froze-loading", found(most, true));
        play(35, most + 60, most + 60);
        assertEquals("swapchain-frozen", found(most + 60, true));
    }

    @Test
    public void aGameThatRanOutOfRamAsItLoadedDidNotOnlyNeedTime() {
        // Lg Light (Unity) took 150-300 MB every 10 s, black, until the phone had none left and it ended
        play(120, 80, 70);
        assertEquals("low-ram-end", found(70, false));
    }

    @Test
    public void whatItTookBeforeItsLastFrameDoesNotCount() {
        AgvnSessionTrack.start(START);
        AgvnSessionTrack.used(START + 40_000, 500);
        AgvnSessionTrack.used(START + 45_000, 900); // the scene loaded...
        AgvnSessionTrack.used(START + 50_000, 902);
        AgvnSessionTrack.used(START + 55_000, 901);
        AgvnEvidence ev = new AgvnEvidence();
        ev.frozenS = 12; // ...showed at 46 s, and nothing moved from then on
        ev.frozenPresses = 9;
        AgvnStillLoading.into(ev, START + 58_000);
        assertEquals(0, ev.ramMb);
        assertTrue(ev.holds("froze"));
        AgvnSessionTrack.used(START + 60_000, 100); // Wine's processes ended with the game
        AgvnStillLoading.into(ev, START + 58_000);
        assertEquals("after the end", 0, ev.ramMb);
        ev.frozenS = -1;
        AgvnStillLoading.into(ev, START + 58_000);
        assertEquals("no frame to count from", 0, ev.ramMb);
    }

    @Test
    public void aGameThatReadsItsDataIsLoading() {
        AgvnSessionTrack.start(START);
        AgvnSessionTrack.read(START + 5_000, 4_000);
        AgvnSessionTrack.read(START + 10_000, 4_009);
        assertFalse("music", AgvnStillLoading.now(START + 11_000));
        AgvnSessionTrack.read(START + 15_000, 4_024);
        assertTrue(AgvnStillLoading.now(START + 16_000));
        assertFalse("nothing since", AgvnStillLoading.now(START + 40_000));
        AgvnSessionTrack.read(START + 41_000, 500); // a process of the game ended: its share is gone
        AgvnSessionTrack.read(START + 46_000, 503);
        assertFalse(AgvnStillLoading.now(START + 47_000));

        String io = "rchar: 104857600\nwchar: 323934931\nsyscr: 1000\nsyscw: 312\nread_bytes: 4096\nwrite_bytes: 0\n"
                + "cancelled_write_bytes: 0\n";
        assertEquals(104857600 - 64_000, AgvnLoadProbe.fileBytes(io));
        // a game that spins on Wine's server for 15 s, 40,000 calls a second: 36 MB of answers, no data
        assertEquals(0, AgvnLoadProbe.fileBytes("rchar: 38400000\nwchar: 1\nsyscr: 600000\n"));
        assertEquals("a phone that does not tell", AgvnLoadProbe.UNKNOWN, AgvnLoadProbe.fileBytes(""));
    }
}
