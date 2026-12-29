/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The saves that go with a game to another container, where it may have saves already. */
public class AgvnGameMoveTest {
    private static final String REL = "AppData/LocalLow/Studio/Game", KEY = "Software\\Studio\\Game";
    private static final long THEN = 1_700_000_000_000L;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File from, to, keep;

    @Before
    public void twoContainers() throws Exception {
        from = tmp.newFolder("wine-9");
        to = tmp.newFolder("wine-10");
        keep = new File(tmp.getRoot(), "kept.zip");
    }

    private static File save(File wine, String name, String text, long time) throws Exception {
        File f = new File(wine, "drive_c/users/xuser/" + REL + "/" + name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(time));
        return f;
    }

    private static String read(File wine, String name) throws Exception {
        return new String(Files.readAllBytes(new File(wine, "drive_c/users/xuser/" + REL + "/" + name).toPath()), StandardCharsets.UTF_8);
    }

    private static void prefs(File wine, String value, String time) throws Exception {
        prefs(wine, "Studio\\\\Game", value, time);
    }

    private static void prefs(File wine, String names, String value, String time) throws Exception {
        Files.write(new File(wine, "user.reg").toPath(), ("WINE REGISTRY Version 2\n\n[Software\\\\" + names + "] 1700000000\n#time="
                + time + "\n\"level_h1\"=" + value + "\n\n").getBytes(StandardCharsets.UTF_8));
    }

    private void move(String key) throws IOException {
        List<AgvnSaveLocations.Location> places = Arrays.asList(
                new AgvnSaveLocations.Location(tmp.getRoot(), "game", AgvnSaveLocations.RPGMAKER_SAVES), // stays: the game's folder
                new AgvnSaveLocations.Location(new File(from, "drive_c/users/xuser/" + REL), "profile/" + REL, null));
        AgvnGameMove.copySaves(places, from, to, key, "Game", () -> keep);
    }

    @Test
    public void savesGoAlongWithTheirTimes() throws Exception {
        save(from, "1.sav", "one", THEN);
        save(from, "deep/2.sav", "two", THEN + 5000);
        move(null);
        assertEquals("one", read(to, "1.sav"));
        assertEquals(THEN + 5000, save(to, "deep/2.sav", read(to, "deep/2.sav"), THEN + 5000).lastModified());
        assertFalse(keep.exists()); // nothing was replaced
        move(null);
        assertFalse(keep.exists()); // the same files again
    }

    @Test
    public void aNewerSaveThereStaysAndAnOlderOneIsKept() throws Exception {
        save(from, "1.sav", "one", THEN);
        save(from, "2.sav", "two", THEN + 5000);
        save(to, "1.sav", "played on there", THEN + 9000);
        save(to, "2.sav", "old", THEN);
        save(to, "3.sav", "only there", THEN);
        move(null);
        assertEquals("played on there", read(to, "1.sav")); // it was overwritten by the older one
        assertEquals("two", read(to, "2.sav"));
        assertEquals("only there", read(to, "3.sav"));
        assertEquals("old", unzipped("2.sav"));
        assertEquals("played on there", unzipped("1.sav"));
    }

    @Test
    public void aLogThatDiffersIsNoSaveToKeep() throws Exception {
        save(from, "1.sav", "one", THEN);
        save(from, "Player.log", "the last run", THEN + 5000); // Unity writes it at every start
        save(to, "1.sav", "one", THEN);
        save(to, "Player.log", "an older run", THEN);
        move(null);
        assertEquals("the last run", read(to, "Player.log"));
        assertFalse(keep.exists()); // all the saves were zipped for it
    }

    private String unzipped(String name) throws Exception {
        File dir = tmp.newFolder();
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            AgvnSaveTransfer.unzip(AgvnSaveTransfer.file(keep), e -> e.endsWith("/" + name) ? new File(dir, name) : null,
                    new ArrayList<>(), copy);
            assertEquals(1, copy.finish(false));
        }
        return new String(Files.readAllBytes(new File(dir, name).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void whichPlayerPrefsAreNewer() throws Exception {
        prefs(from, "dword:00000001", "1da170000000000");
        assertEquals(0x1da170000000000L, AgvnSavePrefs.time(new File(from, "user.reg"), KEY));
        assertEquals(0, AgvnSavePrefs.time(new File(from, "user.reg"), "Software\\Studio"));
        assertEquals(0, AgvnSavePrefs.time(new File(to, "user.reg"), KEY));
        prefs(to, "dword:00000009", "1da180000000000"); // played there since
        move(KEY);
        assertEquals(Collections.singletonList("\"level_h1\"=dword:00000009"), AgvnSavePrefs.read(new File(to, "user.reg"), KEY));
        assertFalse(keep.exists());
    }

    @Test
    public void olderPlayerPrefsAreReplacedAndKept() throws Exception {
        prefs(from, "dword:00000009", "1da180000000000");
        prefs(to, "dword:00000001", "1da170000000000");
        move(KEY);
        List<String> kept = new ArrayList<>();
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            AgvnSaveTransfer.unzip(AgvnSaveTransfer.file(keep), e -> null, kept, copy);
        }
        assertEquals(Collections.singletonList("\"level_h1\"=dword:00000001"), kept);
        assertEquals(Collections.singletonList("\"level_h1\"=dword:00000009"), AgvnSavePrefs.read(new File(to, "user.reg"), KEY));
    }

    @Test
    public void playerPrefsUnderJapaneseNamesGoAlong() throws Exception {
        String names = "\\x30b9\\x30bf\\x30b8\\x30aa\\\\\\x30b2\\x30fc\\x30e0"; // as Wine writes スタジオ\\ゲーム
        prefs(from, names, "dword:00000009", "1da180000000000");
        prefs(to, "dword:00000001", "1da190000000000"); // another game's
        move("Software\\スタジオ\\ゲーム");
        String reg = new String(Files.readAllBytes(new File(to, "user.reg").toPath()), StandardCharsets.UTF_8);
        assertTrue(reg, reg.contains("\n[Software\\\\" + names + "] "));
        assertTrue(reg, reg.endsWith("\n\"level_h1\"=dword:00000009\n"));
        assertEquals(Collections.singletonList("\"level_h1\"=dword:00000001"), AgvnSavePrefs.read(new File(to, "user.reg"), KEY));
    }
}
