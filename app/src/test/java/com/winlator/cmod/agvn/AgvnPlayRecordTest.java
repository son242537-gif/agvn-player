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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** How long and how often a game was played: kept by its id, with what was counted under its name before. */
public class AgvnPlayRecordTest {
    private static final String TOEHA = "0b6f7c1e-2f7d-4e57-9a51-5b8c3b1f0a01", OTHER = "9f0c2d44-7a10-4b1b-8f0e-1d2c3b4a5f66";
    private static final Map<String, ?> NONE = Collections.emptyMap();

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File dir;

    @Before
    public void folderIsMadeWhenNeeded() {
        dir = new File(tmp.getRoot(), "agvn/played");
    }

    private void is(long time, int starts, AgvnPlayRecord played) {
        assertEquals(time, played.time);
        assertEquals(starts, played.starts);
    }

    @Test
    public void startsAndTimeAddUpByTheGamesId() {
        is(0, 0, AgvnPlayRecord.of(dir, TOEHA, NONE, "Toeha"));
        assertTrue(AgvnPlayRecord.add(dir, TOEHA, 0, 1)); // the app, at the start
        assertTrue(AgvnPlayRecord.add(dir, TOEHA, 90_000, 0)); // the game's own process, as it goes
        assertTrue(AgvnPlayRecord.add(dir, TOEHA, 0, 1));
        is(90_000, 2, AgvnPlayRecord.of(dir, TOEHA, NONE, "Toeha"));
        is(90_000, 2, AgvnPlayRecord.of(dir, TOEHA, NONE, "Toeha, called otherwise now"));
        is(0, 0, AgvnPlayRecord.of(dir, OTHER, NONE, "Toeha"));
        assertFalse("a card without an id", AgvnPlayRecord.add(dir, "", 5, 1));
        assertFalse(AgvnPlayRecord.add(dir, null, 5, 1));
        assertNull(AgvnPlayRecord.read(dir, null));
    }

    @Test
    public void whatWasCountedUnderTheNameIsCarriedOver() {
        Map<String, Object> old = new HashMap<>();
        old.put("Toeha_playtime", 12_000_000L);
        old.put("Toeha_play_count", 7);
        old.put("Kana_playtime", 60_000L); // never counted a start
        is(12_000_000, 7, AgvnPlayRecord.of(dir, TOEHA, old, "Toeha")); // shown before the game is started again
        assertTrue(AgvnPlayRecord.takeOver(dir, TOEHA, old, "Toeha"));
        AgvnPlayRecord.add(dir, TOEHA, 0, 1);
        assertFalse("once, though the old numbers are still there", AgvnPlayRecord.takeOver(dir, TOEHA, old, "Toeha"));
        is(12_000_000, 8, AgvnPlayRecord.of(dir, TOEHA, old, "Toeha"));
        old.keySet().removeIf(key -> key.startsWith("Toeha"));
        assertFalse("a later game of that name starts from nothing", AgvnPlayRecord.takeOver(dir, OTHER, old, "Toeha"));
        is(0, 0, AgvnPlayRecord.of(dir, OTHER, old, "Toeha"));
        assertTrue(AgvnPlayRecord.takeOver(dir, OTHER, old, "Kana"));
        is(60_000, 0, AgvnPlayRecord.of(dir, OTHER, NONE, "Kana"));
    }

    @Test
    public void anIdIsAFilesNameInItsFolder() {
        assertTrue(AgvnPlayRecord.add(dir, "../../x", 1, 1));
        assertEquals(1, dir.list().length);
        is(1, 1, AgvnPlayRecord.read(dir, "../../x"));
    }

    @Test
    public void onlyTheTimeInFrontCountsAndOnlyOnce() {
        AgvnPlayRecord.Meter meter = new AgvnPlayRecord.Meter();
        meter.save(500, dir, TOEHA);
        assertNull("not in front yet: nothing is written", AgvnPlayRecord.read(dir, TOEHA));
        meter.front(1_000);
        meter.front(2_000); // told twice
        meter.save(61_000, dir, TOEHA); // every minute
        is(60_000, 0, AgvnPlayRecord.read(dir, TOEHA));
        meter.save(121_000, dir, TOEHA);
        meter.away(130_000); // the player looks at another app for an hour
        meter.save(130_005, dir, TOEHA);
        is(129_000, 0, AgvnPlayRecord.read(dir, TOEHA));
        meter.front(3_730_000);
        meter.away(3_731_000);
        meter.save(9_999_999, dir, TOEHA);
        meter.save(9_999_999, dir, TOEHA); // the game's end, after the pause
        is(130_000, 0, AgvnPlayRecord.read(dir, TOEHA));
    }

    @Test
    public void everyWayToStartAndEveryRunnerIsCounted() throws Exception {
        String start = read("XServerDisplayActivity.java"), light = "AgvnHtmlGame.redirect(this)) {\n            com.winlator.cmod.agvn.";
        assertTrue("a light game, before it leaves for its runner", start.contains(light + "AgvnPlayTime.startedLight(this);"));
        assertTrue(start.contains("AgvnPlayTime.started(this, shortcut);"));
        for (String early : new String[]{"ShortcutsFragment.java", "GameDetailFragment.java", "agvn/AgvnRelaunch.java"})
            assertFalse("not when it is only asked for: " + early, read(early).contains("putExtra(\"lastRunAt\""));
        for (String runner : new String[]{"EasyRpg", "Godot", "Html", "Krkr2", "Renpy", "Rgss"})
            assertTrue(runner, read("agvn/Agvn" + runner + "Activity.java").contains("AgvnLightSession.begin(this, "));
        String session = read("agvn/AgvnLightSession.java");
        assertTrue(session.contains("AgvnPlayClock.follow(a);"));
        assertTrue("its process is killed next", session.contains("set(ctx, ENDED, \"1\");\n        AgvnPlayClock.stop(ctx);"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void whatCannotBeWrittenIsAddedTheNextTime() throws Exception {
        AgvnPlayRecord.Meter meter = new AgvnPlayRecord.Meter();
        meter.front(0);
        assertTrue(dir.getParentFile().mkdirs());
        assertTrue(dir.createNewFile()); // no folder can be made there
        meter.save(10_000, dir, TOEHA);
        assertTrue(dir.delete());
        meter.save(15_000, dir, null); // its card has no id yet
        meter.save(20_000, dir, TOEHA);
        is(20_000, 0, AgvnPlayRecord.read(dir, TOEHA));
    }
}
