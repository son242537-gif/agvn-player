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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

/** "Lấy lại save đã thay": what is offered, and what its question says of the saves that are kept. */
public class AgvnSaveUndoTest {
    private static final String REL = "AppData/LocalLow/Studio/Game", KEY = "Software\\Studio\\Game";
    private static final long THEN = 1_700_000_000_000L;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File from, to, saves;

    @Before
    public void twoContainers() throws Exception {
        from = tmp.newFolder("wine-10");
        to = tmp.newFolder("wine-9");
        saves = tmp.newFolder("Saves");
    }

    private static File save(File wine, String name, String text, long time) throws Exception {
        File f = new File(wine, "drive_c/users/xuser/" + REL + "/" + name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(time));
        return f;
    }

    private static void level(File wine, String value, long ms) throws Exception {
        Files.write(new File(wine, "user.reg").toPath(), ("WINE REGISTRY Version 2\n\n[Software\\\\Studio\\\\Game] 1700000000\n#time="
                + Long.toHexString((ms + 11_644_473_600_000L) * 10_000) + "\n\"level\"=" + value + "\n\n").getBytes(StandardCharsets.UTF_8));
    }

    private static List<AgvnSaveLocations.Location> places(File wine) {
        return Collections.singletonList(new AgvnSaveLocations.Location(new File(wine, "drive_c/users/xuser/" + REL), "profile/" + REL, null));
    }

    private AgvnSavePutBack game() {
        return new AgvnSavePutBack("Game", places(to), new AgvnSaveOwners(new AgvnSaveOwners.Game("Game", new File("Game.exe"), null,
                "UNITY"), Collections.emptyList()), new File(to, "drive_c/users/xuser"), new File(to, "user.reg"), KEY);
    }

    /** The game goes from one Wine to the other; what it replaced there, or null. */
    private File change() throws Exception {
        AgvnGameMove.copySaves(places(from), from, to, KEY, "Game", () -> new File(saves, "Game_truoc-khi-chuyen_20261229-010203.zip"));
        return AgvnSaveBackups.latestKept(saves);
    }

    @Test
    public void theRealProgressAChangeOfWineReplacedComesBack() throws Exception {
        level(to, "dword:00000063", THEN); // left behind by an app that did not take it along
        level(from, "dword:00000001", THEN + 86_400_000); // so the game was begun again
        File kept = change();
        assertNull(AgvnSaveBackups.latest(saves)); // the button was grey: nothing had been backed up
        AgvnSavePutBack game = game();
        long last = game.lastPlayed(kept);
        assertEquals(THEN, game.saved, 2_000); // not the time of the change, as if they were the last ones played
        assertTrue(AgvnSaveBackups.newer(kept, game.saved, last));
        assertEquals(1, game().restore(kept, new File(saves, "Game_truoc-khi-khoi-phuc_20261229-020304.zip")));
        assertEquals(Collections.singletonList("\"level\"=dword:00000063"), AgvnSavePrefs.read(new File(to, "user.reg"), KEY));
    }

    @Test
    public void theNewestSaveMayBeAmongThoseOfTheOtherWine() throws Exception {
        save(from, "1.sav", "one", THEN + 5_000);
        save(to, "1.sav", "old", THEN);
        save(to, "2.sav", "played there last", THEN + 9_000); // stays
        File kept = change();
        AgvnSavePutBack game = game();
        long last = game.lastPlayed(kept);
        assertEquals(THEN + 9_000, game.saved, 2_000);
        assertFalse(AgvnSaveBackups.newer(kept, game.saved, last));
        assertTrue(AgvnSaveBackups.newer(kept, game.saved, THEN + 60_000)); // played on after the change
    }

    @Test
    public void whatWasJustPutBackIsNoNewerSave() throws Exception {
        save(to, "1.sav", "backed up", THEN);
        File backup = new File(saves, "Game_save_20261229-010203.zip");
        AgvnSaveTransfer.export(places(to), Collections.emptyList(), "Game", backup);
        long played = System.currentTimeMillis() - 3_600_000;
        File sav = save(to, "1.sav", "played on", played);
        assertEquals(1, game().restore(backup, new File(saves, "Game_truoc-khi-khoi-phuc_20261229-020304.zip")));
        File kept = AgvnSaveBackups.latestKept(saves);
        AgvnSavePutBack game = game();
        long last = game.lastPlayed(kept);
        assertEquals(played, game.saved, 2_000);
        assertTrue(last > played); // of just now, though it is the older save
        assertFalse(AgvnSaveBackups.newer(kept, game.saved, last));
        assertTrue(sav.setLastModified(kept.lastModified() + 600_000)); // but one played since is
        assertTrue(AgvnSaveBackups.newer(kept, game.saved, game.lastPlayed(kept)));
    }
}
