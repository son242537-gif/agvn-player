/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

/** A game that is a page, a Godot pack or a KiriKiri archive without its .exe is added by the player's own tap. */
public class AgvnFileGameTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File write(String path, byte[] bytes) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), bytes);
        return f;
    }

    private File write(String path) throws Exception {
        return write(path, "<html></html>".getBytes(StandardCharsets.UTF_8));
    }

    private static AgvnGameImporter.Candidate tapped(File file) throws AgvnProfileException {
        File dir = AgvnLightGame.folderOf(file);
        return AgvnGameImporter.load(dir, AgvnProfileCatalog.EMPTY, AgvnFileGame.of(dir, file));
    }

    private static AgvnRunMode.Light light(AgvnGameImporter.Candidate c) {
        return AgvnRunMode.atImport(c.profile, c.engine, c.gameDir, new File(c.gameDir, c.exe), null);
    }

    @Test
    public void aBarePageIsAddedByATapAndNeverByTheSearch() throws Exception {
        File page = write("Games/My Web Game/index.html");
        assertFalse(AgvnGameScanner.isGameDir(page.getParentFile()));
        AgvnGameImporter.Candidate c = tapped(page);
        assertEquals("index.html", c.exe);
        assertEquals("the folder names it, not \"index\"", "My Web Game", c.profile.name);
        assertEquals(AgvnHtmlGame.RUNNER_HTML, light(c).runner);
        assertEquals(page.getAbsolutePath(), light(c).index);
        assertEquals("www/index.html", tapped(write("Games/Built/www/index.html")).exe);
        assertEquals("its copy names the page, so a start does not look for a Game.exe", "index.html",
                AgvnProfile.parse(c.profile.toJson()).exe);
    }

    @Test
    public void aTwineStoryRunsUnderItsOwnNameWhateverLiesBesideIt() throws Exception {
        File story = write("Download/The_Long_Night.html"), other = write("Download/Second Story.htm");
        write("Download/setup.exe");
        write("Download/data.pck");
        AgvnGameImporter.Candidate c = tapped(story);
        assertEquals("The Long Night", c.profile.name);
        assertEquals("another game's pack in Download says nothing of it", GameExeResolver.Engine.UNKNOWN, c.engine);
        assertEquals(story.getAbsolutePath(), light(c).index);
        assertEquals("Second Story", tapped(other).profile.name);
        File beside = write("Games/Real/story.html");
        write("Games/Real/Game.exe");
        assertEquals("story.html", tapped(beside).exe);
    }

    @Test
    public void aTapInAGamesFolderIsStillThatGame() throws Exception {
        File exe = write("Games/Real/Game.exe"), page = write("Games/Real/index.html");
        assertNull(AgvnFileGame.of(exe.getParentFile(), page));
        assertEquals("Game.exe", tapped(page).exe);
        write("Games/Godot/G.exe");
        assertEquals("G.exe", tapped(write("Games/Godot/G.pck")).exe);
        File mv = write("Games/MV/www/index.html");
        write("Games/MV/www/js/rpg_core.js");
        assertNull(AgvnFileGame.of(AgvnLightGame.folderOf(mv), mv));
        File nw = write("Games/Nw/play.html");
        write("Games/Nw/package.json", "{\"main\":\"play.html\",\"window\":{}}".getBytes(StandardCharsets.UTF_8));
        assertNull("the page its package.json names", AgvnFileGame.of(nw.getParentFile(), nw));
    }

    @Test
    public void aPackWithoutItsExeRunsWhenChayNheReadsIt() throws Exception {
        AgvnGameImporter.Candidate godot = tapped(write("Games/Party/party.pck",
                AgvnGodotLightTest.game(3, 6, "main.gd", "extends Node".getBytes(StandardCharsets.UTF_8))));
        assertEquals("party.pck", godot.exe);
        assertEquals("Party", godot.profile.name);
        assertEquals(AgvnHtmlGame.RUNNER_GODOT, light(godot).runner);

        byte[] start = "// startup.tjs\n".getBytes(StandardCharsets.UTF_8);
        File data = write("Games/Kiri/data.xp3", Xp3Fixture.archive(true, false, false, new String[]{"startup.tjs"}, new byte[][]{start}));
        File patch = write("Games/Kiri/patch.xp3", Xp3Fixture.archive(true, false, false, new String[]{"a.ks"}, new byte[][]{start}));
        assertEquals("the patch was tapped, the game starts", data.getName(), tapped(patch).exe);
        assertEquals(AgvnHtmlGame.RUNNER_KRKR2, light(tapped(patch)).runner);
        assertFalse("listed by no search", AgvnGameScanner.isGameDir(data.getParentFile()));
    }

    @Test
    public void whatChayNheCannotReadIsRefusedInPlainWords() throws Exception {
        try {
            tapped(write("Games/Locked/data.xp3", new byte[64]));
            fail("no .exe, and nothing here opens it");
        } catch (AgvnProfileException e) {
            assertTrue(e.getMessage(), e.words != 0);
        }
    }

    @Test
    public void theCardIsFoundAgainAndHasNoWindows() throws Exception {
        File page = write("Download/The_Long_Night.html");
        AgvnLibraryIndex library = new AgvnLibraryIndex(Collections.emptyList());
        AgvnLibraryIndex.Existing card = new AgvnLibraryIndex.Existing(null, "The Long Night", AgvnHtmlGame.RUNNER_HTML, "");
        String folder = "/storage/emulated/0/Download"; // a phone's path, wherever the test runs
        library.add(folder, "\"" + folder + "/" + page.getName() + "\"", card);
        assertNotNull(library.find(new File(folder), page.getName()));
        assertEquals("/storage/emulated/0/Download/A b.html", AgvnLibraryIndex.unixExe("\"/storage/emulated/0/Download/A b.html\""));
        assertNull("Download is not the story's", library.find(new File(folder)));
        File desktop = write("a.desktop", ("[Desktop Entry]\nExec=wine \"" + page.getAbsolutePath() + "\"\n").getBytes(StandardCharsets.UTF_8));
        assertFalse(AgvnHtmlGame.exeExists(desktop));
    }

    /** Whatever exe or other movie lies beside it; nothing of it before Ruffle is published. */
    @Test
    public void theFlashMovieThatWasTapped() throws Exception {
        org.junit.Assume.assumeTrue(AgvnRuffle.PART.published());
        byte[] flash = "CWS1".getBytes(StandardCharsets.UTF_8);
        File movie = write("Download/Red Room.swf", flash), other = write("Games/Two/b.swf", flash), main = write("Games/Two/main.swf", flash);
        assertEquals("Red Room.swf", tapped(movie).exe);
        write("Download/setup.exe");
        assertEquals("Red Room", tapped(movie).profile.name);
        assertEquals(movie.getAbsolutePath(), light(tapped(movie)).index);
        assertEquals("b.swf", tapped(other).exe);
        assertNull("the folder's game", AgvnFileGame.of(main.getParentFile(), main));
    }

    @Test
    public void whatIsOffered() {
        for (String name : new String[]{"index.html", "Truyện.HTM", "game.pck", "data.xp3"}) assertTrue(name, AgvnLightGame.isGameFile(name));
        for (String name : new String[]{"readme.html", "LICENSES.chromium.html", "x.htmlx", "a.txt"}) assertFalse(name, AgvnLightGame.isGameFile(name));
    }
}
