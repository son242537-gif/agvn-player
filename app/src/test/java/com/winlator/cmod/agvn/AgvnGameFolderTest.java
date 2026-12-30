/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnGameFolder.State.GONE;
import static com.winlator.cmod.agvn.AgvnGameFolder.State.OTHER_GAME;
import static com.winlator.cmod.agvn.AgvnGameFolder.State.OWN;
import static com.winlator.cmod.agvn.AgvnGameFolder.State.SHARED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class AgvnGameFolderTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();
    private File storage, card, drive;

    @Before
    public void phone() throws IOException {
        storage = tmp.newFolder("0");
        card = tmp.newFolder("1234-ABCD");
        drive = new File(tmp.getRoot(), "xuser-1/.wine/drive_c");
        assertTrue(drive.mkdirs());
    }

    @Test
    public void aGamesOwnFolderMayGo() throws IOException {
        assertEquals(OWN, check(game("A", new File(storage, "Download/A"))).state);
        assertEquals("beside others", OWN, check(game("A", new File(storage, "A")), game("B", new File(storage, "B"))).state);
        assertEquals("on the memory card", OWN, check(game("A", new File(card, "Games/A"))).state);
        assertEquals("a download that unpacks to Windows", OWN, check(game("A", new File(storage, "Download/A/Windows"))).state);
        assertEquals("a game installed in its environment", OWN, check(game("A", new File(drive, "Program Files/A"))).state);
        assertEquals("a name that only begins the same", OWN,
                check(game("A", new File(storage, "Game")), game("B", new File(storage, "Game 2"))).state);
    }

    @Test
    public void foldersForEverythingStay() throws IOException {
        for (String folder : new String[]{"Download", "Games", "AGVN", "DCIM", "Android/data/x", "AGVN-Player",
                "Download/Telegram", "Download/Zalo", "Download/Quick Share", "Telegram/Telegram Files", "Download/Games"})
            assertEquals(folder, SHARED, check(game("A", new File(storage, folder))).state);
        for (String folder : new String[]{"Program Files", "windows/system32", "users/xuser/AppData/Local", "users/xuser/Desktop"})
            assertEquals(folder, SHARED, check(game("A", new File(drive, folder))).state);
        for (File root : new File[]{storage, card, drive, drive.getParentFile(), tmp.getRoot(), tmp.newFolder("elsewhere")})
            assertEquals(root.getName(), SHARED, check(game("A", root)).state);
        assertEquals("not known", SHARED, check(new AgvnGameFolder.Game("A", null, new File("D:/Game.exe"))).state);
        assertTrue(new File(storage, "Download/A").mkdirs()); // Linux goes through a folder only when it is there
        assertEquals("the way out of the game's folder", SHARED, check(game("A", new File(storage, "Download/A/.."))).state);
    }

    @Test
    public void aFolderThatHoldsTheAppsOwnStays() throws IOException {
        AgvnGameFolder.Game game = game("A", new File(storage, "Stuff"));
        assertEquals(SHARED, AgvnGameFolder.check(game, Arrays.asList(storage), Arrays.asList(drive),
                new File(storage, "Stuff/AGVN-Player"), Collections.emptyList()).state);
    }

    @Test
    public void aFolderWithAnotherGameStays() throws IOException {
        File dir = new File(storage, "Download/A");
        AgvnGameFolder.Answer answer = check(game("A", dir), game("A (2)", dir));
        assertEquals("a copy of the card", OTHER_GAME, answer.state);
        assertEquals("A (2)", answer.other);
        assertEquals("one below it", OTHER_GAME, check(game("A", dir), game("B", new File(dir, "B"))).state);
        assertEquals("a part of another game", OTHER_GAME, check(game("A", new File(dir, "bin")), game("B", dir)).state);
        assertEquals("only its exe is known", OTHER_GAME, check(game("A", dir),
                new AgvnGameFolder.Game("B", null, new File(dir, "sub/b.exe"))).state);
        assertEquals("a card for an exe in Download itself has not all of Download", OWN,
                check(game("A", dir), game("B", new File(storage, "Download"))).state);
    }

    @Test
    public void aGameTheLibraryDoesNotHaveCountsToo() throws IOException {
        File dir = new File(storage, "Series");
        AgvnGameFolder.Game first = new AgvnGameFolder.Game("One", dir, file(dir, "One/One.exe", 10));
        file(dir, "One/UnityPlayer.dll", 10);
        assertEquals("its exe is one level down", OWN, check(first).state);
        file(dir, "Two/Two.exe", 10);
        file(dir, "Two/UnityPlayer.dll", 10);
        AgvnGameFolder.Answer answer = check(first);
        assertEquals(OTHER_GAME, answer.state);
        assertEquals("Two", answer.other);
    }

    /** The names of such folders are not all known: what lies loose in one tells it too. */
    @Test
    public void aGameUnpackedAmongOtherThingsStays() throws IOException {
        for (String other : new String[]{"Another game.zip", "B.part1.RAR", "C.7z.001", "IMG_20260102_120000.jpg"}) {
            File dir = new File(storage, "Stuff " + other.charAt(0));
            assertEquals("the game's own files", OWN, check(gameWithParts(dir)).state);
            file(dir, other, 10);
            assertEquals(other, SHARED, check(gameWithParts(dir)).state);
        }
    }

    private static AgvnGameFolder.Game gameWithParts(File dir) throws IOException {
        for (String part : new String[]{"UnityPlayer.dll", "data.001", "manual.pdf", "cover.jpg", "opening.mp4", "A_Data/patch.zip",
                "Config/config.exe", "Config/config.ini", "Config/skin.dat"}) file(dir, part, 10);
        return game("A", dir);
    }

    @Test
    public void aFolderThatMayBeAnotherGameCountsToo() throws IOException {
        File dir = new File(storage, "Series");
        AgvnGameFolder.Game first = new AgvnGameFolder.Game("One", dir, file(dir, "One/One.exe", 10));
        file(dir, "One/data.bin", 10);
        assertEquals(OWN, check(first).state);
        file(dir, "Two/Two.exe", 10);
        file(dir, "Two/data.bin", 10);
        AgvnGameFolder.Answer answer = check(first);
        assertEquals(OTHER_GAME, answer.state);
        assertEquals("Two", answer.other);
    }

    @Test
    public void aFolderThatIsGoneIsSaidSo() {
        assertEquals(GONE, check(new AgvnGameFolder.Game("A", new File(storage, "Download/none"), new File("x.exe"))).state);
    }

    @Test
    public void whichFolderIsTheGames() {
        File exe = new File(storage, "Download/A/bin/a.exe");
        assertEquals(new File(storage, "Download/A"), AgvnGameFolder.of(new File(storage, "Download/A").getPath(), exe));
        assertEquals(exe.getParentFile(), AgvnGameFolder.of("", exe));
        assertEquals(null, AgvnGameFolder.of("", new File("a.exe")));
    }

    /** The two the page does to a folder: counting it and removing it stop at a link out of it. */
    @Test
    public void linksAreNotFollowed() throws Exception {
        File dir = new File(storage, "A"), outside = file(storage, "Photos/me.jpg", 1000);
        file(dir, "a.exe", 10);
        file(dir, "data/b.bin", 5);
        assertEquals(15, AgvnGameFolder.size(dir, () -> false));
        assertEquals("the page was left", -1, AgvnGameFolder.size(dir, () -> true));
        assertEquals(0, AgvnGameFolder.size(new File(storage, "none"), () -> false));
        AgvnFilePasteTest.link(new File(dir, "link"), outside.getParentFile());
        assertEquals(15, AgvnGameFolder.size(dir, () -> false));
        AgvnFilePaste.delete(dir, () -> false);
        assertFalse(dir.exists());
        assertTrue(outside.isFile());
    }

    @Test
    public void aLinkToAFolderForEverythingIsThatFolder() throws Exception {
        File download = new File(storage, "Download"), shortcut = new File(storage, "Short/way");
        file(download, "a.exe", 10);
        AgvnFilePasteTest.link(shortcut, download);
        assumeTrue("Java before 24 does not look past a PC's folder link", shortcut.getCanonicalFile().equals(download.getCanonicalFile()));
        assertEquals(SHARED, check(new AgvnGameFolder.Game("A", shortcut, new File(shortcut, "a.exe"))).state);
    }

    /** The order of a removal: the question and the guard, a copy of the saves, the files, the card. */
    @Test
    public void theSavesAreCopiedBeforeAnythingGoes() throws IOException {
        String code = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnRemoveGame.java").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        String remove = code.substring(code.indexOf("private void remove(boolean keep)"));
        int guard = remove.indexOf(".check(s)"), copy = remove.indexOf("copySaves()"), stop = remove.indexOf("if (notCopied) return;"),
                files = remove.indexOf("AgvnFilePaste.delete(dir"), card = remove.indexOf("ShortcutsFragment.removeShortcut(");
        assertTrue(guard > 0 && copy > guard && stop > copy && files > stop && card > files);
        assertEquals("one place deletes files", 2, code.split("AgvnFilePaste\\.delete").length);
        assertTrue("the copy is read again, byte for byte", code.contains("AgvnSaveSet.of(s).in(zip, true)"));
        assertTrue("not under a game that runs", remove.indexOf("if (running) return;") < guard);
    }

    private AgvnGameFolder.Answer check(AgvnGameFolder.Game game, AgvnGameFolder.Game... others) {
        List<AgvnGameFolder.Game> all = Arrays.asList(others);
        return AgvnGameFolder.check(game, Arrays.asList(storage, card), Collections.singletonList(drive),
                new File(storage, "AGVN-Player"), all);
    }

    private static AgvnGameFolder.Game game(String name, File dir) throws IOException {
        return new AgvnGameFolder.Game(name, dir, file(dir, name + ".exe", 10));
    }

    private static File file(File dir, String name, int size) throws IOException {
        File file = new File(dir, name);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), new byte[size]);
        return file;
    }
}
