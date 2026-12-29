/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.core.DefaultVersion;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FEX 2611 beside FEX 2601 (AgvnFexNew): a choice in the settings and a fix for a game that crashed or froze, for games
 * FEX runs only, and the default of none.
 */
public class AgvnFexNewTest {
    private static final String NINE = "proton-9.0-arm64ec", DIR = "src/main/java/com/winlator/cmod/";

    @Test
    public void onlyForCodeFexRunsWithAnOlderVersion() {
        assertTrue(AgvnFexNew.applies("2601", NINE, "FEXCore", true));
        assertTrue("a version the player added",
                AgvnFexNew.applies("2508-1", "Proton-10.0-4-arm64ec-9", "FEXCore", true));
        assertTrue("a container that names none", AgvnFexNew.applies(null, NINE, "FEXCore", true));
        assertTrue("64-bit code is FEX's, whatever runs 32-bit code", AgvnFexNew.applies("2601", NINE, "Box64", false));
        assertFalse("WOWBox64 runs it", AgvnFexNew.applies("2601", NINE, "Box64", true));
        assertFalse("Box64 runs all of it", AgvnFexNew.applies("2601", "proton-9.0-x86_64", "FEXCore", false));
        assertFalse(AgvnFexNew.applies("2601", null, "FEXCore", false));
        for (String late : new String[] {AgvnFexNew.VERSION, "2612", "2612.1", "2701"}) {
            assertFalse(late + " is no older", AgvnFexNew.applies(late, NINE, "FEXCore", true));
        }
    }

    /** What has to be measured before this changes: docs/agvn/thanh-phan-tai-khi-can.md, "FEX 2611". */
    @Test
    public void newGamesStillStartWithTheOlderOne() {
        assertEquals("2601", DefaultVersion.FEXCORE);
        assertTrue(new File("src/main/assets/fexcore/fexcore-" + DefaultVersion.FEXCORE + ".tzst").isFile());
    }

    @Test
    public void theSettingsOfferItOnceItIsPublished() {
        JsonArray alone = JsonParser.parseString(AgvnFexNew.with(null)).getAsJsonArray();
        assertEquals("nobody asked for the others yet", 1, alone.size());
        JsonObject own = alone.get(0).getAsJsonObject(); // what ContentsManager.setRemoteProfiles reads of an entry
        assertEquals(ContentProfile.ContentType.CONTENT_TYPE_FEXCORE.toString(), own.get("type").getAsString());
        assertEquals("2611-gn", own.get("verName").getAsString());
        assertEquals(14, own.get("verCode").getAsInt());
        assertEquals(AgvnNewParts.FEXCORE_2611.url(), own.get("remoteUrl").getAsString());

        String others = "[{\"type\":\"FEXCore\",\"verName\":\"2612\",\"verCode\":0,"
                + "\"remoteUrl\":\"https://github.com/a/b.wcp\"}]";
        JsonArray both = JsonParser.parseString(AgvnFexNew.with(others)).getAsJsonArray();
        assertEquals(2, both.size());
        assertEquals(own, both.get(0)); // the first of a name is the one downloaded: never somebody else's 2611-gn
        assertEquals(JsonParser.parseString(others).getAsJsonArray().get(0), both.get(1));

        assertEquals(AgvnNewParts.FEX ? AgvnFexNew.with(others) : others, AgvnFexNew.versions(others));
        assertEquals(AgvnNewParts.FEX ? AgvnFexNew.with(null) : null, AgvnFexNew.versions(null));
    }

    @Test
    public void whatTheSettingsDownloadIsComparedWithThePin() {
        AgvnGithubFile known = AgvnGithubFile.ask(AgvnNewParts.FEXCORE_2611.url()); // no network: GitHub is not asked
        assertEquals(AgvnNewParts.FEXCORE_2611.size, known.size);
        assertEquals("sha256:" + AgvnNewParts.FEXCORE_2611.sha256, known.hash);
    }

    @Test
    public void aStartWithoutItSaysNothingOfTheFix() {
        Map<String, String> ran = new HashMap<>();
        for (String version : new String[] {"", "2601", "2612"}) { // "": its container's
            ran.put(AgvnFexNew.EXTRA, version);
            assertFalse(version, AgvnRepairCheck.on(AgvnFexNew.FIX, AgvnFexNew.VERSION, ran, "", "", ""));
        }
        ran.put(AgvnFexNew.EXTRA, AgvnFexNew.VERSION);
        assertTrue(AgvnRepairCheck.on(AgvnFexNew.FIX, AgvnFexNew.VERSION, ran, "", "", ""));
        // a fix that did not help goes back with the settings kept before it
        assertTrue(AgvnGoodConfig.KEYS.contains(AgvnFexNew.EXTRA));
    }

    @Test
    public void offeredForACrashOrAFreezeAfterWhatNeedsNoDownload() throws Exception {
        AgvnDoctorTest.load();
        List<String> offered = Arrays.asList("deadlock", "froze-waiting", "ue-crash-box", "emulator-noexec-crt",
                "emulator-noexec", "unity-crash", "crash", "closed-on-start", "report-freeze", "report-crash");
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) {
            int at = p.fixes.indexOf(AgvnFexNew.FIX);
            assertEquals(p.id, offered.contains(p.id), at >= 0);
            if (at < 0) continue;
            assertTrue(p.id, p.fixes.contains("emulator-stable") && p.fixes.indexOf("emulator-stable") < at);
            assertTrue(p.id, p.fixes.indexOf("emulator-wowbox64") < at);
        }
        // RPG Maker VX Ace's "No access to memory location" is in every version of FEX (FEX-Emu/FEX#5652)
        assertFalse(AgvnDoctorTest.catalog.byId("dll-no-access").fixes.contains(AgvnFexNew.FIX));
    }

    @Test
    public void itsFilesAreThereBeforeTheGameStarts() throws Exception {
        assertTrue(source("agvn/PreLaunchCheck.java").contains("AgvnFexNew.prepare(activity, shortcut, "));
        assertTrue("the room to unpack it is asked for first",
                source("agvn/AgvnFexNew.java").contains("AgvnPartDialog.await(a, PART, UNPACKED_BYTES)"));
        assertTrue(source("ui/settings/RuntimeSettingsSupport.kt")
                .contains("AgvnFexNew.versions(AgvnMoreList.VERSIONS.found)"));
        // started from the home screen without them: back to the version before, ahead of the note of what it runs with
        String start = source("XServerDisplayActivity.java");
        int back = start.indexOf("AgvnFexNew.atLaunch(this, shortcut);");
        assertTrue(back > 0 && back < start.indexOf("AgvnSessionLog.start(shortcut, envVars);"));
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(DIR + path).toPath()), StandardCharsets.UTF_8);
    }
}
