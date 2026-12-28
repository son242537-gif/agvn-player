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
