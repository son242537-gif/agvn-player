/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static com.winlator.cmod.agvn.AgvnRenpyPhone.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.R;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Collections;
import java.util.List;

/** "Tự động sao lưu": a game is played and quit, its saves are copied if they changed, and an older copy comes back. */
public class AgvnSaveKeeperTest {
    private static final long ROOM = 10L << 30, THEN = 1_700_000_000_000L;
    private static final String KEY = "Software\\Studio\\Kana";
    /** A save of each engine: in its game's folder, or in the Windows user folder. */
    private static final String[][] IN_GAME = {{"RENPY", "game/saves/1-1-LT1.save"}, {"RPGMAKER_MV", "www/save/file1.rpgsave"},
            {"RPGMAKER", "Save1.rvdata2"}, {"RPGMAKER", "Save01.lsd"}, {"WOLFRPG", "Save/SaveData01.sav"}, {"SRPG_STUDIO", "Save/save01.sav"},
            {"KIRIKIRI", "savedata/data0.ksd"}, {"SIGLUS", "savedata/0000.sav"}, {"NSCRIPTER", "save1.dat"}};
    private static final String[] IN_PROFILE = {"AppData/LocalLow/Studio/Kana", "AppData/Roaming/Godot/app_userdata/Kana",
            "AppData/Local/Kana/Saved/SaveGames", "Documents/My Games/Kana"};

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, userReg, copies;
    private int made;
    private long clock = THEN;

    @Before
    public void aWindowsUserFolderAndTheGamesCopies() throws Exception {
        profile = tmp.newFolder("xuser");
        userReg = new File(tmp.getRoot(), "user.reg");
        copies = tmp.newFolder("Kana");
    }

    private AgvnSaveSet set(List<AgvnSaveLocations.Location> places, String prefsKey) throws IOException {
        return new AgvnSaveSet("Kana", places, profile, null, userReg, prefsKey);
    }

    /** The game saves, some time after it did before. */
    private void saves(File save, String text) throws Exception {
        write(save, text);
        assertTrue(save.setLastModified(clock += 600_000));
    }

    private File zip() {
        return new File(copies, "Kana_tu-dong_20261229-" + (100000 + made++) + ".zip");
    }

    /** What the library does once the game is over; returns how many copies there are then. */
    private int over(List<AgvnSaveLocations.Location> places, String prefsKey) throws Exception {
        assertTrue(AgvnSaveKeeper.keep(set(places, prefsKey), AgvnSaveBackups.list(copies), ROOM, this::zip, () -> set(places, prefsKey)));
        return AgvnSaveBackups.list(copies).size();
    }

    private void playedAndTakenBack(String engine, List<AgvnSaveLocations.Location> places, File save) throws Exception {
        for (File old : copies.listFiles()) assertTrue(old.delete());
        assertEquals(engine + ": nothing saved yet", 0, over(places, null));
        saves(save, "10%");
        assertEquals(engine, 1, over(places, null));
        File first = copies.listFiles()[0];
        assertEquals(engine + ": played, not saved", 1, over(places, null));
        saves(save, "10%");
        assertEquals(engine + ": written again as it was", 1, over(places, null));
        saves(save, "60%");
        assertEquals(engine, 2, over(places, null));
        saves(save, "lost");

        AgvnSavePutBack game = new AgvnSavePutBack("Kana", places, new AgvnSaveOwners(
                new AgvnSaveOwners.Game("Kana", new File("Game.exe"), null, engine), Collections.emptyList()), profile, userReg, null);
        assertEquals(engine, 1, game.restore(first, new File(copies, "Kana_truoc-khi-khoi-phuc_20261229-200000.zip")));
        assertEquals(engine, "10%", read(save));
        assertEquals(engine + ": the saves it replaced are a copy too", 3, over(places, null));
    }

    @Test
    public void theSavesOfEveryEngineAreCopiedAndAnOlderCopyComesBack() throws Exception {
        for (int i = 0; i < IN_GAME.length; i++) {
            File game = tmp.newFolder("game" + i);
            if (IN_GAME[i][1].startsWith("www/")) assertTrue(new File(game, "www").mkdirs());
            playedAndTakenBack(IN_GAME[i][0], AgvnSaveLocations.inGameFolder(game, IN_GAME[i][0]), new File(game, IN_GAME[i][1]));
        }
        for (String rel : IN_PROFILE) playedAndTakenBack(rel, Collections.singletonList(
                new AgvnSaveLocations.Location(new File(profile, rel), "profile/" + rel, null)), new File(profile, rel + "/1.sav"));
        AgvnRenpyPhone seven = new AgvnRenpyPhone(tmp.getRoot(), profile, copies, "seven", "lib/py2-windows-i686", true);
        playedAndTakenBack("RENPY", seven.places(), seven.seven("1-1-LT1.save"));
    }

    @Test
    public void whatAUnityGameKeepsInTheRegistryIsCopiedToo() throws Exception {
        String head = "WINE REGISTRY Version 2\n\n[Software\\\\Studio\\\\Kana] 1700000000\n#time=1da1747c66d0000\n";
        write(userReg, head + "\"Screenmanager Resolution Width_h1\"=dword:00000356\n");
        assertEquals("started, never saved", 0, over(Collections.emptyList(), KEY));
        write(userReg, head + "\"gold_h1\"=dword:00000001\n");
        assertEquals(1, over(Collections.emptyList(), KEY));
        write(userReg, head + "\"Screenmanager Resolution Width_h1\"=dword:00000500\n\"gold_h1\"=dword:00000001\n");
        assertEquals("another screen size is no save", 1, over(Collections.emptyList(), KEY));
        write(userReg, head + "\"gold_h1\"=dword:00000063\n");
        assertEquals(2, over(Collections.emptyList(), KEY));
    }

    /** Unity counts its starts in a folder among the saves: played without saving, the copies of the real saves were pushed out. */
    @Test
    public void whatUnityCountsAtEveryStartIsNoSave() throws Exception {
        String rel = IN_PROFILE[0];
        List<AgvnSaveLocations.Location> places = Collections.singletonList(
                new AgvnSaveLocations.Location(new File(profile, rel), "profile/" + rel, null));
        File counted = new File(profile, rel + "/Unity/1f2e/Analytics/values");
        saves(counted, "start 0");
        assertEquals("nothing saved yet", 0, over(places, null));
        saves(new File(profile, rel + "/1.sav"), "10%");
        for (int i = 1; i < 5; i++) {
            saves(counted, "start " + i);
            assertEquals("start " + i, 1, over(places, null));
        }
        saves(new File(profile, rel + "/Analytics/1.sav"), "a folder the game calls so");
        assertEquals(2, over(places, null));
    }

    /** The app does not know the place of every game's saves and then takes all a player's folders: 125 MB of 260 were these. */
    @Test
    public void whatUnityDownloadedForAGameIsInNoCopy() throws Exception {
        String kept = "AppData/LocalLow/Unity/Studio_Kana/lobby/50ca85c175d028d8b1b025961a30ee8b";
        saves(new File(profile, kept + "/__data"), "a part of the game");
        saves(new File(profile, "AppData/LocalLow/Studio/Kana/50ca85c175d028d8b1b025961a30ee8b/1.sav"), "a slot called so");
        assertEquals(Collections.singletonList("1.sav"), AgvnSaveCopy.files(new AgvnSaveLocations.Location(
                new File(profile, "AppData/LocalLow"), "profile/AppData/LocalLow", null)).stream().map(File::getName)
                .collect(java.util.stream.Collectors.toList()));
    }

    /** A backup of the app as it was: "Sao lưu ngay", the one made as a game closed, both without times of their own. */
    @Test
    public void whatAnOldBackupHasIsNotCopiedAgain() throws Exception {
        String rel = IN_PROFILE[0];
        List<AgvnSaveLocations.Location> places = Collections.singletonList(
                new AgvnSaveLocations.Location(new File(profile, rel), "profile/" + rel, null));
        File save = new File(profile, rel + "/1.sav");
        saves(save, "10%");
        for (String name : new String[]{"auto-latest.zip", "Kana_1700000000000.zip"}) {
            File old = new File(copies, name);
            assertEquals(1, AgvnOldBackup.write(profile, null, old));
            assertTrue(save.setLastModified(clock += 600_000)); // the zip has another time for it
            assertEquals(name, 1, over(places, null));
            assertTrue(old.delete());
        }
        assertEquals(1, over(places, null));
    }

    @Test
    public void theThreeNewestOfItsOwnStay() throws Exception {
        File save = new File(profile, "Documents/Kana/1.sav");
        List<AgvnSaveLocations.Location> places = Collections.singletonList(
                new AgvnSaveLocations.Location(save.getParentFile(), "profile/Documents/Kana", null));
        String[] others = {"auto-latest.zip", "Kana_1700000000000.zip", "Kana_save_20261201-000000.zip",
                "Kana_truoc-khi-nhap_20261201-000000.zip", "mine.zip"};
        for (String name : others) write(new File(copies, name), "");
        File cut = new File(copies, "Kana_tu-dong_20261201-000000.zip" + AgvnSaveCopy.PART);
        write(cut, "the phone went off");
        for (int i = 0; i < 5; i++) {
            saves(save, i + "0%");
            over(places, null);
            for (File f : copies.listFiles()) assertTrue(f.setLastModified(f.lastModified() - 3_600_000));
        }
        assertFalse(cut.exists());
        for (String name : others) assertTrue(name, new File(copies, name).isFile());
        assertEquals(others.length + 3, copies.list().length);
        AgvnSavePutBack game = new AgvnSavePutBack("Kana", places, null, profile, userReg, null);
        game.restore(new File(copies, "Kana_tu-dong_20261229-100002.zip"), new File(tmp.getRoot(), "kept.zip")); // the oldest left
        assertEquals("20%", read(save));

        // of large saves fewer stay, but always the newest
        for (File f : copies.listFiles()) if (f.getName().contains("tu-dong")) try (RandomAccessFile large = new RandomAccessFile(f, "rw")) {
            large.setLength(150L << 20);
        }
        AgvnSaveBackups.prune(copies);
        assertEquals(others.length + 1, copies.list().length);
    }

    @Test
    public void aCopyTheSavesChangedUnderIsNone() throws Exception {
        File game = tmp.newFolder("wolf"), save = new File(game, "Save/SaveData01.sav");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(game, "WOLFRPG");
        write(save, "10%");
        assertFalse(AgvnSaveKeeper.keep(set(places, null), Collections.emptyList(), ROOM, this::zip, () -> {
            write(save, "the game goes on");
            return set(places, null);
        }));
        assertEquals("no copy, and another time", 0, copies.list().length);
        assertThrows(IOException.class, () -> AgvnSaveKeeper.keep(set(places, null), Collections.emptyList(), ROOM,
                () -> new File(copies, "no such folder/a.zip"), () -> set(places, null)));
        assertThrows(IOException.class, () -> AgvnSaveKeeper.keep(set(places, null), Collections.emptyList(), ROOM, this::zip, () -> {
            throw new IOException("the card with the game was taken out");
        }));
        assertEquals("what is not known to be whole does not stay", 0, copies.list().length);
        assertEquals(1, over(places, null));
    }

    @Test
    public void whatIsNotCopiedByItselfIsSaid() throws Exception {
        File game = tmp.newFolder("wolf"), save = new File(game, "Save/SaveData01.sav");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(game, "WOLFRPG");
        write(save, "10%");
        assertEquals(0, AgvnSaveKeeper.hindrance(set(places, null), ROOM));
        assertEquals(R.string.agvn_nc_luu_auto_unknown, AgvnSaveKeeper.hindrance(set(Collections.emptyList(), null), ROOM));
        assertEquals("a registry key is a place", 0, AgvnSaveKeeper.hindrance(set(Collections.emptyList(), KEY), ROOM));
        assertEquals(R.string.agvn_nc_luu_auto_full, AgvnSaveKeeper.hindrance(set(places, null), AgvnSaveKeeper.FREE));
        assertFalse("another time", AgvnSaveKeeper.keep(set(places, null), Collections.emptyList(), 0, this::zip, () -> set(places, null)));
        try (RandomAccessFile large = new RandomAccessFile(save, "rw")) {
            large.setLength(AgvnSaveKeeper.LARGEST + 1);
        }
        assertEquals(R.string.agvn_nc_luu_auto_large, AgvnSaveKeeper.hindrance(set(places, null), ROOM));
        assertEquals("not looked at again before it is played again", 0, over(places, null));
    }
}
