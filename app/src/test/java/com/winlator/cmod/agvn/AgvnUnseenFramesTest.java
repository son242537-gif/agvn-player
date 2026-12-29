/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** DisplayX with "Bỏ qua X11": the game's frames go past the app, which says neither black, frozen nor slow of it. */
public class AgvnUnseenFramesTest {
    private static final long START = 1_000;

    @After
    public void nextGame() {
        AgvnSessionTrack.start(START);
    }

    /** A game open for {@code seconds}, of which the app saw Wine's desktop only; the player pressed all along, then quit. */
    private static AgvnEvidence played(int seconds, boolean unseen) {
        AgvnSessionTrack.start(START);
        if (unseen) AgvnSessionTrack.framesUnseen();
        for (int i = 0; i < 25; i++) AgvnOwnWindow.drew(true, true, 1280, 720, 1280, 720, null); // DisplayX: any window counts
        for (int i = 0; i < 30; i++) AgvnSessionTrack.onPress();
        AgvnSessionTrack.noteEnd(System.currentTimeMillis() + seconds * 1000L);
        AgvnEvidence ev = new AgvnEvidence();
        ev.playerQuit = true;
        ev.seconds = seconds;
        ev.started = AgvnSessionTrack.started();
        ev.bigWindowSeen = AgvnSessionTrack.bigWindowSeen();
        ev.windowSeen = AgvnOwnWindow.seen();
        ev.unseen = AgvnSessionTrack.unseen();
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.shownS = AgvnSessionTrack.shownSecondsAtEnd();
        ev.stretchS = AgvnSessionTrack.lastStretchSecondsAtEnd();
        ev.frozenPresses = AgvnSessionTrack.pressesWithoutFrame();
        return ev;
    }

    @Test
    public void aGamePlayedWellDidNotFreeze() {
        assertTrue("as it was told", played(600, false).holds("froze"));
        AgvnEvidence ev = played(600, true);
        assertEquals(-1, ev.frozenS);
        assertEquals(-1, ev.shownS);
        assertFalse(ev.holds("froze"));
        assertFalse("nor was it never up", ev.holds("no-start") || ev.holds("failed"));
        assertTrue("ten minutes without a crash: its settings are kept", ev.good());
        assertFalse("ten seconds tell nothing, good or bad", played(10, true).good());
        AgvnSessionTrack.start(START);
        assertFalse("the next game is seen", AgvnSessionTrack.unseen());
    }

    @Test
    public void itsFrameRateIsNotKnown() {
        List<AgvnSlowWatch.Sample> polls = new ArrayList<>(Collections.nCopies(12, new AgvnSlowWatch.Sample(-1, -1, 0.99)));
        assertEquals("nothing says it stood still", -1, AgvnFrozenRest.of(polls), 0);
        assertFalse(AgvnBox64Spin.spins(polls));
        assertFalse(AgvnSlowWatch.lastMinute(polls).contains("không vẽ khung nào"));
        AgvnSessionTrack.start(START);
        AgvnSessionTrack.framesUnseen();
        for (int i = 0; i < 25; i++) AgvnSessionTrack.onFrame(START + i);
        assertFalse("not judged slow by its busiest thread alone", AgvnSessionTrack.started());
        assertFalse("nor waiting for a movie that is over", AgvnSessionTrack.showedFrames());
        assertEquals("the bar of a fix on trial does not wait for frames", 0, AgvnSessionTrack.msSinceFrame(START + 90_000));
    }

    @Test
    public void whatItsWindowHoldsIsNoBlackScreen() {
        AgvnBlackScreenRules.Look black = AgvnBlackScreenRules.Look.BLACK, picture = AgvnBlackScreenRules.Look.PICTURE;
        assertEquals(black, AgvnBlackScreenRules.held(black, false));
        assertEquals(AgvnBlackScreenRules.Look.UNKNOWN, AgvnBlackScreenRules.held(black, true));
        assertEquals("a GDI game's picture is one", picture, AgvnBlackScreenRules.held(picture, true));
        AgvnBlackScreenRules rules = new AgvnBlackScreenRules(0);
        AgvnBlackScreenRules.Step step = AgvnBlackScreenRules.Step.WAIT;
        for (long ms = 2_000; step == AgvnBlackScreenRules.Step.WAIT; ms += 2_000)
            step = rules.next(AgvnBlackScreenRules.held(black, true), ms, false, false, false);
        assertEquals("no bar", AgvnBlackScreenRules.Step.STOP, step);
        assertFalse("and no line that says it is black", rules.blackNow());
    }

    @Test
    public void theTwoSettingsTellIt() throws IOException {
        String log = source("AgvnSessionLog");
        int start = log.indexOf("AgvnSessionTrack.start(System.currentTimeMillis()");
        int unseen = log.indexOf("if (shortcut.getUseDisplayX() && shortcut.getTrueDisplayX()) AgvnSessionTrack.framesUnseen();");
        assertTrue(start > 0 && unseen > start);
        assertTrue(source("AgvnSlowWatch").contains("float fps = AgvnSessionTrack.unseen() ? -1 : "));
        assertTrue(source("AgvnBlackScreen").contains("AgvnBlackScreenRules.held(look(game.getContent(), count), AgvnSessionTrack.unseen())"));
        assertTrue(source("AgvnDoctor").contains("ev.unseen = AgvnSessionTrack.unseen();"));
        String launch = new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/xenvironment/components/"
                + "GuestProgramLauncherComponent.java")), StandardCharsets.UTF_8);
        assertTrue("where the layer that shows its frames is put on", launch.contains("if (useDisplayX && trueDisplayX) {"));
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")),
                StandardCharsets.UTF_8);
    }
}
