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
import java.util.List;
import java.util.TreeSet;

/** What a copy of a game's saves has: all of them, wherever the game keeps them, and nothing that is none. */
public class AgvnSaveSetTest {
    private static final String KEY = "Software\\Studio\\Kana";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, game, saves, userReg;

    @Before
    public void folders() throws Exception {
        profile = tmp.newFolder("xuser");
        game = tmp.newFolder("Toeha");
        saves = tmp.newFolder("Saves");
        userReg = new File(tmp.getRoot(), "user.reg");
    }

    private static void put(File root, String... files) throws Exception {
        for (String rel : files) {
            File f = new File(root, rel);
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), rel.getBytes(StandardCharsets.UTF_8));
        }
    }

    private void prefs(String... values) throws Exception {
        String reg = "WINE REGISTRY Version 2\n\n[Software\\\\Studio\\\\Kana] 1700000000\n#time=1da1747c66d0000\n" + String.join("\n", values) + "\n";
        Files.write(userReg.toPath(), reg.getBytes(StandardCharsets.UTF_8));
    }

    /** A Unity game of another studio lives in the same Windows user folder. */
    private AgvnSaveSet of(List<AgvnSaveLocations.Location> places, String prefsKey) throws Exception {
        AgvnSaveOwners.Game other = new AgvnSaveOwners.Game("Momo", new File("/sdcard/Momo/Momo.exe"), new File("/sdcard/Momo"), "");
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("Toeha", new File(game, "Game.exe"), game, ""),
                Collections.singletonList(other));
        return new AgvnSaveSet("Toeha", places, profile, () -> owners, userReg, prefsKey);
    }

    private File zip(AgvnSaveSet set) throws Exception {
        File zip = new File(saves, "Toeha_save_20261229-150000.zip");
        assertTrue(set.write(zip) > 0);
        return zip;
    }

    private static List<String> names(File zip) throws Exception {
        List<String> names = new ArrayList<>(new TreeSet<>(AgvnSaveTransfer.names(AgvnSaveTransfer.file(zip))));
        assertTrue(names.remove(AgvnSaveTransfer.MARKER));
        return names;
    }

    /** "Sao lưu ngay" had none of these: it said "done" of a copy of the Windows user folder. */
    @Test
    public void savesInTheGamesOwnFolderAreInIt() throws Exception {
        put(game, "Save/SaveData01.sav", "Save/System.sav", "Data/BasicData/x.dat");
        put(profile, "Documents/Odd/save.dat");
        AgvnSaveSet set = of(AgvnSaveLocations.inGameFolder(game, "WOLFRPG"), null);
        assertTrue(set.known);
        File zip = zip(set);
        assertEquals(Arrays.asList("game/Save/SaveData01.sav", "game/Save/System.sav"), names(zip));
        assertEquals("Toeha", AgvnSaveTransfer.exportedGame(AgvnSaveTransfer.file(zip)));

        Files.delete(new File(game, "Save/SaveData01.sav").toPath());
        AgvnSavePutBack back = new AgvnSavePutBack("Toeha", AgvnSaveLocations.inGameFolder(game, "WOLFRPG"), null, profile, userReg, null);
        assertEquals(2, back.restore(zip, new File(saves, "Toeha_truoc-khi-khoi-phuc_20261229-150001.zip")));
        assertTrue(new File(game, "Save/SaveData01.sav").isFile());
    }

    @Test
    public void whatAUnityGameKeepsInTheRegistryIsInItToo() throws Exception {
        String rel = "AppData/LocalLow/Studio/Kana";
        List<AgvnSaveLocations.Location> places = Collections.singletonList(
                new AgvnSaveLocations.Location(new File(profile, rel), "profile/" + rel, null));
        put(profile, rel + "/Player.log", rel + "/Cache/big.bin");
        prefs("\"Screenmanager Resolution Width_h182942802\"=dword:00000356", "\"unity.player_session_count_h922449978\"=hex:31,00");
        assertTrue("started, never saved", of(places, KEY).isEmpty());
        assertEquals(0, of(places, KEY).write(new File(saves, "a.zip")));
        assertFalse(new File(saves, "a.zip").exists());

        prefs("\"Screenmanager Resolution Width_h182942802\"=dword:00000356", "\"gold_h1\"=dword:00000001");
        assertFalse(of(places, KEY).isEmpty());
        assertEquals(Arrays.asList("profile/" + rel + "/Player.log", AgvnSaveTransfer.PREFS), names(zip(of(places, KEY))));
    }

    /** It was the whole Windows user folder: 375 MB for a game that had saved nothing. */
    @Test
    public void ofAGameWhosePlaceIsNotKnownOnlyWhatItMayHaveWritten() throws Exception {
        put(profile, "Desktop/Toeha.desktop", "AppData/Roaming/Microsoft/Windows/Templates/a.txt", "AppData/Local/Temp/b.tmp",
                "AppData/LocalLow/Unity/Caches/bundle.bin", "AppData/Local/Momo/User Data/Local State", "Documents/Momo/save1.dat",
                "AppData/Local/D3DSCache/c.bin", "game/save/left by an old restore.sav", "AppData/Local/crash.dmp",
                "AppData/Roaming/FLT/account.ini");
        assertTrue("others', caches, Windows' own", of(Collections.emptyList(), null).isEmpty());
        assertFalse(of(Collections.emptyList(), null).anyIn(tmp.getRoot()));

        put(profile, "Documents/Odd/save.dat", ".prefs/studio/progress", "Documents/Odd/GPUCache/x");
        AgvnSaveSet set = of(Collections.emptyList(), null);
        assertFalse(set.known);
        assertTrue(set.anyIn(tmp.getRoot()));
        assertEquals("and the name a Steam game saves under", Arrays.asList("profile/.prefs/studio/progress",
                "profile/AppData/Roaming/FLT/account.ini", "profile/Documents/Odd/save.dat"), names(zip(set)));
        assertEquals("Documents/Odd/save.dat".length() + ".prefs/studio/progress".length(), set.size());

        // a folder only called much like the game may be the wrong one: the player's own copy misses nothing
        AgvnSaveSet like = of(Collections.singletonList(new AgvnSaveLocations.Location(new File(profile, "Documents/Odd"),
                "profile/Documents/Odd", null, false)), null);
        assertFalse(like.known);
        assertEquals(set.size(), like.size());
        assertEquals(names(zip(set)), names(zip(like)));
    }

    /** A web game, or one on "Chạy nhẹ" whose place is not known: it wrote nothing for Windows. */
    @Test
    public void aGameThatDoesNotRunWithWindowsHasNothingThere() throws Exception {
        put(profile, "Documents/Odd/save.dat");
        assertTrue(new AgvnSaveSet("Web", Collections.emptyList(), profile, null, userReg, null).isEmpty());
    }

    @Test
    public void onlySavesOfTheEnvironmentAreGoneWithIt() throws Exception {
        put(game, "Save/SaveData01.sav");
        AgvnSaveSet set = of(AgvnSaveLocations.inGameFolder(game, "WOLFRPG"), null);
        assertFalse(set.isEmpty());
        assertFalse(set.anyIn(profile));
        assertTrue(set.anyIn(game));
    }

    /** There was no end to them: one more with each import, restore and change of Wine. */
    @Test
    public void ofTheSavesKeptTheNewestStayAndThoseOfTheLastWeek() throws Exception {
        long day = 24 * 3_600_000L, now = System.currentTimeMillis();
        List<String> stay = new ArrayList<>();
        for (int age = 1; age <= 12; age++) { // the newest is a day old, the oldest twelve days
            File kept = new File(saves, "Toeha_truoc-khi-nhap_202612" + (30 - age) + "-120000.zip");
            put(saves, kept.getName());
            assertTrue(kept.setLastModified(now - age * day + 60_000));
            if (age <= 7) stay.add(kept.getName());
        }
        for (String kind : new String[]{"save", "truoc-khi-xoa"}) { // the player's own never go, nor saves the player deleted
            File own = new File(saves, "Toeha_" + kind + "_20250101-120000.zip");
            put(saves, own.getName());
            assertTrue(own.setLastModified(now - 400 * day));
            stay.add(own.getName());
        }
        AgvnSaveBackups.tidy(saves);
        assertEquals(new TreeSet<>(stay), new TreeSet<>(Arrays.asList(saves.list())));

        for (File f : saves.listFiles()) assertTrue(f.setLastModified(now - 300 * day - (f.getName().contains("nhap") ? f.getName().hashCode() % 1000 : 0)));
        AgvnSaveBackups.tidy(saves);
        assertEquals("a year later: five of them and the player's two", 7, saves.list().length);
        assertNull(new File(tmp.getRoot(), "none").listFiles());
        AgvnSaveBackups.tidy(new File(tmp.getRoot(), "none"));
    }

    @Test
    public void everyCopyIsMadeThisWay() throws Exception {
        for (String file : new String[]{"GameDetailFragment.java", "ui/shortcut/ShortcutEditorV2.kt"}) // one screen for the saves
            assertTrue(file, source(file).contains("GameSavesComposeDialog.show("));
        assertTrue(source("ui/library/GameSavesComposeDialog.kt").contains("AgvnGameSaves(shortcut, "));
        assertTrue(source("ui/library/AgvnGameSaves.kt").contains("AgvnSaveDialogs.backUp(activity, shortcut, done)"));
        assertTrue(source("agvn/AgvnSaveDialogs.java").contains("AgvnSaveSet saves = AgvnSaveSet.of(shortcut);"));
        assertTrue(source("agvn/AgvnRemoveEnvironment.java").contains("AgvnSaveSet.of(s).write("));
    }

    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
