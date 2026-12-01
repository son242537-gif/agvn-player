/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AgvnUpdateInfoTest {
    private static final String SHA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String APK = "https://github.com/son242537-gif/agvn-player/releases/download/v0.1.3/AGVN-Player-0.1.3.apk";

    private static String manifest(String apk, String sha) {
        return "# AGVN Player\r\nversionCode=7\nversionName=0.1.3\napk=" + apk + "\nsize=452345678\nsha256=" + sha
                + "\nnotes=Sửa 9 cài đặt\nnotes=Thêm nút ?\nunknown=ignored\n";
    }

    @Test
    public void readsTheScriptsFile() {
        AgvnUpdateInfo info = AgvnUpdateInfo.parse(manifest(APK, SHA.toUpperCase()));
        assertNotNull(info);
        assertEquals(7, info.versionCode);
        assertEquals("0.1.3", info.versionName);
        assertEquals(APK, info.apkUrl);
        assertEquals(452345678L, info.size);
        assertEquals(SHA, info.sha256);
        assertEquals("Sửa 9 cài đặt\nThêm nút ?", info.notes);
        assertEquals("452 MB", info.sizeText());
        assertTrue(info.isNewerThan(6));
        assertFalse(info.isNewerThan(7));
    }

    /** "Nhận bản thử" (01/12/2026): the test build is one pre-release with a fixed tag; a phone takes the newer one. */
    @Test
    public void aPhoneThatAskedGetsTheTestBuildWhileItIsTheNewerOne() {
        String releases = "https://github.com/son242537-gif/agvn-player/releases/download/";
        assertEquals(releases + "ban-thu/agvn-update.txt", AgvnUpdateInfo.BETA_URL);
        AgvnUpdateInfo stable = AgvnUpdateInfo.parse(manifest(APK, SHA));
        AgvnUpdateInfo beta = AgvnUpdateInfo.parse(manifest(releases + "ban-thu/AGVN-Player.apk", SHA)
                .replace("versionCode=7", "versionCode=9").replace("versionName=0.1.3", "versionName=0.1.4-thu9"));
        assertNotNull(beta);
        assertTrue(beta.isBeta());
        assertFalse(stable.isBeta());
        assertEquals("0.1.4-thu9", AgvnUpdateInfo.newest(stable, beta).versionName);
        assertEquals("no test build published, or it could not be read", stable, AgvnUpdateInfo.newest(stable, null));
        assertEquals(beta, AgvnUpdateInfo.newest(null, beta));
        assertNull(AgvnUpdateInfo.newest(null, null));
        // the release for every phone that follows has a higher code: a phone on the test build moves on to it
        AgvnUpdateInfo next = AgvnUpdateInfo.parse(manifest(APK, SHA).replace("versionCode=7", "versionCode=10"));
        assertEquals(10, AgvnUpdateInfo.newest(next, beta).versionCode);
        assertFalse(AgvnUpdateInfo.newest(next, beta).isBeta());
        assertEquals("the same code: the release for every phone", stable, AgvnUpdateInfo.newest(stable,
                AgvnUpdateInfo.parse(manifest(releases + "ban-thu/AGVN-Player.apk", SHA))));
    }

    @Test
    public void refusesApksFromElsewhereAndBrokenFiles() {
        assertNull(AgvnUpdateInfo.parse(manifest("http://github.com/son242537-gif/agvn-player/releases/download/v1/a.apk", SHA)));
        assertNull(AgvnUpdateInfo.parse(manifest("https://github.com/someone/agvn-player/releases/download/v1/a.apk", SHA)));
        assertNull(AgvnUpdateInfo.parse(manifest("https://example.com/a.apk", SHA)));
        assertNull(AgvnUpdateInfo.parse(manifest(APK.replace("v0.1.3/", "v0.1.3/../../x/"), SHA)));
        assertNull(AgvnUpdateInfo.parse(manifest(APK, "abc")));
        assertNull(AgvnUpdateInfo.parse(manifest(APK, SHA).replace("size=452345678", "size=lots")));
        assertNull(AgvnUpdateInfo.parse(manifest(APK, SHA).replace("versionName=0.1.3\n", "")));
        assertNull(AgvnUpdateInfo.parse("<html>Not Found</html>"));
        assertNull(AgvnUpdateInfo.parse(null));
    }

    @Test
    public void oneChannelTheNewestRelease() {
        assertEquals("https://github.com/son242537-gif/agvn-player/releases/latest/download/agvn-update.txt",
                AgvnUpdateInfo.LATEST_URL);
    }

    @Test
    public void checksAtMostOnceADay() {
        long day = AgvnUpdateInfo.DAY_MS, now = 100 * day;
        assertTrue(AgvnUpdateInfo.dueForCheck(0, now));
        assertFalse(AgvnUpdateInfo.dueForCheck(now - day + 1, now));
        assertTrue(AgvnUpdateInfo.dueForCheck(now - day, now));
        assertTrue(AgvnUpdateInfo.dueForCheck(now + 5000, now)); // the clock went back
    }
}
