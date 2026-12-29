/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

/** A new version of a game in the library shares the old one's container and gets the saves of its folder. */
public class AgvnGameVersionsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File write(String path, String text) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private List<AgvnSaveLocations.Location> places(String folder, String engine) {
        return AgvnSaveLocations.inGameFolder(new File(tmp.getRoot(), folder), engine);
    }

    @Test
    public void theTitleWithoutItsVersion() {
        assertEquals("thornsin viet", AgvnGameVersions.key("Thornsin v0.7.5 Viet"));
        assertEquals("thornsin viet", AgvnGameVersions.key("Thornsin v0.7.6 Viet"));
        assertEquals("the too cute girl next door vi",
                AgvnGameVersions.key("The Too Cute Girl Next Door v1.044 VI"));
        assertEquals("duong ve", AgvnGameVersions.key("Đường Về 1.2"));
        // a sequel's number is not a version
        assertEquals("zombie retreat 2", AgvnGameVersions.key("Zombie Retreat 2"));
    }

    @Test
    public void sameGameAnotherVersion() {
        // Thorn Sin, 08/10/2026: AGVN's new release in a new folder; Unity keys saves on company and product
        String[] thorn = {"Studio", "ThornSin"};
        assertTrue(AgvnGameVersions.sameGame("Thornsin v0.7.6 Viet", "ThornSin.exe", thorn,
                "Thorn Sin", "thornsin.exe", new String[]{"studio", "thornsin"}));
        assertFalse(AgvnGameVersions.sameGame("Thornsin v0.7.6 Viet", "ThornSin.exe", thorn,
                "Thornsin v0.7.5 Viet", "ThornSin.exe", new String[]{"Studio", "OtherGame"}));
        // no app.info: the title without versions, and the same exe
        assertTrue(AgvnGameVersions.sameGame("Rina v1.2", "Game.exe", null, "Rina v1.1", "game.exe", null));
        assertFalse(AgvnGameVersions.sameGame("Rina v1.2", "Game.exe", null, "Other Game v1.1", "Game.exe", null));
        assertFalse(AgvnGameVersions.sameGame("Zombie Retreat 2", "Game.exe", null,
                "Zombie Retreat", "Game.exe", null));
        assertFalse(AgvnGameVersions.sameGame("Rina v1.2", "Rina.exe", null, "Rina v1.1", "Game.exe", null));
    }

    /**
     * Every game unpacked into a folder "game" was called "Game": each counted as a version of the others, whose saves it
     * got. Now it has the name above; an entry from before keeps its own, and is still found by a new version.
     */
    @Test
    public void anEntryCalledGameIsKnownByTheFolderAbove() {
        File first = new File("AGVN/Rina v1.1/game"), second = new File("AGVN/Other/game");
        assertEquals("Rina v1.1", AgvnGameVersions.title("Game", first));
        assertEquals("Other", AgvnGameVersions.title("Game (2)", second));
        assertTrue(AgvnGameVersions.sameGame("Rina v1.2", "Game.exe", null, AgvnGameVersions.title("Game", first), "Game.exe", null));
        assertFalse(AgvnGameVersions.sameGame("Rina v1.2", "Game.exe", null, AgvnGameVersions.title("Game (2)", second), "Game.exe", null));
        assertEquals("the player's own name", "Rina", AgvnGameVersions.title("Rina", second));
        assertEquals("Game", AgvnGameVersions.title("Game", new File("Download/game")));
        assertEquals("Game", AgvnGameVersions.title("Game", null));
    }

    @Test
    public void savesOfTheOldFolderGoToTheNewOne() throws Exception {
        write("old/www/save/file1.rpgsave", "a");
        write("old/www/save/global.rpgsave", "g");
        new File(tmp.getRoot(), "new/www").mkdirs();
        List<AgvnSaveLocations.Location> from = places("old", "RPGMAKER_MV"), to = places("new", "RPGMAKER_MV");
        assertEquals(1, AgvnGameVersions.copyFolderSaves(from, to));
        assertTrue(new File(tmp.getRoot(), "new/www/save/file1.rpgsave").isFile());
        assertTrue(new File(tmp.getRoot(), "new/www/save/global.rpgsave").isFile());
    }

    @Test
    public void aSaveOfTheNewVersionIsNeverOverwritten() throws Exception {
        write("old/game/saves/1-1-LT1.save", "old");
        File kept = write("new/game/saves/1-1-LT1.save", "new");
        List<AgvnSaveLocations.Location> from = places("old", "RENPY"), to = places("new", "RENPY");
        assertEquals(0, AgvnGameVersions.copyFolderSaves(from, to));
        assertEquals("new", new String(Files.readAllBytes(kept.toPath()), StandardCharsets.UTF_8));
    }

    /** "Both use the same saves" was said of all four: a player then deletes the old version, and his saves with it. */
    @Test
    public void whatBecameOfTheOldSavesIsSaidAsItIs() throws Exception {
        List<AgvnSaveLocations.Location> from = places("old", "RPGMAKER_MV"), to = places("new", "RPGMAKER_MV");
        assertEquals("never played", AgvnGameVersions.Saves.NONE, AgvnGameVersions.saves(from, to, 0));
        write("old/save/file1.rpgsave", "a");
        assertEquals(AgvnGameVersions.Saves.COPIED, AgvnGameVersions.saves(from, to, AgvnGameVersions.copyFolderSaves(from, to)));

        write("own/save/config.rpgsave", "in the archive"); // the new version came with one
        List<AgvnSaveLocations.Location> own = places("own", "RPGMAKER_MV");
        assertEquals(AgvnGameVersions.Saves.LEFT, AgvnGameVersions.saves(from, own, AgvnGameVersions.copyFolderSaves(from, own)));
        assertEquals("kept elsewhere", AgvnGameVersions.Saves.LEFT, AgvnGameVersions.saves(from, places("new", "UNITY"), 0));

        write("c/LocalLow/a/b/save.dat", "in the container");
        AgvnSaveLocations.Location both = new AgvnSaveLocations.Location(new File(tmp.getRoot(), "c/LocalLow/a/b"),
                "profile/AppData/LocalLow/a/b", null);
        assertEquals(AgvnGameVersions.Saves.SHARED, AgvnGameVersions.saves(Collections.singletonList(both),
                Collections.singletonList(both), 0));
    }

    @Test
    public void savesThatCannotAllBeCopiedAreSaid() throws Exception {
        write("old/www/save/file1.rpgsave", "a");
        File last = write("old/www/save/file2.rpgsave", "b");
        assertTrue(last.setLastModified(1_700_000_000_000L));
        File blocked = new File(tmp.getRoot(), "new/www/save/file2.rpgsave"); // a folder where the last save goes
        assertTrue(blocked.mkdirs());
        List<AgvnSaveLocations.Location> from = places("old", "RPGMAKER_MV"), to = places("new", "RPGMAKER_MV");
        try {
            AgvnGameVersions.copyFolderSaves(from, to);
            org.junit.Assert.fail("file2 was not copied");
        } catch (java.io.IOException expected) {
            // a part of the saves would pass for the new version's own, and the rest would never come
            assertFalse(new File(tmp.getRoot(), "new/www/save/file1.rpgsave").exists());
        }
        assertTrue(blocked.delete());
        assertEquals(1, AgvnGameVersions.copyFolderSaves(from, to));
        assertEquals(1_700_000_000_000L, blocked.lastModified()); // the newest save is still the newest
    }

    @Test
    public void onlyTheSaveFilesOfAGameFolder() throws Exception {
        // RPG Maker XP/VX/Ace keep Save*.rvdata2 next to the game's own files
        write("old/Save01.rvdata2", "s");
        write("old/Game.ini", "game file");
        new File(tmp.getRoot(), "new").mkdirs();
        List<AgvnSaveLocations.Location> from = places("old", "RPGMAKER"), to = places("new", "RPGMAKER");
        assertEquals(1, AgvnGameVersions.copyFolderSaves(from, to));
        assertTrue(new File(tmp.getRoot(), "new/Save01.rvdata2").isFile());
        assertFalse(new File(tmp.getRoot(), "new/Game.ini").exists());
        // profile places are the container's, shared already: never copied
        AgvnSaveLocations.Location profile = new AgvnSaveLocations.Location(
                new File(tmp.getRoot(), "old"), "profile/AppData/LocalLow/a/b", null);
        assertEquals(0, AgvnGameVersions.copyFolderSaves(Collections.singletonList(profile), to));
    }

    @Test
    public void twoEntriesOfOneGameKeepTheirOwnSettingsUntilAsked() {
        // Toeha (vivo V2352A, 0.1.97, 20/11/2026): "Toeha" and "Toeha Player", one Unity game in two folders; five fixes
        // went to the first entry while the player opened the second
        String[] unity = {"I'm moralist", "toeha"};
        org.junit.Assert.assertTrue(AgvnGameVersions.sameGame("Toeha Player", "toeha.exe", unity, "Toeha", "TOEHA.exe", unity));
        org.junit.Assert.assertFalse(AgvnGameVersions.sameGame("Toeha Player", "toeha.exe", unity, "Other", "toeha.exe",
                new String[]{"Someone", "else"}));
        java.util.Map<String, String> fixed = new java.util.LinkedHashMap<>();
        fixed.put("dxwrapperConfig", "version=1.10.3");
        fixed.put("graphicsDriverConfig", "version=System");
        java.util.Map<String, String> first = new java.util.LinkedHashMap<>();
        first.put("dxwrapperConfig", "version=2.3.1");
        org.junit.Assert.assertTrue(AgvnGameTwin.differ(fixed, first));
        org.junit.Assert.assertFalse("nothing to offer", AgvnGameTwin.differ(fixed, new java.util.LinkedHashMap<>(fixed)));
    }

    @Test
    public void theOtherEntrysSettingsAreOfferedOnlyWhereTheyCanHelp() {
        // an entry on "Chạy nhẹ" has the import's Wine settings, never run: no twin (audit of 20/11/2026)
        assertTrue(AgvnGameTwin.runsOnWine(""));
        assertTrue(AgvnGameTwin.runsOnWine(AgvnHtmlGame.RUNNER_WINE));
        assertFalse(AgvnGameTwin.runsOnWine(AgvnHtmlGame.RUNNER_HTML));
        assertFalse(AgvnGameTwin.runsOnWine(AgvnHtmlGame.RUNNER_RENPY));
        // a missing Steam or a broken file is nothing settings fix
        assertFalse(AgvnFixes.changesSettings(Collections.singletonList("send-logs")));
        assertFalse(AgvnFixes.changesSettings(java.util.Arrays.asList("power-save-settings", "app-settings", "send-logs")));
        assertTrue(AgvnFixes.changesSettings(java.util.Arrays.asList("dxvk-other", "send-logs")));
        // an Unreal game's texture pool follows its Đồ họa step: no difference by itself, and an entry whose good
        // settings were kept before the pool was is still one that ran well
        java.util.Map<String, String> good = new java.util.LinkedHashMap<>();
        good.put("dxwrapperConfig", "version=1.10.3");
        java.util.Map<String, String> now = new java.util.LinkedHashMap<>(good);
        now.put(AgvnGameImporter.EXTRA_TEXTURE_POOL, "2000");
        assertFalse(AgvnGameTwin.differ(now, good));
        assertTrue(AgvnGameTwin.ranWell(true, good, now));
        assertFalse("never ran well", AgvnGameTwin.ranWell(false, good, now));
        now.put("dxwrapperConfig", "version=2.3.1");
        assertFalse("changed since", AgvnGameTwin.ranWell(true, good, now));
    }

    /** For the saves two versions of a game share on Windows, which nobody is asked about. */
    @Test
    public void surelyTheSameGame() {
        assertTrue(AgvnGameVersions.surelySame("Rina v1.2", "Game.exe", "Rina v1.1", "game.exe"));
        assertFalse(AgvnGameVersions.surelySame("Rina v1.2", "Game.exe", "Other v1.1", "Game.exe"));
        assertFalse(AgvnGameVersions.surelySame("Rina v1.2", "Rina.exe", "Rina v1.1", "Game.exe"));
        for (String any : new String[]{"Game", "Win Unpacked", "Package", "Win Ia32 Unpacked v1.2", "Bin",
                AgvnGameTitle.pretty("nwjs-v0.44.2-win-x64"), AgvnGameTitle.pretty("electron-v25.1.0-win32-x64"), "New Folder (2)"})
            assertFalse("any game's folder: " + any, AgvnGameVersions.surelySame(any, "Game.exe", any, "Game.exe"));
    }
}
