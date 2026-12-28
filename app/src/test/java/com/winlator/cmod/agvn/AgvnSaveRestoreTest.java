/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

    @Test
    public void aBackupWithNothingWhereTheGameReadsItsSaves() throws Exception {
        // "Khôi phục" said "restored 1 file", and the save in the game's folder was as broken as before
        write(user("AppData/Roaming/Studio/save.dat"), "of a game not known");
        File backup = backup();
        for (String engine : Arrays.asList("RPGMAKER", "RPGMAKER_MV", "WOLFRPG", "SRPG_STUDIO", "KIRIKIRI", "SIGLUS", "NSCRIPTER", "RENPY")) {
            List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(tmp.newFolder(engine), engine);
            assertFalse(engine, asked(game(engine, places), backup).found);
            write(user("AppData/Roaming/Studio/save.dat"), "played on");
            AgvnSavePutBack game = game(engine, places);
            assertEquals(engine, 1, game.restore(backup, kept(1)));
            assertFalse(engine, game.found);
        }
        assertFalse(asked(game("", Collections.emptyList()), backup).found); // the game's place is not known at all
        // the folder is gone with the saves in it, and called like the game
        write(user("Documents/GameOne/1.sav"), "10%");
        File whole = backup();
        assertTrue(user("Documents/GameOne/1.sav").delete() && user("Documents/GameOne").delete());
        assertTrue(asked(game("", Collections.emptyList()), whole).found);
        // which says nothing for a game that saves in its own folder; what "Xuất save" took there does
        File dir = tmp.newFolder("mv");
        List<AgvnSaveLocations.Location> mv = AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV");
        assertFalse(asked(game("RPGMAKER_MV", mv), whole).found);
        write(new File(dir, "save/file1.rmmzsave"), "10%");
        File export = new File(saves, "Game_save_20261229-010203.zip");
        AgvnSaveTransfer.export(mv, Collections.emptyList(), "Game One", export);
        assertTrue(asked(game("RPGMAKER_MV", mv), export).found);
        AgvnSaveTransfer.export(Collections.emptyList(), Collections.singletonList("\"gold\"=dword:1"), "Game One", export);
        assertFalse(asked(game("UNITY", Collections.emptyList()), export).found);
        assertTrue(asked(new AgvnSavePutBack("Game One", Collections.emptyList(), new AgvnSaveOwners(new AgvnSaveOwners.Game("Game One",
                new File("Game.exe"), null, ""), Collections.emptyList()), profile, new File("none"), "Software\\Studio\\One"), export).found);
    }

    @Test
    public void aRenpyGameReadsTheWindowsUserFolderOnWindowsOnly() throws Exception {
        write(user("AppData/Roaming/RenPy/GameOne-1623456789/1-1-LT1.save"), "10%");
        File one = backup();
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(tmp.newFolder("vn"), "RENPY");
        assertTrue(asked(game("RENPY", places), one).found);
        write(user("AppData/Roaming/RenPy/Other-2/1-1-LT1.save"), "20%");
        File two = new File(saves, "Game_1700000000001.zip");
        GameSaveManager.writeZip(profile, null, two);
        for (File zip : Arrays.asList(one, two)) {
            AgvnSavePutBack light = game("RENPY", places);
            light.light = true;
            assertEquals(zip == one, asked(light, zip).found); // of two games' saves, neither is copied to where it reads
        }
    }

    @Test
    public void savesThatMayBeOfAnotherGameAreToldOf() throws Exception {
        String unknown = "Documents/Studio/slot.sav";
        write(user(unknown), "10%");
        File backup = backup(), dir = tmp.newFolder("mv"), own = write(new File(dir, "save/file1.rmmzsave"), "mine");
        AgvnSaveOwners.Game other = new AgvnSaveOwners.Game("Red Moon", new File("Game.exe"), null, "");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV");
        assertFalse(asked(game("RPGMAKER_MV", places, other), backup).strangers); // as it was then
        assertTrue(own.setLastModified(1_700_000_000_000L) && user(unknown).setLastModified(System.currentTimeMillis() + 60_000));
        assertTrue(asked(game("RPGMAKER_MV", places, other), backup).strangers);
        assertFalse(asked(game("RPGMAKER_MV", places), backup).strangers); // the only game there
        // and its date is not that of this game's saves, unless it may well be one
        assertEquals(1_700_000_000_000L, game("RPGMAKER_MV", places, other).lastPlayed(backup));
        assertEquals(user(unknown).lastModified(), game("", Collections.emptyList(), other).lastPlayed(backup));
    }

    private static AgvnSavePutBack asked(AgvnSavePutBack game, File zip) throws Exception {
        game.lastPlayed(zip);
        return game;
    }

    @Test
    public void aSecondRestoreDoesNotHideWhatTheFirstReplaced() throws Exception {
        String dir = "AppData/LocalLow/Studio/One";
        List<AgvnSaveLocations.Location> places = Collections.singletonList(new AgvnSaveLocations.Location(user(dir), "profile/" + dir, null));
        write(user(dir + "/1.sav"), "backed up");
        write(user(dir + "/Player.log"), "started");
        File backup = backup();
        write(user(dir + "/1.sav"), "played on");
        assertEquals(2, game("UNITY", places).restore(backup, kept(1)));
        write(user(dir + "/Player.log"), "started again to have a look");
        AgvnSavePutBack again = game("UNITY", places);
        assertEquals(0, again.restore(backup, kept(2)));
        assertTrue(again.same);
        assertEquals(kept(1), AgvnSaveBackups.latestKept(saves)); // the only one that is offered back
        // but a save made since, which "Continue" opens, does not stay the newest
        assertTrue(write(user(dir + "/2.sav"), "new").setLastModified(System.currentTimeMillis() + 60_000));
        assertEquals(2, game("UNITY", places).restore(backup, kept(2)));
        assertTrue(kept(2).isFile());
    }

    @Test
    public void playerPrefsThatAreThereAlready() throws Exception {
        File reg = write(new File(tmp.getRoot(), "user.reg"), "WINE REGISTRY Version 2\n\n[Software\\\\Studio\\\\One] 1\n\"gold\"=dword:63\n\n");
        File export = new File(saves, "Game_save_20261229-010203.zip");
        AgvnSaveTransfer.export(Collections.emptyList(), Collections.singletonList("\"gold\"=dword:1"), "Game One", export);
        for (int count = 1; count >= 0; count--) { // put back, then there already
            AgvnSavePutBack game = new AgvnSavePutBack("Game One", Collections.emptyList(), new AgvnSaveOwners(new AgvnSaveOwners.Game(
                    "Game One", new File("Game.exe"), null, "UNITY"), Collections.emptyList()), profile, reg, "Software\\Studio\\One");
            assertEquals(count, game.restore(export, kept(1 + count)));
            assertEquals(count == 0, game.same);
            assertTrue(read(reg).contains("dword:1\n"));
        }
        assertFalse(kept(1).exists());
    }
}
