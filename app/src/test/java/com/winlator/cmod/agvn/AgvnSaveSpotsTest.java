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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A game of an engine the app does not know: what it wrote while it was played, and the places the player told. */
public class AgvnSaveSpotsTest {
    private static final long START = 1_790_000_000_000L;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File game, profile;

    @Before
    public void folders() throws Exception {
        game = tmp.newFolder("Toeha");
        profile = tmp.newFolder("user");
    }

    private static void write(File root, String rel, long time) throws Exception {
        File f = new File(root, rel);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), rel.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(time));
    }

    private Set<String> written() {
        AgvnSaveOwners.Game own = new AgvnSaveOwners.Game("Toeha", new File(game, "Toeha.exe"), game, "OTHER");
        AgvnSaveOwners.Game other = new AgvnSaveOwners.Game("Momo", new File("/sdcard/Momo/Momo.exe"), new File("/sdcard/Momo"), "OTHER");
        return new HashSet<>(AgvnSaveSpots.written(game, profile, START, new AgvnSaveOwners(own, Collections.singletonList(other))));
    }

    @Test
    public void onlyWhatItWroteWhileItWasPlayed() throws Exception {
        write(game, "Toeha.exe", START - 5000);
        write(game, "data/bg.pak", START - 5000);
        write(game, "data/SaveData/slot1/a.dat", START + 5000);
        write(game, "user12.sav", START + 5000);
        write(game, "user13.sav", START + 6000);
        write(game, "agvn-profile.json", START + 1);
        write(game, "patched.dll", START + 1);
        write(game, "engine.log", START + 1);
        write(game, "cache/x.bin", START + 1);
        write(profile, "Documents/Studio/Toeha/deep/s.bin", START + 5000);
        write(profile, "Documents/old/s.bin", START - 5000);
        write(profile, "Documents/toeha.cfg", START + 5000);
        write(profile, "Saved Games/Momo/s.bin", START + 5000);
        write(profile, "AppData/Roaming/Any/s.bin", START + 5000);
        assertEquals(new HashSet<>(Arrays.asList("game/data/SaveData", "game/*user#.sav", "profile/Documents/Studio/Toeha",
                "profile/Documents/*toeha.cfg", "profile/AppData/Roaming/Any")), written());
    }

    /** A game that unpacks its files at the first start has not saved a hundred times. */
    @Test
    public void unpackedFilesAreNone() throws Exception {
        for (char c = 'a'; c < 'p'; c++) write(game, "data/" + c + ".png", START + 1);
        assertTrue(written().isEmpty());
        for (int i = 0; i < 40; i++) write(game, "s/file" + i + ".dat", START + 1);
        assertEquals(Collections.singleton("game/s/*file#.dat"), written());
    }

    @Test
    public void whatIsToldIsAPlace() throws Exception {
        write(game, "user12.sav", START);
        write(game, "user.sav", START);
        write(game, "Toeha.exe", START);
        write(game, "saves/a/1.dat", START);
        List<AgvnSaveLocations.Location> places = AgvnSaveSpots.places("game/*user#.sav|game/saves|game/*x+y.dat", game, profile);
        assertEquals(2, places.size());
        AgvnSaveLocations.Location beside = places.get(0), folder = places.get(1);
        assertEquals("game", beside.zipPath);
        assertEquals(Collections.singletonList(new File(game, "user12.sav")), AgvnSaveCopy.files(beside));
        assertTrue("another slot, and one under any capitals", beside.takes("USER7.SAV") && beside.takes("x+y.dat"));
        assertFalse(beside.takes("user.sav") || beside.takes("Toeha.exe") || beside.takes("xxy.dat"));
        assertEquals("game/saves", folder.zipPath);
        assertTrue(folder.sure && beside.sure);
        assertEquals(1, AgvnSaveCopy.files(folder).size());
    }

    /** The extra also comes from a file of another phone: it names nothing outside, and no folder all games share. */
    @Test
    public void nothingButItsOwn() {
        for (String bad : new String[]{"game", "profile", "game/../other", "profile/Documents", "profile/AppData/Roaming", "elsewhere/x", "", "/etc"})
            assertTrue(bad, AgvnSaveSpots.places(bad, game, profile).isEmpty());
        assertTrue(AgvnSaveSpots.places("game/save", null, profile).isEmpty());
        assertEquals(1, AgvnSaveSpots.places("profile/Documents/Toeha", null, profile).size());
    }

    @Test
    public void aFolderPickedByHand() throws Exception {
        assertEquals("game/data/save", AgvnSaveSpots.spot(new File(game, "data/save"), game, profile));
        assertEquals("profile/Documents/Toeha", AgvnSaveSpots.spot(new File(profile, "Documents/Toeha"), game, profile));
        assertNull(AgvnSaveSpots.spot(game, game, profile));
        assertNull(AgvnSaveSpots.spot(profile, game, profile));
        assertNull(AgvnSaveSpots.spot(new File(profile, "Documents"), game, profile));
        assertNull(AgvnSaveSpots.spot(tmp.getRoot(), game, profile));
        write(game, "save/1.dat", START);
        write(game, "bin/x/Toeha.EXE", START);
        assertTrue(AgvnSaveSpots.mayBeSaves(new File(game, "save")));
        assertFalse(AgvnSaveSpots.mayBeSaves(new File(game, "bin")));
    }

    /** "Xóa save" takes all of a folder picked by hand: the data of an engine the app knows is refused. */
    @Test
    public void aFolderOfTheGameItselfIsNotTaken() throws Exception {
        for (String own : new String[]{"www/data/System.json", "Data/System.rvdata2", "game/script.rpyc", "Toeha_Data/resources.assets",
                "Toeha_Data2/globalgamemanagers", "pack/data.xp3", "wolf/Data.wolf"}) {
            write(game, own, START);
            assertFalse(own, AgvnSaveSpots.mayBeSaves(new File(game, own).getParentFile()));
        }
        assertFalse("a folder above it", AgvnSaveSpots.mayBeSaves(new File(game, "www")));
        for (String save : new String[]{"file1.rpgsave", "global.json", "data0.ksd", "1-1-LT1.save", "slot1.png", "system.sav"})
            write(game, "mine/" + save, START);
        assertTrue(AgvnSaveSpots.mayBeSaves(new File(game, "mine")));
    }

    private static List<String> added(List<AgvnSaveLocations.Location> known, List<AgvnSaveLocations.Location> told) {
        List<AgvnSaveLocations.Location> all = new ArrayList<>(known);
        AgvnSaveSpots.add(all, told);
        List<String> paths = new ArrayList<>();
        for (AgvnSaveLocations.Location place : all) paths.add(place.zipPath);
        return paths;
    }

    /** A file in two places would be in a copy twice. The guess by a name like the game's gives way to the player. */
    @Test
    public void noPlaceIsInAnother() {
        List<AgvnSaveLocations.Location> told = AgvnSaveSpots.places("profile/Documents/Toeha/save|game/save", game, profile);
        File like = new File(profile, "Documents/Toeha");
        assertEquals(Arrays.asList("profile/Documents/Toeha/save", "game/save"),
                added(Collections.singletonList(new AgvnSaveLocations.Location(like, "profile/Documents/Toeha", null, false)), told));
        assertEquals(Arrays.asList("game/save", "profile/Documents/Toeha"),
                added(Collections.singletonList(new AgvnSaveLocations.Location(like, "profile/Documents/Toeha", null, true)), told));
        assertEquals(Collections.singletonList("game/save"),
                added(new ArrayList<>(), AgvnSaveSpots.places("game/save/a|game/save|game/save/b", game, profile)));
        assertEquals("the same start is no folder in it", 2,
                added(new ArrayList<>(), AgvnSaveSpots.places("game/save|game/save2", game, profile)).size());
    }

    /** It goes along with the settings of the player: into an updated game, a kept settings file, a library's copy. */
    @Test
    public void thePlayersWordStays() {
        assertTrue(AgvnReimport.PLAYER.contains(AgvnSaveSpots.EXTRA));
        assertFalse(AgvnWholeGame.PHONE.contains(AgvnSaveSpots.EXTRA));
    }
}
