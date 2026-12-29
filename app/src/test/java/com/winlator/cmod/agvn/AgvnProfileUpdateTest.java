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
import java.util.Arrays;
import java.util.Collections;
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

    /** The button to go back stood first for good, over the fix of a problem that came long after the update. */
    @Test
    public void onceTheGameRanWellTheWayBackComesAfterTheOtherFixes() {
        Properties state = new Properties();
        Map<String, String> none = Collections.emptyMap();
        AgvnGoodConfig.setGood(state, none);
        assertFalse("no other profile was taken", AgvnProfileSwitch.ranWell(state));
        AgvnProfileSwitch.remember(state, none, none, "{}");
        assertFalse("not played since: first", AgvnProfileSwitch.ranWell(state));
        AgvnGoodConfig.setGood(state, none);
        assertTrue(AgvnProfileSwitch.ranWell(state) && AgvnProfileSwitch.canGoBack(state));
        AgvnProfileSwitch.remember(state, none, none, "{}");
        assertFalse("another profile since", AgvnProfileSwitch.ranWell(state));

        AgvnFixes.Fix other = new AgvnFixes.Fix("dxvk-other", "", null), logs = new AgvnFixes.Fix("send-logs", "", null);
        assertEquals("before Gửi nhật ký", 1, AgvnFixes.end(Arrays.asList(other, logs)));
        assertEquals(2, AgvnFixes.end(Arrays.asList(logs, other)));
        assertEquals(0, AgvnFixes.end(Collections.emptyList()));
    }

    /** The profile of a page game now says Windows: its saves stayed on "Chạy nhẹ", and the page they are found by was forgotten. */
    @Test
    public void aProfileThatChangesTheWayAGameRunsTakesItsSavesAlong() {
        Map<String, String> entry = new HashMap<>();
        entry.put(AgvnHtmlGame.EXTRA_RUNNER, "html");
        entry.put(AgvnHtmlGame.EXTRA_INDEX, "/game/index.html");
        Map<String, String> changes = new HashMap<>();
        changes.put(AgvnHtmlGame.EXTRA_RUNNER, "");
        changes.put(AgvnHtmlGame.EXTRA_INDEX, "");
        Properties state = new Properties();
        AgvnProfileSwitch.remember(state, entry, changes, null);
        AgvnProfileSwitch.moved(changes, entry);
        assertEquals("1", changes.get(AgvnPageSaveMove.EXTRA));
        assertFalse("the page stays known", changes.containsKey(AgvnHtmlGame.EXTRA_INDEX));

        entry.putAll(changes);
        Map<String, String> back = AgvnProfileSwitch.moved(AgvnProfileSwitch.back(state, entry), entry);
        assertEquals("html", back.get(AgvnHtmlGame.EXTRA_RUNNER));
        assertEquals("not played since: they are there", "", back.get(AgvnPageSaveMove.EXTRA));
        entry.put(AgvnPageSaveMove.EXTRA, ""); // played on Windows since
        assertEquals("1", AgvnProfileSwitch.moved(AgvnProfileSwitch.back(state, entry), entry).get(AgvnPageSaveMove.EXTRA));

        changes.clear();
        changes.put("screenSize", "960x544");
        entry.put(AgvnPageSaveMove.EXTRA, "1");
        assertEquals("another setting: the question is still to come", "1", AgvnProfileSwitch.moved(changes, entry).get(AgvnPageSaveMove.EXTRA));
        assertTrue("nor is it lost when the game is added again", Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).contains(AgvnPageSaveMove.EXTRA));
    }
}
