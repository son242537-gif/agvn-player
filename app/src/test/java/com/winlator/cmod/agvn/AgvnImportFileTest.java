/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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
        // the folder most archives have in them: five games in the library were all called "Game"
        assertEquals("Ten Game v1.2", AgvnGameImporter.load(game("AGVN/TEN-GAME-V1.2/game", "Game.exe", "x.dll")).profile.name);
        assertEquals("a Ren'Py game's own game/ is no game", "Rpy", AgvnGameImporter.load(
                game("AGVN/Rpy/game", "Rpy.exe", "renpy/x", "game/script.rpy")).profile.name);
        assertEquals("nothing above it says more", "Game", AgvnGameImporter.load(game("AGVN/game", "Game.exe", "x.dll")).profile.name);
        assertEquals("Game", picked(new File(game("Download/game", "Game.exe", "x.dll"), "Game.exe")).profile.name);
        game("Old Unreal/Binaries/Win32", "OldGame.exe", "x.dll"); // Unreal 3, or a build without its -Shipping.exe
        assertEquals("Old Unreal", picked(new File(tmp.getRoot(), "Old Unreal/Binaries/Win32/OldGame.exe")).profile.name);
    }

    /** The file manager's "Thêm game này" is on a .bat and an .msi too: the folder's own game was added in its place. */
    @Test
    public void aBatOrMsiPickedByHandIsWhatStarts() throws Exception {
        File download = game("Download", "Setup_Kaguya.msi", "Another Game.exe", "third.exe", "x.dll");
        AgvnGameImporter.Candidate msi = picked(new File(download, "Setup_Kaguya.msi"));
        assertEquals("Setup_Kaguya.msi", msi.exe);
        assertEquals("Setup Kaguya", msi.profile.name);

        AgvnGameImporter.Candidate bat = picked(new File(game("Deep", "start.bat", "bin/Game.exe"), "start.bat"));
        assertEquals("no exe beside it: it could not be added at all", "start.bat", bat.exe);
        assertEquals("Deep - start", bat.profile.name);
        assertEquals("its copy names it, so the next start does not go back to the folder's exe", "start.bat",
                AgvnProfile.parse(bat.profile.toJson()).exe);

        File unreal = game("UE", "UE.exe", "start.bat", "Engine/x", "UE/Binaries/Win64/UE-Win64-Shipping.exe");
        assertEquals("start.bat", picked(new File(unreal, "start.bat")).exe);
        assertFalse("not index.html and the like", AgvnLightGame.isGameFile("Setup_Kaguya.msi") || AgvnLightGame.isGameFile("start.bat"));

        AgvnProfile asks = AgvnProfile.defaultFor("Deep");
        asks.exe = "start.bat";
        try {
            AgvnProfileValidator.validate(asks, bat.gameDir);
            fail("a profile, which others wrote, starts an .exe only");
        } catch (AgvnProfileException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("start.bat"));
        }
    }

    /** Entries the file manager made know their exe alone. */
    @Test
    public void anEntryWithoutItsFolderIsTheGamesOwnOnlyWhenItsExeIsThere() throws Exception {
        File first = game("A/Windows", "Game.exe"), second = game("B/Windows", "Game.exe");
        File exe = new File(second, "Game.exe");
        assertTrue(AgvnGameImporter.sameGame("", new File(first, "Game.exe"), first, new File(first, "Game.exe")));
        assertFalse("another game of the same name was replaced", AgvnGameImporter.sameGame("", new File(first, "Game.exe"), second, exe));
        assertFalse("an entry an installer made", AgvnGameImporter.sameGame(null, new File("C:\\Game\\Game.lnk"), second, exe));
    }

    /** "Chọn lại tệp chạy", then "Cập nhật", left the card without a program and made a "Thu Rpy86 (2)" beside it (29/12/2026). */
    @Test
    public void aCardThatLostItsProgramIsWrittenAnewInItsPlace() throws Exception {
        File dir = game("Thu", "Thu.exe"), other = game("B/Thu", "Thu.exe"), exe = new File(dir, "Thu.exe");
        assertTrue(AgvnGameImporter.sameGame(dir.getAbsolutePath(), null, dir, exe));
        assertFalse("another folder's card", AgvnGameImporter.sameGame(other.getAbsolutePath(), null, dir, exe));
        assertFalse("it says nothing at all", AgvnGameImporter.sameGame("", null, dir, exe));
        assertTrue("the card in the library is asked the same",
                read("AgvnGameImporter").contains("program ? AgvnGameVersions.exeOf(entry) : null, gameDir, exe)"));
    }

    private static String read(String name) throws IOException {
        return new String(java.nio.file.Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
    }

    /** The library finds a card by its folder on either path of it, so "Cập nhật" must write that very card. */
    @Test
    public void oneFolderHasMoreThanOnePath() throws Exception {
        File dir = game("Thu", "Thu.exe", "other.exe"), exe = new File(dir, "Thu.exe");
        String link = new File(dir, "../Thu").getPath();
        AgvnLibraryIndex library = new AgvnLibraryIndex(java.util.Collections.emptyList());
        library.add(link, new File(link, "Thu.exe").getPath(), new AgvnLibraryIndex.Existing(null, "Thu", "", ""));
        assertEquals("Thu", library.find(dir).name);
        assertTrue(AgvnGameImporter.sameGame(link, new File(link, "Thu.exe"), dir, exe));
        assertTrue("its other exe", AgvnGameImporter.sameGame(link, new File(link, "other.exe"), dir, exe));
        assertTrue("no program left", AgvnGameImporter.sameGame(link, null, dir, exe));
        assertTrue("made by hand", AgvnGameImporter.sameGame("", new File(link, "Thu.exe"), dir, exe));
    }

    /**
     * "Chọn lại tệp chạy" wrote the folder picked into the card before its preview was answered. After "Hủy" that folder's
     * game counted as added, and "Thêm game" on it wrote it over this card.
     */
    @Test
    public void aCardIsNotTiedToAFolderBeforeThePlayerAgrees() throws Exception {
        assertFalse(read("AgvnPickProgram").contains("saveData"));
        assertTrue(read("AgvnPickProgram").contains("own.over = true;"));
        assertTrue(read("AgvnImportDialog").contains("candidate.over = existing.over;"));
        assertTrue("the card is written over by its name", read("AgvnGameImporter").contains("String name = c.over ? c.profile.name : freeName("));
    }

    /** On a full phone "Nhập" ended in "Profile game không hợp lệ", with "cannot write /data/user/0/…desktop" (29/12/2026). */
    @Test
    public void aFullPhoneIsSaidInPlainWordsAndTheGameStaysAsItWas() throws Exception {
        File copy = new File(tmp.newFolder("profiles"), "agvn-profile.json");
        assertTrue(AgvnGameImporter.put(copy, "{\"name\":\"old\"}"));
        assertTrue(new File(copy.getPath() + AgvnSaveCopy.PART, "x").mkdirs()); // nothing can be written beside it
        assertFalse(AgvnGameImporter.put(copy, "{\"name\":\"new\"}"));
        assertEquals("it was emptied", "{\"name\":\"old\"}", com.winlator.cmod.core.FileUtils.readString(copy));
        String dialog = read("AgvnImportDialog"), importer = read("AgvnGameImporter");
        assertEquals("only a profile that really is wrong is called so", 2, dialog.split("agvn_import_error_title", -1).length);
        assertFalse("what could not be written is for the log", dialog.contains("failure.getMessage()"));
        int saved = importer.indexOf("shortcut.saveData();"), none = importer.indexOf("AgvnReimport.extras(desktopFile).isEmpty()", saved);
        assertTrue("a card without its settings is not \"added\"", saved > 0 && none > saved
                && none < importer.indexOf("AgvnLibrarySort.added(shortcut, old);"));
    }

    /** 0.1.147 added an Unreal game picked by hand by its exe's folder, as "Win64"; "Cập nhật" then made a "Win64 (2)". */
    @Test
    public void anEntryThatStartsTheVeryExeIsTheSameGame() throws Exception {
        File root = game("Clean", "Clean.exe", "Engine/x", "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        File exe = new File(root, "Clean/Binaries/Win64/Clean-Win64-Shipping.exe");
        AgvnGameImporter.Candidate now = picked(exe);
        assertEquals(root, now.gameDir);
        assertTrue(AgvnGameImporter.sameGame(exe.getParent(), exe, now.gameDir, new File(now.gameDir, now.exe)));
        File other = game("B/Win64", "Game.exe");
        assertFalse("another game called \"Win64\"", AgvnGameImporter.sameGame(exe.getParent(), exe, other, new File(other, "Game.exe")));

        File setup = game("Setups", "Setup.msi", "Setup.exe");
        File msi = new File(setup, "Setup.msi"), program = new File(setup, "Setup.exe");
        assertFalse("each its own entry", AgvnGameImporter.sameGame(setup.getPath(), msi, setup, program));
        assertFalse(AgvnGameImporter.sameGame(setup.getPath(), program, setup, msi));
        assertTrue("picked again", AgvnGameImporter.sameGame(setup.getPath(), msi, setup, msi));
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
