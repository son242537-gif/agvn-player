/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;
import java.util.Properties;

/** A change the app saw ending a game is not in a warning again, though the fixes tried were forgotten since. */
public class AgvnFailedFixTest {
    private static final long APP = 149;
    private static final Map<String, String> WAS = Collections.singletonMap("dxwrapperConfig", "version=1.10.3"),
            NOW = Collections.singletonMap("dxwrapperConfig", "version=2.3.1");
    private static final AgvnFixes.Fix DXVK = new AgvnFixes.Fix("dxvk-other", "Đổi DXVK sang bản 2.3.1", "2.3.1");

    /** The bar over a slow game put {@code DXVK} on while it played; that session ran without it. */
    private static Properties slowGame() {
        Properties state = new Properties();
        AgvnGoodConfig.addTried(state, DXVK.id, WAS, NOW);
        AgvnFailedFix.putOn(state, DXVK, WAS, NOW);
        assertFalse("it ran without it", AgvnFailedFix.ended(state, WAS, false, APP));
        assertFalse(AgvnFailedFix.failed(state, DXVK, APP));
        return state;
    }

    @Test
    public void aChangeThatEndedTheGameIsNotOfferedAgain() {
        Properties state = slowGame();
        assertTrue(AgvnFailedFix.ended(state, NOW, true, APP));
        // the player took the old settings back, and the game ran well: the fixes tried are forgotten
        assertTrue(AgvnFailedFix.ended(state, WAS, false, APP));
        AgvnGoodConfig.setGood(state, WAS);
        assertTrue(AgvnGoodConfig.tried(state).isEmpty());
        assertTrue(AgvnFailedFix.failed(state, DXVK, APP));
        assertFalse("another version of DXVK", AgvnFailedFix.failed(state, new AgvnFixes.Fix(DXVK.id, "", "2.4.1"), APP));
        assertFalse("a later app may run it", AgvnFailedFix.failed(state, DXVK, APP + 1));
    }

    @Test
    public void aChangeTheGameRanWithDidNotFail() {
        Properties state = slowGame();
        assertTrue(AgvnFailedFix.ended(state, NOW, false, APP)); // it ran with it...
        assertTrue(AgvnFailedFix.ended(state, NOW, true, APP)); // ...so a crash later on is not its doing
        assertFalse(AgvnFailedFix.failed(state, DXVK, APP));
        Properties undone = slowGame();
        AgvnFailedFix.ended(undone, WAS, true, APP); // the player had changed it back in "Cấu hình"
        assertFalse(AgvnFailedFix.failed(undone, DXVK, APP));
    }

    @Test
    public void aGameThatCrashedBeforeItIsNotMadeWorse() {
        Properties state = new Properties();
        assertTrue(AgvnFailedFix.ended(state, WAS, true, APP)); // it crashed as it started: "Tự sửa lỗi" asked
        AgvnFailedFix.putOn(state, DXVK, WAS, NOW);
        assertTrue(AgvnFailedFix.ended(state, NOW, true, APP));
        assertFalse("it did not help, which \"tried\" says", AgvnFailedFix.failed(state, DXVK, APP));
        assertFalse("nothing new to keep", AgvnFailedFix.ended(state, NOW, true, APP));
    }

    @Test
    public void aChangeOfNoSettingIsNotWatched() {
        Properties state = new Properties();
        AgvnFailedFix.putOn(state, DXVK, WAS, NOW);
        AgvnFailedFix.putOn(state, new AgvnFixes.Fix("rgss-light", "", "rgss"), WAS, WAS); // the game leaves Windows
        assertTrue(state.toString(), state.isEmpty());
        assertTrue(AgvnFailedFix.ended(state, NOW, true, APP));
        assertEquals(Collections.singleton("endedSoon"), state.stringPropertyNames());
    }

    /** After "Vẫn còn lỗi" the black-screen bar asked for "Đồng bộ khung hình" again, over the next fix on trial. */
    @Test
    public void whatDidNotHelpIsNotOfferedAgain() {
        AgvnFixes.Fix sync = new AgvnFixes.Fix("present-sync", "Bật Đồng bộ khung hình", "1");
        Map<String, String> off = Collections.singletonMap("graphicsDriverConfig", "syncFrame=0;disablePresentWait=0"),
                on = Collections.singletonMap("graphicsDriverConfig", "syncFrame=1;disablePresentWait=1");
        Properties state = new Properties();
        assertSame(sync, AgvnFailedFix.untried(state, sync, APP));
        assertNull("none for this game", AgvnFailedFix.untried(state, null, APP));
        AgvnGoodConfig.addTried(state, sync.id, off, on);
        AgvnFailedFix.putOn(state, sync, off, on);
        assertNull("still black with it", AgvnFailedFix.untried(state, sync, APP));
        AgvnFailedFix.ended(state, on, true, APP);
        AgvnGoodConfig.setGood(state, off);
        assertNull("the game ended with it", AgvnFailedFix.untried(state, sync, APP));
        assertSame("a later app may run it", sync, AgvnFailedFix.untried(state, sync, APP + 1));
    }

    @Test
    public void aScreenTheGameEndedOnIsNotOfferedAgain() {
        Map<String, String> small = Collections.singletonMap("screenSize", "854x480"),
                large = Collections.singletonMap("screenSize", "1280x720");
        Properties state = new Properties();
        AgvnFailedFix.putOn(state, AgvnFailedFix.screen("1280x720"), small, large);
        assertFalse("the session it was asked in", AgvnFailedFix.ended(state, small, false, APP));
        assertTrue(AgvnFailedFix.ended(state, large, true, APP));
        assertTrue(AgvnFailedFix.failed(state, AgvnFailedFix.screen("1280x720"), APP));
        assertFalse("another size", AgvnFailedFix.failed(state, AgvnFailedFix.screen("1600x900"), APP));
    }

    /** The black-screen bar leaves out what did not help, and what it puts on the game is kept to tell that. */
    @Test
    public void theBlackScreenBarUsesIt() throws IOException {
        String bar = source("AgvnBlackScreen");
        assertTrue(bar.contains("AgvnPresentSync.blackFix(activity, s, state) : null;"));
        assertTrue(bar.contains("AgvnFailedFix.failed(state, AgvnFailedFix.screen(bigger),"));
        assertTrue(bar.substring(bar.indexOf("private void offerTrial("), bar.indexOf("private void show("))
                .contains("AgvnRepair.start(activity, s, black, fix)"));
        assertTrue(source("AgvnPresentSync").contains(
                "return AgvnFailedFix.untried(state, AgvnRepairFixes.make(a, s, \"present-sync\"),"));
        assertTrue(source("AgvnScreenFit").contains(
                "AgvnFailedFix.putOn(state, AgvnFailedFix.screen(screen), was, AgvnGoodConfig.snapshot(s));"));
    }

    /** Put on: every fix that changes the game. Read: at a game's end, a trial's too. Left out: of every warning. */
    @Test
    public void theFixesAndTheDoctorUseIt() throws IOException {
        assertTrue(source("AgvnFixApply").contains("AgvnFailedFix.putOn(state, fix, was, AgvnGoodConfig.snapshot(s));"));
        assertTrue(source("AgvnDoctor").contains(
                "AgvnFailedFix.ended(state, now, AgvnRepairEnd.endedTooSoon(ev, f != null), AgvnUpdater.installedCode(ctx))"));
        assertTrue(source("AgvnRepairEnd").contains(
                "AgvnFailedFix.ended(state, ran, true, AgvnUpdater.installedCode(ctx));"));
        String fixes = source("AgvnFixes");
        String warning = fixes.substring(fixes.indexOf("static List<Fix> applicable("), fixes.indexOf("but those in {@code tried}"));
        assertTrue(warning.contains("fixes.removeIf(fix -> AgvnFailedFix.failed(state, fix, app));"));
        for (String caller : new String[]{"AgvnSlowBar", "AgvnDoctorDialog"})
            assertTrue(caller, source(caller).contains("AgvnFixes.applicable(a, s, f, state)"));
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()),
                StandardCharsets.UTF_8);
    }
}
