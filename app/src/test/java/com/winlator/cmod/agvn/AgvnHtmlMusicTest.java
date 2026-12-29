/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;

public class AgvnHtmlMusicTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void onlyAGameWhoseEngineHasTheDecoderIsAsked() throws Exception {
        File index = new File(tmp.getRoot(), "index.html"), js = tmp.newFolder("js");
        assertFalse(AgvnHtmlMusic.fits(index));
        assertTrue(new File(js, "rmmz_core.js").createNewFile());
        assertFalse("a game that ships without it", AgvnHtmlMusic.fits(index));
        assertTrue(new File(tmp.newFolder("js", "libs"), "vorbisdecoder.js").createNewFile());
        assertTrue(AgvnHtmlMusic.fits(index));
    }

    @Test
    public void nothingChangesUntilThePlayerTurnsItOn() {
        assertEquals("", AgvnHtmlMusic.script(what -> false));
        assertEquals("window.__agvnMusicEarly = true;\n", AgvnHtmlMusic.script(AgvnHtmlMusic.EARLY::equals));
        assertTrue("it tells a long wait in every game", Arrays.asList(AgvnHtmlNode.SCRIPTS).contains("agvn/html-music.js"));
    }
}
