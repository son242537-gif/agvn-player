/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Tự hạ FPS khi nóng": one step down while the phone is hot, the player's own limit once it has cooled. */
public class AgvnHeatStepTest {
    private static final int S = 1000, MIN = 60 * S;
    private final AgvnHeatStep step = new AgvnHeatStep();

    private int hot(long now, int limit) {
        return step.next(now, limit, limit, true, false);
    }

    private int warm(long now, int limit) {
        return step.next(now, limit, limit, false, false);
    }

    private int cool(long now, int limit) {
        return step.next(now, limit, limit, false, true);
    }

    @Test
    public void aStepIsUnderWhatTheGameReaches() {
        assertEquals("the start limit of most games", 20, AgvnHeatStep.below(30, 29.7));
        assertEquals("a weak phone's", 20, AgvnHeatStep.below(24, 23.4));
        assertEquals(45, AgvnHeatStep.below(60, 59.6));
        assertEquals("45 would change nothing for it", 30, AgvnHeatStep.below(60, 41));
        assertEquals("a still picture says nothing", 45, AgvnHeatStep.below(60, 3));
        assertEquals("frame rate not known", 45, AgvnHeatStep.below(60, -1));
        assertEquals("no limit, a 120 Hz screen", 60, AgvnHeatStep.below(0, 119));
        assertEquals("no limit, not known", 45, AgvnHeatStep.below(0, -1));
        assertEquals(30, AgvnHeatStep.below(0, 40));
        assertEquals("never under 20", 0, AgvnHeatStep.below(20, 20));
        assertEquals(0, AgvnHeatStep.below(15, 15));
        assertEquals("next to nothing left to lower", 0, AgvnHeatStep.below(60, 22));
    }

    @Test
    public void oneStepDownWhileHotAndBackAfterACoolMinute() {
        assertEquals("a phone that is not hot", 30, cool(0, 30));
        assertEquals(20, hot(10 * S, 30));
        assertEquals(20, step.held());
        assertEquals("no second step", 20, hot(20 * MIN, 20));
        assertEquals("cooler, not cool", 20, warm(21 * MIN, 20));
        assertEquals(20, cool(22 * MIN, 20));
        assertEquals("not a full minute", 20, cool(22 * MIN + 50 * S, 20));
        assertEquals("warm in between: the minute starts again", 20, warm(22 * MIN + 55 * S, 20));
        assertEquals(20, cool(23 * MIN, 20));
        assertEquals(30, cool(24 * MIN, 20));
        assertEquals(0, step.held());
        assertEquals(30, cool(25 * MIN, 30));
    }

    @Test
    public void noLimitComesBackAsNone() {
        assertEquals(45, step.next(0, 0, -1, true, false));
        assertEquals(45, cool(MIN, 45));
        assertEquals(0, cool(2 * MIN, 45));
    }

    /** A phone that cannot hold the full rate: it goes up less and less often, 1, 2, 4, 8, 16, 16 minutes. */
    @Test
    public void eachTimeItTakesLongerToComeBack() {
        long now = 0;
        for (int minutes : new int[]{1, 2, 4, 8, 16, 16}) {
            assertEquals(45, hot(now += 10 * S, 60));
            assertEquals(45, cool(now += 10 * S, 45));
            assertEquals(minutes + " min", 45, cool(now + minutes * MIN - 1, 45));
            assertEquals(60, cool(now += minutes * MIN, 45));
        }
    }

    @Test
    public void aLimitThePlayerSetsIsLeftAlone() {
        assertEquals("nothing held", 30, step.chosen(30));
        assertEquals(20, hot(0, 30));
        assertEquals("the player wants 40", 40, step.chosen(40));
        assertEquals(0, step.held());
        assertEquals(40, hot(5 * MIN, 40));
        assertEquals("the switch goes off", 40, step.giveBack(40));
        assertEquals("and on again", 30, hot(6 * MIN, 40));
    }

    @Test
    public void soIsTheHeldOneOnceThePlayerPicksIt() {
        assertEquals(45, hot(0, 60));
        assertEquals(45, step.chosen(45));
        assertEquals(0, step.held());
        assertEquals("saved and shown as 45", 45, cool(MIN, 45));
        assertEquals("no 60 once the phone has cooled", 45, cool(3 * MIN, 45));
        assertEquals(45, hot(4 * MIN, 45));
        assertEquals("the switch goes off", 45, step.giveBack(45));
    }

    /** The menu gives the player's limit whatever he changes there: "Khớp nhịp màn hình" is no change of the limit. */
    @Test
    public void thePlayersLimitGivenAgainIsNoChange() {
        assertEquals(45, hot(0, 60));
        assertEquals("the lower one stays", 45, step.chosen(60));
        assertEquals(45, step.held());
        assertEquals("the slider on its way", 45, hot(10 * S, 80));
        assertEquals(45, cool(MIN, 45));
        assertEquals("cool: his own again", 60, cool(2 * MIN, 45));
        assertEquals("hot again: lower again", 45, hot(3 * MIN, 60));
        assertEquals("the switch goes off", 60, step.giveBack(45));
    }

    /** The step is told what the player chose; the number on the view alone does not say who wrote it. */
    @Test
    public void theMenuTellsTheStep() throws IOException {
        String control = source("ui/FpsLimiterControl");
        int save = control.indexOf("private void saveAndApply()"), after = control.indexOf("private void applyCurrentLimit()");
        int told = control.indexOf("AgvnHeatFps.chosen(renderer, chosen)");
        assertTrue("once it is saved and set", save > 0 && save < told && told < after);
        assertTrue("\"Hạ FPS 20\" of the heat warning, where there is no menu",
                source("agvn/AgvnHeatWatch").contains("AgvnHeatFps.chosen(activity.getXServerView(), LOWER_FPS)"));
    }

    @Test
    public void theSwitchOffGivesTheLimitBackAtOnce() {
        assertEquals("nothing held", 60, step.giveBack(60));
        assertEquals(45, hot(0, 60));
        assertEquals(60, step.giveBack(45));
        assertEquals(0, step.held());
    }

    /** Off by default, never for a game that slows down with its frame rate, and never written into the game's settings. */
    @Test
    public void aSwitchOffByDefaultAndNeverForAGameThatRunsByTheFrame() throws IOException {
        String fps = source("agvn/AgvnHeatFps");
        assertTrue(fps.contains("getBoolean(PREF, false)"));
        assertTrue(fps.contains("on(activity) && fits(activity.agvnShortcut())"));
        assertTrue(fps.contains("!AgvnFrameLock.frameLocked(game.getExtra(AgvnGameImporter.EXTRA_ENGINE))"));
        assertFalse("the game keeps the player's limit", fps.contains("putExtra") || fps.contains("setLimit("));
        for (String engine : new String[]{"GAMEMAKER", "WOLFRPG", "RPGMAKER", "SRPG_STUDIO"})
            assertTrue(engine, AgvnFrameLock.frameLocked(engine));
        assertTrue("in the menu, under the limit", source("ui/FpsLimiterControl").contains("AgvnHeatFps.Row("));
        String watch = source("agvn/AgvnHeatWatch");
        assertTrue("on every sample, not only on the one that warns",
                watch.indexOf("autoFps.sample(") < watch.indexOf("if (reason == AgvnHeatRules.Reason.NONE) return;"));
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + name + ".java").toPath()),
                StandardCharsets.UTF_8);
    }
}
