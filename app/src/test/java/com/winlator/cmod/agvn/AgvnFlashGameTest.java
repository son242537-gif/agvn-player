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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** Flash games: which folder is one, the movie it starts with, its page, and nothing of it before Ruffle is published. */
public class AgvnFlashGameTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String name, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String f : files) put(dir, f, f.endsWith(".swf") ? "CWS1" : "x");
        return dir;
    }

    private static File put(File dir, String name, String text) throws Exception {
        File file = new File(dir, name);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private static String found(File dir) {
        File movie = AgvnFlashGame.find(dir);
        return movie != null ? movie.getName() : null;
    }

    @Test
    public void theMovieOfAFlashGame() throws Exception {
        assertEquals("Trò chơi.swf", found(game("one", "Trò chơi.swf", "readme.txt", "expressInstall.swf")));
        assertEquals("by its exe", "Quest.swf", found(game("exe", "a.swf", "Quest.exe", "Quest.swf", "main.swf")));
        assertEquals("by its name", "Main.swf", found(game("main", "a.swf", "Main.swf")));
        File page = game("page", "a.swf", "b c.swf", "main.swf");
        put(page, "play.html", "<embed src=\"b%20c.swf\" width=640>");
        assertEquals("the one its page shows", "b c.swf", found(page));
        File large = game("large", "a.swf", "b.swf", "c.swf");
        put(large, "b.swf", "FWS12345");
        assertEquals("b.swf", found(large));
    }

    @Test
    public void noFlashGame() throws Exception {
        assertNull(found(game("none", "a.txt")));
        assertNull(AgvnFlashGame.find(new File(tmp.getRoot(), "missing")));
        File renamed = tmp.newFolder("renamed");
        put(renamed, "a.swf", "PK12");
        assertNull("not a movie", found(renamed));
        assertNull("an AIR program", found(game("air", "a.swf", "META-INF/AIR/application.xml")));
        assertNull("a movie of another engine's game", found(game("kirikiri", "data.xp3", "opening.swf")));
    }

    @Test
    public void thePageNamesTheMovie() throws Exception {
        String template = new String(Files.readAllBytes(new File("src/main/assets/agvn/flash.html").toPath()), StandardCharsets.UTF_8);
        String page = AgvnFlashGame.page(template, "L'été </script>.swf");
        assertTrue(page.contains("var movie = 'L\\'été \\u003c/script>.swf',"));
        assertFalse(page.contains("AGVN_MOVIE"));
        assertTrue("where serve() has Ruffle", page.contains("src=\"" + AgvnFlashGame.RUFFLE + "ruffle.js\"")
                && page.contains("publicPath: '" + AgvnFlashGame.RUFFLE + "'"));
    }

    @Test
    public void nothingChangesBeforeRuffleIsPublished() throws Exception {
        assertTrue("a build that deletes no download of it", Arrays.asList(AgvnParts.ALL).contains(AgvnRuffle.PART));
        File alone = game("alone", "a.swf"), exe = game("both", "a.swf", "a.exe");
        GameExeResolver.Engine unknown = GameExeResolver.Engine.UNKNOWN;
        boolean on = AgvnRuffle.PART.published();
        assertEquals("size and SHA-256 come together", on, AgvnRuffle.PART.sha256.length() == 64);
        assertEquals("a folder without an exe is a game", on, AgvnLightGame.canRun(alone, unknown));
        assertEquals(on, AgvnGameScanner.isGameDir(alone));
        assertEquals(on, AgvnLightGame.isGameFile("a.SWF"));
        assertEquals(on, AgvnRunMode.lightFor(null, unknown, alone, new File(alone, "Game.exe")) != null);
        assertEquals("Cách chạy", on, AgvnRunMode.lightFor(null, unknown, exe, new File(exe, "a.exe")) != null);
        assertNull("a game with an exe stays on Windows by itself", AgvnHtmlGame.indexFor(exe, unknown));
    }

    /** With an exe too, "Mang save theo?" told the player to open Windows once, each time anew: Ruffle's saves have no way there. */
    @Test
    public void itsSavesStayApart() {
        assertTrue(AgvnRunMode.savesApart("html", "/game/movie.swf"));
        assertFalse(AgvnRunMode.savesApart("html", "/game/index.html"));
    }
}
