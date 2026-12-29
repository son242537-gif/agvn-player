/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;

/** A download that ended with the app's process, as after every Windows game, goes on when the library is back. */
public class AgvnUpdateAskedTest {
    private final SharedPreferences prefs = AgvnUpdateTurnTest.prefs(new HashMap<>());

    private static AgvnUpdateInfo version(int code) {
        return AgvnUpdateInfo.parse("versionCode=" + code + "\nversionName=0.1.150\napk=" + AgvnUpdateInfo.APK_PREFIX
                + "v0.1.150/AGVN-Player.apk\nsize=5\nsha256=" + "ab".repeat(32));
    }

    @Test
    public void theVersionThatWasCutOffGoesOnOnce() {
        assertFalse("nobody asked for it", AgvnUpdateAsked.cutOff(prefs) || AgvnUpdateAsked.goesOn(prefs, version(166)));
        AgvnUpdateAsked.begun(prefs, 166);
        assertTrue(AgvnUpdateAsked.cutOff(prefs));
        assertTrue(AgvnUpdateAsked.goesOn(prefs, version(166)));
        assertFalse("the download marks it anew when it begins", AgvnUpdateAsked.goesOn(prefs, version(166)));
    }

    @Test
    public void aVersionTakenBackOrReplacedDoesNotGoOn() {
        for (AgvnUpdateInfo found : new AgvnUpdateInfo[]{version(165), version(167), null}) {
            AgvnUpdateAsked.begun(prefs, 166);
            assertFalse(AgvnUpdateAsked.goesOn(prefs, found));
            assertFalse("nor is it looked for again", AgvnUpdateAsked.cutOff(prefs));
        }
    }

    @Test
    public void oneThatEndedDoesNotGoOn() {
        AgvnUpdateAsked.begun(prefs, 166);
        AgvnUpdateAsked.ended(prefs);
        assertFalse(AgvnUpdateAsked.cutOff(prefs));
    }

    /** What only a phone runs: each download is marked, each end takes the mark away, and the library looks for it. */
    @Test
    public void theDownloadKeepsTheMark() throws Exception {
        String begin = source("AgvnUpdateDownload.java"), end = source("AgvnUpdateEnd.java");
        assertTrue(begin.contains("AgvnUpdateAsked.begun(") && begin.contains("AgvnUpdateEnd.ended(app, it, failed)"));
        String ended = end.substring(end.indexOf("static void ended("));
        assertTrue("before anything returns", ended.indexOf("AgvnUpdateAsked.ended(prefs(app));") < ended.indexOf("return;"));
        String resume = end.substring(end.indexOf("public static void onResume("), end.indexOf("static boolean goesOn("));
        assertTrue(resume.contains("AgvnUpdateDialogs.goOn(activity)"));
        assertTrue(source("AgvnUpdateDialogs.java").contains("failed == null && AgvnUpdateEnd.goesOn(activity, found, manual)"));
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name)), StandardCharsets.UTF_8);
    }
}
