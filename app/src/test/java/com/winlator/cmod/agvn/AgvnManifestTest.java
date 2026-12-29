/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * What the app asks Android for, and what other apps can open in it. A line more in either is a question from the player
 * or a way in for another app: it is added here on purpose, or not at all.
 */
public class AgvnManifestTest {
    private static Document manifest() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File("src/main/AndroidManifest.xml"));
    }

    private static Set<String> names(String... names) {
        return new TreeSet<>(Arrays.asList(names));
    }

    @Test
    public void thePermissions() throws Exception {
        Set<String> asked = new TreeSet<>();
        NodeList all = manifest().getElementsByTagName("uses-permission");
        for (int i = 0; i < all.getLength(); i++) {
            asked.add(((Element) all.item(i)).getAttribute("android:name").replace("android.permission.", ""));
        }
        assertEquals(names(
                "INTERNET", "ACCESS_NETWORK_STATE", "ACCESS_WIFI_STATE",
                "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE", "MANAGE_EXTERNAL_STORAGE",
                "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_SPECIAL_USE", "FOREGROUND_SERVICE_DATA_SYNC",
                "FOREGROUND_SERVICE_MEDIA_PROJECTION", "POST_NOTIFICATIONS", "POST_PROMOTED_NOTIFICATIONS", "WAKE_LOCK",
                "RECORD_AUDIO", "MODIFY_AUDIO_SETTINGS", "VIBRATE", "HIGH_SAMPLING_RATE_SENSORS",
                "REQUEST_INSTALL_PACKAGES", "com.android.launcher.permission.INSTALL_SHORTCUT"), asked);
    }

    @Test
    public void whatOtherAppsCanOpen() throws Exception {
        Set<String> open = new TreeSet<>();
        for (String kind : new String[]{"activity", "activity-alias", "service", "receiver", "provider"}) {
            NodeList all = manifest().getElementsByTagName(kind);
            for (int i = 0; i < all.getLength(); i++) {
                Element part = (Element) all.item(i);
                if (!part.getAttribute("android:exported").equals("false")) open.add(part.getAttribute("android:name"));
            }
        }
        assertEquals(names(
                "com.winlator.cmod.agvn.SplashActivity", "com.winlator.cmod.MainActivity",
                "com.winlator.cmod.agvn.AgvnOpenArchiveActivity",
                "com.winlator.cmod.XServerDisplayActivity", // front ends; see AgvnOutsideStart
                ".core.WinlatorFilesProvider"), open); // Android's own file picker only: MANAGE_DOCUMENTS
    }

    /** The game screen looks at who started it before anything reads the card, "Chạy nhẹ" included. */
    @Test
    public void theGameScreenAsksFirst() throws Exception {
        File source = new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        String screen = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
        String start = screen.substring(screen.indexOf("public void onCreate(Bundle"));
        int found = start.indexOf("AgvnStartContainer.fix(this)");
        int asks = start.indexOf("if (com.winlator.cmod.agvn.AgvnOutsideStart.stop(this))");
        assertTrue(found > 0 && asks > found);
        assertTrue(start.indexOf("AgvnHtmlGame.redirect(this)") > asks);
        assertTrue(start.indexOf("getIntent()") > asks);
    }
}
