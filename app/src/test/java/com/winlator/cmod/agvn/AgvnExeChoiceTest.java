/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** "Đổi file chạy": what a folder with several .exe files offers, and that its card keeps the choice, and the way back. */
public class AgvnExeChoiceTest {
    private static final AgvnProfileCatalog NONE = AgvnProfileCatalog.EMPTY;
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File game(String folder, String... files) throws Exception {
        File dir = new File(tmp.getRoot(), folder);
        for (String name : files) {
            File f = new File(dir, name);
            f.getParentFile().mkdirs();
            assertTrue(f.createNewFile());
        }
        return dir;
    }

    /** Translated by a patch that brought an exe of its own, with a settings program and what an installer left. */
    private File wolf() throws Exception {
        return game("Wolf", "Config.exe", "Game.exe", "GameVi.exe", "UnityCrashHandler64.exe", "unins000.exe", "Data.wolf",
                "bin/x64/Real.exe", "bin/x64/setup.exe", "tools/Extra.exe");
    }

    @Test
    public void theAppsChoiceComesFirstAndHelpersLast() throws Exception {
        List<String> exes = AgvnExePick.of(NONE, wolf());
        assertEquals(Arrays.asList("Game.exe", "GameVi.exe", "bin/x64/Real.exe", "Config.exe"), exes);
        File named = game("Named", "Start.exe", "Real.exe", "Data.wolf");
        Files.write(new File(named, AgvnProfile.FILE_NAME).toPath(),
                "{\"schemaVersion\":1,\"name\":\"Named\",\"exe\":\"Start.exe\"}".getBytes(StandardCharsets.UTF_8));
        assertEquals("its profile says which", Arrays.asList("Start.exe", "Real.exe"), AgvnExePick.of(NONE, named));
    }

    @Test
    public void nothingToChooseMeansNoButton() throws Exception {
        assertEquals(1, AgvnExePick.of(NONE, game("One", "Game.exe", "UnityPlayer.dll", "UnityCrashHandler64.exe")).size());
        File unreal = game("Unreal", "Clean.exe", "Extra.exe", "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        assertEquals("its Shipping exe starts whatever is asked", 1, AgvnExePick.of(NONE, unreal).size());
        assertTrue("a copy for phones, without its exe", AgvnExePick.of(NONE, game("Phone", "RPG_RT.ldb", "bin/a.exe", "bin/b.exe")).isEmpty());
        assertTrue("each game of a collection has a card", AgvnExePick.of(NONE, game("Two", "one.exe", "two.exe", "x.dll")).isEmpty());
        assertTrue("Download is no game's folder", AgvnExePick.of(NONE, game("Download", "Setup.exe", "Game.exe", "x.dll")).isEmpty());
        assertTrue(AgvnExePick.of(NONE, new File(tmp.getRoot(), "gone")).isEmpty());
    }

    @Test
    public void theFoldersOwnCardStartsWhatWasChosen() throws Exception {
        File dir = wolf();
        AgvnGameImporter.Candidate own = AgvnGameImporter.load(dir, NONE, null, null);
        assertEquals("Game.exe", own.exe);
        assertNull(own.profile.chosen);
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir, NONE, null, "bin/x64/Real.exe");
        assertEquals("bin/x64/Real.exe", c.exe);
        assertEquals("the same game, not one named after the exe", own.profile.name, c.profile.name);
        assertNull(c.variant);
        assertEquals("bin/x64/Real.exe", c.profile.chosen);
        assertFalse("the choice is the card's, not the profile's", c.profile.toJson().contains("chosen"));
        assertTrue(new File(dir, "bin/x64/Real.exe").delete());
        AgvnGameImporter.Candidate gone = AgvnGameImporter.load(dir, NONE, null, "bin/x64/Real.exe");
        assertEquals("gone: the app's choice again", "Game.exe", gone.exe);
        assertNull(gone.profile.chosen);
    }

    /** "Chạy nhẹ" goes by the folder: it would run the folder's game in place of the exe chosen. */
    @Test
    public void theChosenExeRunsOnWindowsAndTheWayBackIsWhole() throws Exception {
        File ace = game("Ace", "Game.exe", "GameVi.exe", "Game.ini", "Game.rgss3a");
        AgvnGameImporter.Candidate own = AgvnGameImporter.load(ace, NONE, null, null), vi = AgvnGameImporter.load(ace, NONE, null, "GameVi.exe");
        AgvnLibraryIndex.Existing light = new AgvnLibraryIndex.Existing(null, "Ace", AgvnHtmlGame.RUNNER_RGSS, "");
        assertEquals(AgvnHtmlGame.RUNNER_RGSS, runs(own, light));
        assertNull("from now on", runs(vi, light));
        assertTrue(AgvnRunMode.keepsWindows(vi.profile, new File(ace, vi.exe), null));

        AgvnLibraryIndex.Existing changed = new AgvnLibraryIndex.Existing(null, "Ace", AgvnHtmlGame.RUNNER_WINE, "");
        changed.chosen = "GameVi.exe";
        assertNull("\"Cập nhật\" keeps it", runs(vi, changed));
        assertEquals("back on the app's choice, as when it was added", AgvnHtmlGame.RUNNER_RGSS, runs(own, changed));
        AgvnLibraryIndex.Existing windows = new AgvnLibraryIndex.Existing(null, "Ace", AgvnHtmlGame.RUNNER_WINE, "");
        assertNull("\"Chạy bằng Windows\", the exe never changed", runs(own, windows));
    }

    private static String runs(AgvnGameImporter.Candidate c, AgvnLibraryIndex.Existing card) {
        AgvnRunMode.Light light = AgvnRunMode.atImport(c.profile, c.engine, c.gameDir, new File(c.gameDir, c.exe), card.runner(c.profile));
        return light != null ? light.runner : null;
    }

    @Test
    public void theCardStaysThatOfItsFolder() {
        String folder = "/storage/emulated/0/AGVN/Wolf";
        AgvnLibraryIndex library = new AgvnLibraryIndex(Collections.emptyList());
        AgvnLibraryIndex.Existing card = new AgvnLibraryIndex.Existing(null, "Wolf", "wine", "");
        card.chosen = "Config.exe";
        library.add(folder, "\"" + folder + "/Config.exe\"", card);
        assertSame(card, library.find(new File(folder), null));
        assertSame("picked by hand too", card, library.find(new File(folder), "Config.exe"));
    }

    @Test
    public void theNextStartDoesNotUndoTheChoice() throws Exception {
        assertFalse("the profile names another exe", AgvnProfileExe.heard("WOLFRPG", "GameVi.exe"));
        assertTrue(AgvnProfileExe.heard("WOLFRPG", ""));
        assertFalse(AgvnProfileExe.heard("UNREAL", ""));
        String importer = AgvnGamePlaceTest.read("AgvnGameImporter");
        assertTrue(importer.contains("keptExtras(container, desktopFile, c.profile.chosen)"));
        assertTrue(importer.contains("shortcut.putExtra(AgvnExeChoice.EXTRA_CHOSEN, p.chosen);"));
        assertTrue("marked beside, it was no longer the folder's card", importer.contains("p.beside && c.variant != null ? \"1\" : null"));
        assertTrue(AgvnExeChoice.same("", null) && AgvnExeChoice.same(null, null) && AgvnExeChoice.same("a.exe", "a.exe"));
        assertFalse(AgvnExeChoice.same("a.exe", null) || AgvnExeChoice.same(null, "a.exe"));
    }
}
