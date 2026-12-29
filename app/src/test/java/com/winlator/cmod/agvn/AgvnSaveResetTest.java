/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static com.winlator.cmod.agvn.AgvnRenpyPhone.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** "Xóa save, chơi lại từ đầu": only the game's saves go, only once a copy has them, and the copy brings them back. */
public class AgvnSaveResetTest {
    private static final String KEY = "Software\\Studio\\Kana", UNITY = "AppData/LocalLow/Studio/Kana";
    private static final String REG = "WINE REGISTRY Version 2\n\n[Software\\\\Studio\\\\Kana] 1700000000\n#time=1da1747c66d0000\n";
    private static final String SCREEN = "\"Screenmanager Resolution Width_h1\"=dword:00000356\n";
    private static final String GOLD = "\"gold_h1\"=hex:41,42,\\\n  43,00\n", OTHER = "\n[Software\\\\Other] 1700000000\n\"gold_h1\"=dword:00000001\n";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, userReg, zip, kept;

    @Before
    public void aWindowsUserFolder() throws Exception {
        profile = tmp.newFolder("xuser");
        userReg = new File(tmp.getRoot(), "user.reg");
        zip = new File(tmp.newFolder("Kana"), "Kana_truoc-khi-xoa_20261229-010203.zip");
        kept = new File(tmp.getRoot(), "kept.zip");
    }

    private AgvnSaveSet set(List<AgvnSaveLocations.Location> places, String prefsKey) throws IOException {
        return new AgvnSaveSet("Kana", AgvnSaveReset.places(places, profile), profile, null, userReg, prefsKey);
    }

    private void erase(List<AgvnSaveLocations.Location> places, String prefsKey) throws Exception {
        AgvnSaveReset.erase(set(places, prefsKey), zip, () -> set(places, prefsKey), userReg, prefsKey);
    }

    private int restore(List<AgvnSaveLocations.Location> places, String prefsKey) throws Exception {
        return new AgvnSavePutBack("Kana", places, new AgvnSaveOwners(new AgvnSaveOwners.Game("Kana", new File("Kana.exe"), null, ""),
                Collections.emptyList()), profile, userReg, prefsKey).restore(zip, kept);
    }

    private AgvnSaveLocations.Location inProfile(String rel, boolean sure) {
        return new AgvnSaveLocations.Location(new File(profile, rel), "profile/" + rel, null, sure);
    }

    @Test
    public void onlyTheSavesInAGameFolderGoAndComeBack() throws Exception {
        String[][] games = {{"RPGMAKER", "Save1.rvdata2"}, {"NSCRIPTER", "save1.dat"}, {"WOLFRPG", "Save/SaveData01.sav"},
                {"KIRIKIRI", "savedata/data0.ksd"}, {"RPGMAKER_MV", "www/save/file1.rpgsave"}, {"RENPY", "game/saves/1-1-LT1.save"}};
        for (String[] game : games) {
            File dir = tmp.newFolder(game[0]), save = new File(dir, game[1]), exe = new File(dir, "Game.exe"), data = new File(dir, "www/Data/Map1.rvdata2");
            write(exe, "MZ");
            write(data, "the game's own");
            write(save, "60%");
            List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(dir, game[0]);
            erase(places, null);
            assertTrue(game[0], set(places, null).isEmpty());
            assertFalse(game[0], save.exists() || new File(save.getPath() + AgvnSaveCopy.PART).exists());
            assertTrue(game[0], exe.isFile() && data.isFile());
            assertEquals(game[0], 1, restore(places, null));
            assertEquals(game[0], "60%", read(save));
            assertFalse("there was none to keep", kept.exists());
            assertTrue(zip.delete());
        }
    }

    @Test
    public void whatAUnityGameKeepsInTheRegistryGoesTooAndComesBack() throws Exception {
        write(new File(profile, UNITY + "/1.sav"), "60%");
        write(new File(profile, UNITY + "/Player.log"), "a log");
        write(userReg, REG + SCREEN + GOLD + OTHER);
        List<AgvnSaveLocations.Location> places = Collections.singletonList(inProfile(UNITY, true));
        List<String> before = AgvnSavePrefs.read(userReg, KEY);
        erase(places, KEY);
        assertArrayOfNames("Player.log", new File(profile, UNITY));
        assertEquals("the size of the screen is no save", Collections.singletonList(SCREEN.trim()), AgvnSavePrefs.read(userReg, KEY));
        assertTrue("the other game's stay", read(userReg).startsWith(REG.substring(0, REG.indexOf("#time="))) && read(userReg).endsWith(SCREEN + OTHER));
        assertTrue("of all Wines this one is the newest", AgvnSavePrefs.time(userReg, KEY) > 0x1da1747c66d0000L);
        restore(places, KEY);
        assertEquals("60%", read(new File(profile, UNITY + "/1.sav")));
        assertEquals(before, AgvnSavePrefs.read(userReg, KEY));

        // one that has nothing but these values
        erase(Collections.emptyList(), KEY);
        assertEquals(1, AgvnSavePrefs.read(userReg, KEY).size());
        assertEquals(0, AgvnSavePrefs.remove(userReg, KEY, line -> line.contains("gold")));
        assertEquals(0, AgvnSavePrefs.remove(new File("none.reg"), KEY, line -> true));
    }

    private static void assertArrayOfNames(String names, File dir) {
        String[] there = dir.list();
        Arrays.sort(there);
        assertEquals(names, String.join(" ", there));
    }

    @Test
    public void aFolderThatMayBeAnotherGamesStaysAndIsInTheCopy() throws Exception {
        File sure = new File(profile, "Documents/Kana/1.sav"), like = new File(profile, "Documents/Kana User Files/1.sav");
        write(sure, "60%");
        write(like, "70%");
        List<AgvnSaveLocations.Location> places = Arrays.asList(inProfile("Documents/Kana", true), inProfile("Documents/Kana User Files", false));
        erase(places, null);
        assertFalse(sure.exists());
        assertEquals("70%", read(like));
        assertTrue(AgvnSaveTransfer.names(AgvnSaveTransfer.file(zip)).contains("profile/Documents/Kana User Files/1.sav"));
    }

    /** On Windows such a game keeps each save twice, and goes on with the newer of the two: both have to go. */
    @Test
    public void theOtherFolderOfARenpyGameGoesToo() throws Exception {
        AgvnRenpyPhone game = new AgvnRenpyPhone(tmp.getRoot(), profile, zip.getParentFile(), "seven", "lib/py2-windows-i686", true);
        File windows = new File(profile, "AppData/Roaming/RenPy/project_x-1612"), other = new File(profile, "AppData/Roaming/RenPy/Red-1/1-1-LT1.save");
        write(game.own("1-1-LT1.save"), "10%");
        write(new File(windows, "1-1-LT1.save"), "10%");
        write(new File(windows, "1-2-LT1.save"), "20%, only here");
        write(game.seven("1-1-LT1.save"), "60%");
        write(other, "30%");
        erase(game.places(), null);
        assertFalse(game.own("1-1-LT1.save").exists() || game.seven("1-1-LT1.save").exists());
        assertArrayOfNames("", windows);
        assertEquals("30%", read(other));
        game.start();
        assertFalse("the game begins anew", game.seven("1-1-LT1.save").exists());
        assertEquals(4, game.game().restore(zip, kept));
        assertEquals("60%", read(game.seven("1-1-LT1.save")));
        assertEquals("20%, only here", read(new File(windows, "1-2-LT1.save")));
    }

    /** Older apps kept a web game's saves in the browser, and a save folder without any is filled from there. */
    @Test
    public void whatTheBrowserKeptOfAWebGameDoesNotComeBack() throws Exception {
        File game = tmp.newFolder("mz");
        AgvnHtmlSaves saves = new AgvnHtmlSaves(game);
        assertTrue(saves.write("file1.rmmzsave", "60%"));
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(game, "RPGMAKER_MV");
        erase(places, null);
        assertFalse(saves.exists("file1.rmmzsave"));
        assertTrue("none, and that is meant", saves.any());
        assertTrue(set(places, null).isEmpty());
        assertFalse(new AgvnHtmlSaves(tmp.newFolder("new")).any());
    }

    @Test
    public void nothingGoesWithoutAWholeCopyOrWhenOneCannotGo() throws Exception {
        File game = tmp.newFolder("rpg"), one = new File(game, "Save1.rvdata2"), two = new File(game, "Save2.rvdata2");
        write(one, "10%");
        write(two, "60%");
        write(userReg, REG + GOLD);
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(game, "RPGMAKER");
        assertThrows(IOException.class, () -> AgvnSaveReset.erase(set(places, KEY), zip, () -> {
            write(two, "61%");
            return set(places, KEY);
        }, userReg, KEY));
        assertFalse("a copy without the last save", zip.exists());
        assertThrows(IOException.class, () -> AgvnSaveReset.erase(set(places, KEY), new File(tmp.getRoot(), "no such folder/a.zip"),
                () -> set(places, KEY), userReg, KEY));
        assertArrayOfNames("Save1.rvdata2 Save2.rvdata2", game);

        write(new File(userReg.getPath() + AgvnSaveCopy.PART, "file"), "the registry cannot be written");
        assertThrows(IOException.class, () -> erase(places, KEY));
        assertArrayOfNames("Save1.rvdata2 Save2.rvdata2", game);
        assertEquals("10%61%", read(one) + read(two));
        assertEquals(REG + GOLD, read(userReg));
        assertTrue("the copy is whole", set(places, KEY).in(zip, true));
    }

    @Test
    public void anotherEntryWithTheSameSavesIsNamed() throws Exception {
        File dir = tmp.newFolder("wolf");
        AgvnSaveOwners.Game twice = new AgvnSaveOwners.Game("Kana (2)", new File(dir, "Game.exe"), dir, "WOLFRPG");
        AgvnSaveOwners.Game beside = new AgvnSaveOwners.Game("Kana v2", new File("Game.exe"), tmp.newFolder("v2"), "WOLFRPG");
        AgvnSaveOwners.Game red = new AgvnSaveOwners.Game("Red Moon", new File("Red.exe"), tmp.newFolder("red"), "WOLFRPG");
        List<AgvnSaveLocations.Location> places = new ArrayList<>(AgvnSaveLocations.inGameFolder(dir, "WOLFRPG"));
        assertTrue(AgvnSaveReset.shares(twice, places, false));
        assertFalse(AgvnSaveReset.shares(beside, places, true));
        places.add(inProfile("Documents/Kana", true));
        assertTrue(AgvnSaveReset.shares(beside, places, true));
        assertFalse("another Windows", AgvnSaveReset.shares(beside, places, false));
        assertFalse(AgvnSaveReset.shares(red, places, true));
        // an engine the app does not know: the player told the place of one
        places = AgvnSaveSpots.places("game/data", dir, tmp.newFolder("user"));
        assertTrue(AgvnSaveReset.shares(new AgvnSaveOwners.Game("Kana (2)", new File(dir, "Game.exe"), dir, "OTHER"), places, false));
        assertFalse(AgvnSaveReset.shares(new AgvnSaveOwners.Game("Red", new File("Red.exe"), tmp.newFolder("wolf2"), "OTHER"), places, true));
    }
}
