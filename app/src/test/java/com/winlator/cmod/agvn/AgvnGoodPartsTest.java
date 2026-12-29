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
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** An update of the app that broke a game is seen after two starts without a picture, and what it ran with is known. */
public class AgvnGoodPartsTest {
    private static final long BEFORE = 160, AFTER = 163;
    private final Properties state = new Properties();

    private static Map<String, String> parts(String driver, String dxvk, String fex, String box64) {
        Map<String, String> parts = new LinkedHashMap<>();
        parts.put(AgvnGoodParts.DRIVER, driver);
        parts.put(AgvnGoodParts.DXVK, dxvk);
        parts.put(AgvnGoodParts.FEX, fex);
        parts.put(AgvnGoodParts.BOX64, box64);
        return parts;
    }

    private void ranWellBeforeTheUpdate() {
        AgvnGoodParts.begins(state, parts("turnip26.1.0", "2.3.1", "2601", "0.4.2"), BEFORE);
        AgvnGoodConfig.setGood(state, Collections.emptyMap());
    }

    /** The faked bad update: another Turnip and another FEXCore. */
    private void startsAfterIt() {
        AgvnGoodParts.begins(state, parts("turnip26.2.0", "2.3.1", "2607", "0.4.2"), AFTER);
    }

    @Test
    public void twoStartsWithoutAPictureAfterABadUpdateBringTheOldPartsBack() {
        ranWellBeforeTheUpdate();
        startsAfterIt();
        assertTrue("one may be the player leaving early", AgvnGoodParts.before(state).isEmpty());
        startsAfterIt();
        Map<String, String> old = AgvnGoodParts.before(state);
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(AgvnGoodParts.DRIVER, "turnip26.1.0");
        expected.put(AgvnGoodParts.FEX, "2601");
        assertEquals("only what is another one now", expected, old);
        assertEquals("the button carries them", expected, AgvnGoodParts.read(AgvnGoodParts.written(old)));

        // with them on, the game runs: these are the good ones of the new app, and nothing is offered any more
        AgvnGoodParts.begins(state, parts("turnip26.1.0", "2.3.1", "2601", "0.4.2"), AFTER);
        AgvnGoodConfig.setGood(state, Collections.emptyMap());
        for (int i = 0; i < 3; i++) startsAfterIt();
        assertTrue("the same app: not the update", AgvnGoodParts.before(state).isEmpty());
    }

    @Test
    public void startsBeforeTheUpdateDoNotCount() {
        ranWellBeforeTheUpdate();
        for (int i = 0; i < 2; i++) AgvnGoodParts.begins(state, parts("turnip26.1.0", "1.10.3", "2601", "0.4.2"), BEFORE);
        assertFalse("no update came between", AgvnGoodParts.updated(state));
        startsAfterIt();
        assertFalse(AgvnGoodParts.updated(state));
        startsAfterIt();
        assertTrue(AgvnGoodParts.updated(state));
    }

    @Test
    public void nothingToGoBackToIsNotOffered() {
        startsAfterIt();
        startsAfterIt();
        assertFalse("it never ran well here", AgvnGoodParts.updated(state));

        ranWellBeforeTheUpdate();
        for (int i = 0; i < 2; i++) AgvnGoodParts.begins(state, parts("turnip26.1.0", "2.3.1", "2601", "0.4.2"), AFTER);
        assertTrue("the update is known, for the log", AgvnGoodParts.updated(state));
        assertTrue("but what it changed is inside the app", AgvnGoodParts.before(state).isEmpty());

        for (int i = 0; i < 2; i++) AgvnGoodParts.begins(state, parts("turnip26.1.0", "", "2601", "0.4.2"), AFTER);
        assertTrue("WineD3D now: a setting, not another DXVK", AgvnGoodParts.before(state).isEmpty());
    }

    @Test
    public void stateFromBeforeThisVersionIsLeftAlone() {
        state.setProperty(AgvnGoodConfig.HAS_GOOD, "1");
        AgvnGoodConfig.setGood(state, Collections.emptyMap()); // no start of this version: no parts known
        assertNull(state.getProperty("parts.good.app"));
        startsAfterIt();
        startsAfterIt();
        assertTrue(AgvnGoodParts.before(state).isEmpty());
    }

    @Test
    public void aStartThatLeftNothingToReadIsAskedAboutToo() throws IOException {
        AgvnDoctorTest.load();
        assertNull("no other problem is named for it", AgvnDoctorTest.catalog.find(new AgvnEvidence()));
        assertEquals(Arrays.asList(AgvnGoodParts.FIX, "send-logs"), AgvnDoctorTest.catalog.byId(AgvnGoodParts.PROBLEM).fixes);
        String doctor = read("agvn/AgvnDoctor");
        assertTrue(doctor.contains("if (f == null) f = AgvnGoodParts.finding(ctx, s, state);"));
        assertTrue(doctor.contains("&& AgvnGoodParts.finding(ctx, s, AgvnGoodConfig.load(ctx, s)) == null) return;"));
    }

    @Test
    public void whereItHangs() throws IOException {
        String screen = read("XServerDisplayActivity"); // after the driver's fallback and DXVK's fit are settled
        assertTrue(screen.indexOf("                extractGraphicsDriverFiles();\n") < screen.indexOf("AgvnGoodParts.launched(this, shortcut,"));
        assertTrue(screen.indexOf("                setupWineSystemFiles();\n") < screen.indexOf("AgvnGoodParts.launched(this, shortcut,"));
        assertTrue(read("agvn/AgvnSlowWatch").contains("AgvnGoodParts.polled(activity, shortcut);"));
        for (String key : Arrays.asList("graphicsDriverConfig", "dxwrapperConfig", "fexcoreVersion", "box64Version"))
            assertTrue(key + " goes back when it does not help", AgvnRepair.keys().contains(key));
        assertFalse("a \"Chạy nhẹ\" game has none of these parts", AgvnFixes.fits(AgvnGoodParts.FIX, AgvnHtmlGame.RUNNER_HTML));
    }

    private static String read(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/" + name + ".java")),
                StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
