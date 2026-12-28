/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.GameSaveManager;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** "Khôi phục" of a backup of the whole Windows user folder: what comes back, and what the player is told. */
public class AgvnSaveRestoreTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, saves;

    @Before
    public void aWindowsUserFolderAndTheGamesBackups() throws Exception {
        profile = tmp.newFolder("xuser");
        saves = tmp.newFolder("Saves");
    }

    private static File write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private File user(String rel) {
        return new File(profile, rel);
    }

    /** "Sao lưu ngay" of a game whose folder is not known. */
    private File backup() throws Exception {
        File zip = new File(saves, "Game_1700000000000.zip");
        GameSaveManager.writeZip(profile, null, zip);
        return zip;
    }

    private File kept(int second) {
        return new File(saves, "Game_truoc-khi-khoi-phuc_20261229-01020" + second + ".zip");
    }

    private AgvnSavePutBack game(String engine, List<AgvnSaveLocations.Location> places, AgvnSaveOwners.Game... others) {
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("Game One", new File("Game.exe"), null, engine), Arrays.asList(others));
        return new AgvnSavePutBack("Game One", places, owners, profile, new File("none"), null);
    }

    @Test
    public void savesOfOtherGamesStayAsTheyAre() throws Exception {
        // by its title, by what its folder is called like, by its program
        String[] theirs = {"Documents/Red Moon/1.sav", "Documents/GTA San Andreas User Files/GTASAsf1.b", "AppData/Local/ThornSin/1.sav"};
        String own = "AppData/Roaming/Studio/save.dat";
        for (String save : theirs) write(user(save), "10%");
        write(user(own), "10%");
        File backup = backup();
        for (String save : theirs) write(user(save), "60%");
        write(user(own), "60%");
        AgvnSavePutBack game = game("", Collections.emptyList(), new AgvnSaveOwners.Game("Red Moon", new File("Game.exe"), null, ""),
                new AgvnSaveOwners.Game("GTA San Andreas", new File("gta_sa.exe"), null, ""),
                new AgvnSaveOwners.Game("Thorn Sin Remastered", new File("ThornSin.exe"), null, ""));
        assertEquals(1, game.restore(backup, kept(1)));
        for (String save : theirs) assertEquals(save, "60%", read(user(save)));
        assertEquals("10%", read(user(own)));
    }

    @Test
    public void savesRightUnderTheUserFolderComeBack() throws Exception {
        for (String save : Arrays.asList("Zomboid/Saves/map.bin", ".prefs/studio/progress")) {
            write(user(save), "old");
            File backup = backup();
            write(user(save), "broken");
            assertEquals(save, 1, game("", Collections.emptyList()).restore(backup, kept(1)));
            assertEquals("old", read(user(save)));
            // and what it replaced is kept, wherever it was
            assertEquals(1, game("", Collections.emptyList()).restore(kept(1), kept(2)));
            assertEquals("broken", read(user(save)));
            assertTrue(backup.delete() && user(save).delete());
        }
    }
}
