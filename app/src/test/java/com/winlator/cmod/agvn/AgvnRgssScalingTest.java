/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** How an RPG Maker XP/VX/VX Ace game's picture is enlarged: what is listed, kept for each game and told mkxp-z. */
public class AgvnRgssScalingTest {
    private static final String GAME = "/sdcard/Games/A";
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void everyWayOfMkxpzIsListedOnceTheAppsOwnFirst() {
        assertEquals(AgvnRgssScaling.SOFT, AgvnRgssScaling.MODES[0]);
        int[] sorted = AgvnRgssScaling.MODES.clone();
        Arrays.sort(sorted);
        assertArrayEquals(new int[]{0, 1, 2, 3, 4}, sorted);
    }

    @Test
    public void aGameKeepsTheSoftWayUntilItsPlayerPicks() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(tmp.getRoot());
        assertEquals("as before", 1, prefs.scaling(GAME));
        prefs.setScaling(GAME, 0);
        AgvnLightPrefs later = new AgvnLightPrefs(tmp.getRoot()); // the next start, in another process
        assertEquals(0, later.scaling(GAME));
        assertEquals("that game only", 1, later.scaling("/sdcard/Games/B"));
        later.setScaling(GAME, AgvnRgssScaling.SOFT);
        assertEquals(1, new AgvnLightPrefs(tmp.getRoot()).scaling(GAME));
        for (String none : new String[]{null, "", "5", "-1", "3.5", "x"}) assertEquals(1, AgvnRgssScaling.of(none));
    }

    @Test
    public void theGameStartsWithTheWayKept() throws Exception {
        AgvnRgssConfig config = new AgvnRgssConfig(tmp.newFolder("ace"), tmp.newFolder("agvn"), null);
        assertEquals(1, json(config).get("smoothScaling").getAsInt());
        config.scaling = 4;
        assertEquals(4, json(config).get("smoothScaling").getAsInt());
        // xBRZ draws clean edges when told at least how many times larger the picture gets: 416 lines on 1440
        assertTrue(json(config).get("xbrzScalingFactor").getAsInt() >= 1440 / 416f);
    }

    private static JsonObject json(AgvnRgssConfig config) {
        return JsonParser.parseString(config.json(null, Collections.emptyList(), false)).getAsJsonObject();
    }

    /** The script takes the file's length less one, and an empty file for none. */
    @Test
    public void theScriptIsToldTheWayByTheFilesLength() throws Exception {
        for (int mode : AgvnRgssScaling.MODES) assertEquals(mode + 1, AgvnRgssScaling.flag(mode).length);
        String script = new String(Files.readAllBytes(new File("src/main/assets/agvn/mkxp-z/agvn_scaling.rb").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(script.contains("ENV['" + AgvnRgssScaling.ENV + "']"));
        assertTrue(script.contains("Graphics.smooth_scaling = size - 1"));
    }
}
