/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** A newer profile for a game in the library: which games are asked about, and the way back (T23). */
public class AgvnProfileUpdateTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static AgvnProfileCatalog list(int fps) throws Exception {
        return AgvnProfileCatalog.parse("{\"schemaVersion\":1,\"catalogVersion\":" + fps + ",\"entries\":[{\"id\":\"g\","
                + "\"profile\":{\"name\":\"Hero\",\"exe\":\"Hero.exe\",\"fpsLimit\":" + fps + "}}]}");
    }

    @Test
    public void onlyAGameTheListHasAnotherProfileForIsAskedAboutAndOnce() throws Exception {
        File dir = tmp.newFolder("HERO");
        assertTrue(new File(dir, "Hero.exe").createNewFile());
        // as the library keeps it: renamed by the player, with the exe found at the import
        AgvnProfile now = AgvnGameImporter.load(dir, list(30)).profile;
        now.name = "Hero of mine";
        AgvnProfile kept = AgvnProfile.parse(now.toJson());
        assertNull("the profile it has", AgvnProfileUpdate.newer(dir, kept, list(30), null));
        AgvnProfile newer = AgvnProfileUpdate.newer(dir, kept, list(60), null);
        assertEquals(60, newer.getFpsLimit());
        assertNull("answered already", AgvnProfileUpdate.newer(dir, kept, list(60), AgvnProfileSwitch.content(newer)));
        assertNotNull("another one since", AgvnProfileUpdate.newer(dir, kept, list(24), AgvnProfileSwitch.content(newer)));
        assertNotNull("added before the list knew it", AgvnProfileUpdate.newer(dir, AgvnProfile.defaultFor("HERO"), list(60), null));
        assertNull("no profile for that game", AgvnProfileUpdate.newer(tmp.newFolder("OTHER"), kept, list(60), null));
        Files.write(new File(dir, AgvnProfile.FILE_NAME).toPath(), "{\"fpsLimit\":24}".getBytes(StandardCharsets.UTF_8));
        assertNull("the game brings its own", AgvnProfileUpdate.newer(dir, kept, list(60), null));
    }

    @Test
    public void goingBackLeavesWhatWasChangedSince() {
        Map<String, String> entry = new HashMap<>();
        entry.put("screenSize", "1280x720");
        entry.put("nativeFpsLimit", "30");
        entry.put("audioDriver", "alsa");
        entry.put("lastRunAt", "1");
        Map<String, String> changes = new HashMap<>();
        changes.put("screenSize", "960x544");
        changes.put("nativeFpsLimit", "60");
        changes.put("audioDriver", "");
        changes.put("dxwrapper", "wined3d");
        Properties state = new Properties();
        state.setProperty(AgvnGoodConfig.HAS_GOOD, "1");
        assertFalse(AgvnProfileSwitch.canGoBack(state));
        AgvnProfileSwitch.remember(state, entry, changes, "{\"name\":\"Hero\"}");
        assertTrue(AgvnProfileSwitch.canGoBack(state));
        assertEquals("{\"name\":\"Hero\"}", state.getProperty(AgvnProfileSwitch.COPY));

        entry.putAll(changes);
        entry.remove("audioDriver"); // "": the game has none
        entry.put("nativeFpsLimit", "45"); // the player, after the update
        Map<String, String> back = AgvnProfileSwitch.back(state, entry);
        assertEquals("1280x720", back.get("screenSize"));
        assertEquals("alsa", back.get("audioDriver"));
        assertEquals("it had none", "", back.get("dxwrapper"));
        assertFalse("the player's since", back.containsKey("nativeFpsLimit"));
        assertEquals(3, back.size());

        // the next update forgets this one's way back, and nothing else of the game's state
        AgvnProfileSwitch.remember(state, entry, new HashMap<>(), null);
        assertTrue(AgvnProfileSwitch.back(state, entry).isEmpty());
        assertEquals("1", state.getProperty(AgvnGoodConfig.HAS_GOOD));
    }
}
