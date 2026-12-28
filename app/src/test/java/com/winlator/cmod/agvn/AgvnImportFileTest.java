/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

/** An exe picked by hand (the file manager, "Chọn thư mục khác") is the game "Thêm game" lists. */
public class AgvnImportFileTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File game(String folder, String... files) throws IOException {
        File dir = new File(tmp.getRoot(), folder);
        for (String name : files) {
            File f = new File(dir, name);
            f.getParentFile().mkdirs();
            assertTrue(f.createNewFile());
        }
        return dir;
    }

    /** The game {@code exe}, picked by hand, becomes. */
    private static AgvnGameImporter.Candidate picked(File exe) throws AgvnProfileException {
        File dir = AgvnImportEntry.folderOf(exe);
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(dir);
        String variant = AgvnImportEntry.variantOf(dir, AgvnProfileSettings.relative(dir, exe), GameExeResolver.resolveExe(dir, engine),
                engine, false, GameExeResolver.gameExes(dir, engine).size());
        return AgvnGameImporter.load(dir, AgvnProfileCatalog.EMPTY, variant);
    }

    private static void sameAsListed(File dir, String exe) throws AgvnProfileException {
        AgvnGameImporter.Candidate listed = AgvnGameImporter.load(dir), byHand = picked(new File(dir, exe));
        assertEquals(listed.gameDir, byHand.gameDir);
        assertEquals(listed.exe, byHand.exe);
        assertEquals(listed.engine, byHand.engine);
        assertEquals(listed.profile.name, byHand.profile.name);
        assertNull(byHand.variant);
    }

    @Test
    public void bothWaysGiveTheSameGame() throws Exception {
        sameAsListed(game("Đường Về 桜", "Game.exe", "UnityPlayer.dll", "Game_Data/globalgamemanagers"), "Game.exe");
        sameAsListed(game("Kiri", "hspy.exe", "hspy.cf", "BootStrap.exe", "data.xp3"), "hspy.exe");
        File unreal = game("My Unreal Game", "Clean.exe", "Engine/x", "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        sameAsListed(unreal, "Clean.exe");
        sameAsListed(unreal, "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        assertEquals("Đường Về 桜", AgvnGameImporter.load(new File(tmp.getRoot(), "Đường Về 桜")).profile.name);
    }

    @Test
    public void anotherExeOfTheFolderIsAGameOfItsOwn() throws Exception {
        File dir = game("Collection", "one.exe", "two.exe", "x.dll");
        AgvnGameImporter.Candidate two = picked(new File(dir, "two.exe"));
        assertEquals("two.exe", two.exe);
        assertEquals("Collection - two", two.profile.name);
    }

    @Test
    public void anUnrealGameWithoutItsRootIsTheProjectsFolder() throws Exception {
        File loose = game("Download", "Clean/Binaries/Win64/Clean-Win64-Shipping.exe", "Engine/x", "anh.png");
        File exe = new File(loose, "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        assertEquals("Download is no game's folder", new File(loose, "Clean"), AgvnImportEntry.folderOf(exe));
        assertEquals(GameExeResolver.Engine.UNREAL, picked(exe).engine);
        File plain = game("Plain/Win64", "Game.exe");
        assertEquals(plain, AgvnImportEntry.folderOf(new File(plain, "Game.exe")));
    }

    @Test
    public void aGameIsNotCalledAfterAFolderThatSaysNothingOfIt() throws Exception {
        File download = game("Download", "Shinobi_Legend.exe", "x.dll");
        AgvnGameImporter.Candidate loose = picked(new File(download, "Shinobi_Legend.exe"));
        assertEquals("Shinobi Legend", loose.profile.name);
        assertEquals("Shinobi_Legend.exe", loose.exe);
        game("My Game/bin", "Game.exe", "x.dll");
        assertEquals("My Game", picked(new File(tmp.getRoot(), "My Game/bin/Game.exe")).profile.name);
        assertEquals("My Game", AgvnGameImporter.load(new File(tmp.getRoot(), "My Game/bin")).profile.name);
        assertEquals("release", AgvnGameTitle.folderName(new File(tmp.getRoot(), "Games/release")));
    }

    /** Entries the file manager made know their exe alone. */
    @Test
    public void anEntryWithoutItsFolderIsTheGamesOwnOnlyWhenItsExeIsThere() throws Exception {
        File first = game("A/Windows", "Game.exe"), second = game("B/Windows", "Game.exe");
        assertTrue(AgvnGameImporter.sameFolder("", new File(first, "Game.exe"), first));
        assertFalse("another game of the same name was replaced", AgvnGameImporter.sameFolder("", new File(first, "Game.exe"), second));
        assertFalse("an entry an installer made", AgvnGameImporter.sameFolder(null, new File("C:\\Game\\Game.lnk"), second));
    }

    @Test
    public void anEntryMadeTheOldWayIsOfferedItsUpdate() throws Exception {
        File exe = new File(game("Old", "Game.exe", "Setup.msi"), "Game.exe");
        assertTrue(AgvnOldEntry.bare("", exe));
        assertFalse("added by \"Thêm game\"", AgvnOldEntry.bare(exe.getParent(), exe));
        assertFalse("its game is gone", AgvnOldEntry.bare("", new File(exe.getParentFile(), "Gone.exe")));
        assertFalse(AgvnOldEntry.bare("", new File(exe.getParentFile(), "Setup.msi")));
    }
}
