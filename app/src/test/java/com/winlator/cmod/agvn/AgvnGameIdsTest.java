/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.FileUtils;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Two games in folders of one name ("game"), whose saves lie by that name: a page's storage, a Ren'Py 6/7 game's. */
public class AgvnGameIdsTest {
    private static final String OWN = "game-[0-9a-f]{8}";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File player, one, two;

    @Before
    public void twoArchivesThatUnpackToGame() throws Exception {
        player = tmp.newFolder("AGVN-Player");
        one = game("one/game");
        two = game("two/game");
    }

    private File game(String path) throws Exception {
        File dir = new File(tmp.getRoot(), path);
        assertTrue(dir.mkdirs());
        assertTrue(FileUtils.writeString(new File(dir, "index.html"), path));
        return dir;
    }

    /** "Thêm game" on {@code dir}. */
    private String add(File dir) {
        String name = AgvnGameIds.choose(player, dir);
        assertEquals("what the game then runs with", name, AgvnGameIds.of(player, dir));
        return name;
    }

    private String host(File dir) {
        return AgvnHtmlGame.hostFor(player, new File(dir, "index.html"));
    }

    private File saves(File dir) {
        return AgvnRenpyPy2.savesDir(AgvnRenpy7.home(AgvnRenpyGame.publicDir(player, dir)));
    }

    private void delete(File dir) {
        FileUtils.delete(dir);
        assertFalse(dir.exists());
    }

    @Test
    public void theSecondFolderOfOneNameKeepsItsSavesApart() throws Exception {
        String before = host(one);
        File savesBefore = saves(one);
        assertEquals("game", add(one));
        String own = add(two);
        assertTrue(own, own.matches(OWN));
        assertEquals("the first has them where they were", before, host(one));
        assertEquals(savesBefore, saves(one));
        assertNotEquals(host(one), host(two));
        assertTrue(host(two).matches("g[0-9a-f]+\\.agvn\\.game"));
        assertEquals(new File(player, "renpy/" + own + "/renpy7/game/saves"), saves(two));
        String third = add(game("three/GAME")); // one folder to the phone's storage, one host to a page
        assertTrue(third, third.matches("GAME-[0-9a-f]{8}"));
        assertNotEquals(own.substring(4), third.substring(4));
        assertEquals("another name is nobody's", "My Game", add(game("My Game")));
        assertFalse("a game with its folder's name has no file more", new File(one, AgvnGameIds.MARK).exists());
    }

    @Test
    public void theSameFolderAddedAgainHasItsSaves() throws Exception {
        String own = own();
        assertEquals("taken out of the library and added again", own, add(two));
        assertEquals("game", add(one));
        delete(two); // unpacked anew to the same place
        assertEquals(own, add(game("two/game")));
        assertEquals(own, FileUtils.readString(new File(two, AgvnGameIds.MARK)));
        assertTrue(new File(player, AgvnGameIds.FILE).delete()); // AGVN-Player emptied by the player
        assertEquals("game", AgvnGameIds.of(player, one));
        assertEquals("its folder says it", own, AgvnGameIds.of(player, two));
        assertEquals(own, add(two));
    }

    /** Adds both; the name of the second. */
    private String own() {
        assertEquals("game", add(one));
        return add(two);
    }

    @Test
    public void aMovedFolderTakesItsSavesAlongAndACopyDoesNot() throws Exception {
        String own = own();
        File card = tmp.newFolder("card"), moved = new File(card, "Second"), copy = game("copy/game");
        assertTrue(two.renameTo(moved));
        assertEquals("under another name too", own, add(moved));
        assertTrue(FileUtils.writeString(new File(copy, AgvnGameIds.MARK), own)); // copied with a file manager
        String other = add(copy);
        assertTrue(other, other.matches(OWN));
        assertNotEquals(own, other);
        assertEquals(other, add(copy));
        assertEquals("its place, unpacked to anew, is another game's now", false, own.equals(add(game("two/game"))));
        assertEquals(own, add(moved));

        File first = new File(card, "game"); // a folder's own name stays with it as before
        assertTrue(one.renameTo(first));
        assertEquals("game", add(first));
        // where a game was that is gone: the folder that came there brings its own
        delete(first);
        assertTrue(moved.renameTo(first));
        assertEquals(own, add(first));
    }

    @Test
    public void gamesOfTheLibraryKeepTheNameTheyShare() throws Exception {
        String before = host(one);
        assertTrue(AgvnGameIds.keep(player, Arrays.asList(one, two)));
        assertTrue(AgvnGameIds.keep(player, Arrays.asList(one, two)));
        assertEquals(before, host(one));
        assertEquals(before, host(two));
        assertEquals("\"Cập nhật\" on one of them", "game", add(two));
        File next = game("next/game");
        String own = add(next);
        assertTrue(own, own.matches(OWN));
        assertEquals("out of the library, and added again after the other", "game", add(one));
        assertTrue(AgvnGameIds.keep(player, Arrays.asList(one, two, next)));
        assertEquals(own, AgvnGameIds.of(player, next));
        assertTrue("nothing to note yet", AgvnGameIds.keep(tmp.newFolder("new"), Arrays.asList()));
        assertFalse(new File(tmp.getRoot(), "new/" + AgvnGameIds.FILE).exists());
    }

    /** As {@link AgvnSaveLocations#find} has them for a Ren'Py game on "Chạy nhẹ". */
    private List<AgvnSaveLocations.Location> places(File dir) {
        List<AgvnSaveLocations.Location> places = new ArrayList<>(AgvnSaveLocations.inGameFolder(dir, "RENPY"));
        AgvnRenpySaves.add(places, dir, AgvnRenpyGame.publicDir(player, dir), true);
        return places;
    }

    @Test
    public void aNewVersionInAFolderOfTheSameNameGetsTheSavesOfRenpySeven() throws Exception {
        for (File dir : new File[]{one, two})
            assertTrue(new File(dir, "lib/py2-windows-i686").mkdirs() && new File(dir, "game").mkdirs());
        String own = own(); // the one place both had before
        assertTrue(saves(one).mkdirs());
        assertTrue(FileUtils.writeString(new File(saves(one), "1-1-LT1.save"), "played on"));
        assertEquals(1, AgvnGameVersions.copyFolderSaves(places(one), places(two)));
        assertEquals("played on", FileUtils.readString(new File(player, "renpy/" + own + "/renpy7/game/saves/1-1-LT1.save")));
    }

    @Test
    public void whatIsNoNameGivesNoFolder() throws Exception {
        assertTrue(FileUtils.writeString(new File(one, AgvnGameIds.MARK), "../../DCIM-1a2b3c4d"));
        assertEquals("game", AgvnGameIds.of(player, one));
        assertTrue(FileUtils.writeString(new File(player, AgvnGameIds.FILE),
                "../x\t" + AgvnGameScanner.canonical(one) + "\n\n\t\nno tab\n"));
        assertEquals("game", AgvnGameIds.of(player, one));
        assertEquals("game", add(one));
    }

    @Test
    public void aCardThatIsOutIsNoFolderThatIsGone() throws Exception {
        assertFalse(AgvnGameIds.gone(new File("/storage/1234-5678/Games/game")));
        assertFalse(AgvnGameIds.gone(one));
        delete(one);
        assertTrue(AgvnGameIds.gone(one));
        assertEquals("the first is gone, its name is free: a game moved is found as before", "game", add(two));
    }
}
