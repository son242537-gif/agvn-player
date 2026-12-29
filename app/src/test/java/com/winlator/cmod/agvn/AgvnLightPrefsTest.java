/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

/** Two "Chạy nhẹ" games open at once, each in a process of its own, with one settings file. */
public class AgvnLightPrefsTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();
    private File dir;

    @Before
    public void aPhone() throws Exception {
        dir = tmp.newFolder("files");
    }

    @Test
    public void aGameOpenedFirstKeepsWhatALaterOneSet() {
        AgvnLightPrefs first = new AgvnLightPrefs(dir);
        first.setCool("A", true);
        first.setLayout("B", "{\"elements\":[1]}", 7);
        AgvnLightPrefs later = new AgvnLightPrefs(dir);
        later.setLayout("B", "{\"elements\":[2]}", 0);
        later.setCool("A", false);
        later.setHud(true);
        first.setKeysHidden("A", true);

        AgvnLightPrefs now = new AgvnLightPrefs(dir);
        assertTrue(now.keysHidden("A"));
        assertEquals("{\"elements\":[2]}", now.layout("B"));
        assertFalse("switched off there, and not on again", now.cool("A"));
        assertTrue(now.hud());
        assertTrue("the game that runs goes on as it is", first.cool("A"));
    }

    @Test
    public void theLastChoiceCountsAlsoWhenItIsTheOldOne() {
        AgvnLightPrefs first = new AgvnLightPrefs(dir);
        first.setOpacity(0.8f);
        new AgvnLightPrefs(dir).setOpacity(0.5f);
        first.setOpacity(0.8f);
        assertEquals(0.8f, new AgvnLightPrefs(dir).opacity(), 1e-6f);
        first.setLayout("A", "{}", 0);
        first.clearLayout("A");
        assertNull(new AgvnLightPrefs(dir).layout("A"));
    }

    @Test
    public void theTimeIsOffUntilAskedForAndThenInEveryGame() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(dir);
        assertFalse(prefs.clock());
        prefs.setClock(true);
        assertTrue(new AgvnLightPrefs(dir).clock());
        prefs.setClock(false);
        assertFalse(new AgvnLightPrefs(dir).clock());
    }

    @Test
    public void theKeysStayUntilThePlayerWantsThemToFade() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(dir);
        assertFalse(prefs.fade());
        prefs.setFade(true);
        assertTrue(new AgvnLightPrefs(dir).fade());
        prefs.setFade(false);
        assertFalse(new AgvnLightPrefs(dir).fade());
    }

    @Test
    public void aFileThatIsGoneIsWrittenAnewFromWhatWasRead() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(dir);
        prefs.setFastSpeed("A", 4);
        assertTrue(new File(dir, AgvnLightPrefs.FILE_NAME).delete());
        prefs.setHud(true);
        assertEquals(4, new AgvnLightPrefs(dir).fastSpeed("A"));
    }
}
