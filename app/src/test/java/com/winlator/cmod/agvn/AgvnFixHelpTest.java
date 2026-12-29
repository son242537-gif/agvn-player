/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AgvnFixHelpTest {
    /** Their own words say it all, and they change no game. */
    private static final List<String> PLAIN = Arrays.asList("send-logs", "power-save-settings", "app-settings",
            AgvnStartHang.FIX);
    private static final Pattern LABEL = Pattern.compile("<string name=\"(agvn_(?:nc_)?fix_\\w+)\">(.*?)</string>");
    /** Words of the app's parts a player does not know; DXVK, Gmem... stay as a mark in brackets for the maintainer. */
    private static final Pattern JARGON = Pattern.compile(
            "LRZ|UBWC|BCn|shader|texture|Esync|renderer|Turnip|Input System|sysmem|dựng hình|raw input|GLES");

    @Test
    public void everyFixOfTheListIsExplained() throws IOException {
        AgvnDoctorTest.load();
        Set<String> ids = new HashSet<>();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) ids.addAll(p.fixes);
        assertTrue(ids.size() > 40);
        for (String id : ids) {
            if (PLAIN.contains(id)) assertEquals(id, 0, AgvnFixHelp.text(id));
            else assertNotEquals("no explanation: " + id, 0, AgvnFixHelp.text(id));
        }
    }

    @Test
    public void aButtonSaysItInPlainWords() throws IOException {
        int labels = 0;
        for (String file : new String[]{"agvn_strings", "agvn_repair_strings", "agvn_ui_nc_sualoi_strings"}) {
            Matcher m = LABEL.matcher(new String(Files.readAllBytes(
                    new File("src/main/res/values/" + file + ".xml").toPath()), StandardCharsets.UTF_8));
            for (; m.find(); labels++) assertFalse(m.group(1) + ": " + m.group(2), JARGON.matcher(m.group(2)).find());
        }
        assertTrue(labels > 50);
    }
}
