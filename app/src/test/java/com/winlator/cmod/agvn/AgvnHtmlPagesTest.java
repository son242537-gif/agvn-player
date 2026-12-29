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
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A web game made of several pages: a folder's address, and which pages get html-compat.js ({@link AgvnHtmlPages}). */
public class AgvnHtmlPagesTest {
    private static final String[] GAME = {"index.html", "game.html", "command-select/index.html", "sub/Page 2.HTM",
            "img/a.png"};

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File root;

    @Before
    public void aGameOfSeveralPages() throws Exception {
        root = tmp.newFolder("game");
        for (String path : GAME) put(path);
    }

    private File put(String path) throws Exception {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), path.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    /** The same game packed in resources/app.asar, its page in app/, with {@code more} in it too. */
    private AgvnHtmlAsar packed(String... more) throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (String path : GAME) files.put("app/" + path, path.getBytes(StandardCharsets.UTF_8));
        for (String path : more) files.put("app/" + path, new byte[]{1});
        File archive = new File(tmp.newFolder(), "resources/app.asar");
        AgvnElectronGameTest.asar(archive, files);
        return AgvnHtmlAsar.forPage(new File(archive, "app/index.html"));
    }

    /** What the activity asks, for the game in its folder and for it packed. */
    private AgvnHtmlPages[] both(boolean node) throws Exception {
        return new AgvnHtmlPages[]{new AgvnHtmlPages(root, null, node), new AgvnHtmlPages(root, packed(), node)};
    }

    @Test
    public void aFoldersAddressIsItsPage() throws Exception {
        File page = new File(root, "command-select/index.html"), first = new File(root, "index.html");
        assertEquals(page, AgvnHtmlFiles.resolve(root, "/command-select/"));
        assertEquals("ignoring case, escapes read", page, AgvnHtmlFiles.resolve(root, "/Command%2DSelect/"));
        assertEquals(first, AgvnHtmlFiles.resolve(root, "/"));
        assertEquals(first, AgvnHtmlFiles.resolve(root, ""));
        assertNull("no page in it", AgvnHtmlFiles.resolve(root, "/img/"));
        assertNull("not above the game", AgvnHtmlFiles.resolve(root, "/../game/"));
        // as before: a folder is no file for fs, and a stray "/" after a file's name still finds the file
        assertNull(AgvnHtmlFiles.resolve(root, "/command-select"));
        assertEquals(new File(root, "img/a.png"), AgvnHtmlFiles.resolve(root, "/img/a.png/"));

        AgvnHtmlAsar asar = packed();
        assertEquals("app/command-select/index.html", asar.find("/command-select/"));
        assertEquals("app/command-select/index.html", asar.find("/COMMAND-select/"));
        assertEquals("app/index.html", asar.find("/"));
        assertNull(asar.find("/img/"));
        assertNull(asar.find("/command-select"));
        assertEquals("app/img/a.png", asar.find("/img/a.png/"));
    }

    @Test
    public void aFolderWithoutItsSlashGoesToItsAddress() throws Exception {
        for (AgvnHtmlPages pages : both(false)) {
            assertTrue(pages.folder("/command-select"));
            assertTrue(pages.folder("/Command%2DSelect"));
            assertFalse("there already", pages.folder("/command-select/"));
            assertFalse("a file", pages.folder("/game.html"));
            assertFalse("no page in it: missing, as before", pages.folder("/img"));
            assertFalse(pages.folder("/nothing"));
            assertFalse(pages.folder("/"));
            assertFalse(pages.folder(null));
        }
    }

    @Test
    public void aPageOfThePatchFolderCountsToo() throws Exception {
        AgvnHtmlAsar bare = packed();
        assertFalse(new AgvnHtmlPages(root, bare, true).folder("/extra"));
        File archive = new File(tmp.newFolder(), "resources/app.asar");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("index.html", new byte[]{1});
        AgvnElectronGameTest.asar(archive, files);
        File extra = new File(archive.getParentFile(), "patch/extra/index.html");
        assertTrue(extra.getParentFile().mkdirs());
        Files.write(extra.toPath(), new byte[]{1, 2, 3});
        AgvnHtmlAsar asar = AgvnHtmlAsar.forPage(new File(archive, "index.html"));
        assertEquals(extra, asar.patched("/extra/"));
        assertEquals(3, asar.size("/extra/"));
        assertEquals(1, asar.size("/"));
        assertEquals(-1, asar.size("/extra"));
        assertTrue(new AgvnHtmlPages(root, asar, true).folder("/extra"));
    }

    @Test
    public void onlyAPageBeingOpenedCounts() {
        String page = "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8";
        assertTrue("the window's", AgvnHtmlPages.opens(true, null));
        assertTrue("a frame's", AgvnHtmlPages.opens(false, Collections.singletonMap("Accept", page)));
        assertTrue(AgvnHtmlPages.opens(false, Collections.singletonMap("accept", page)));
        assertFalse("fetch, XMLHttpRequest, fs", AgvnHtmlPages.opens(false, Collections.singletonMap("Accept", "*/*")));
        assertFalse("jQuery's load()",
                AgvnHtmlPages.opens(false, Collections.singletonMap("Accept", "text/html, */*; q=0.01")));
        assertFalse(AgvnHtmlPages.opens(false, Collections.singletonMap("Referer", page)));
        assertFalse(AgvnHtmlPages.opens(false, null));
    }

    @Test
    public void everyPageOfAnNwjsOrElectronGameGetsTheLayer() throws Exception {
        for (AgvnHtmlPages pages : both(true)) {
            assertEquals("game.html", pages.compatPage("/game.html", "index.html"));
            assertEquals("Page 2.HTM", pages.compatPage("/sub/Page%202.HTM", "index.html"));
            // these have it by their name: AgvnHtmlFiles.serve and AgvnHtmlAsar.serve
            assertEquals("index.html", pages.compatPage("/", "index.html"));
            assertEquals("start.html", pages.compatPage("/command-select/", "start.html"));
            assertEquals("no page", "index.html", pages.compatPage("/img/a.png", "index.html"));
            assertEquals("index.html", pages.compatPage(null, "index.html"));
        }
        for (AgvnHtmlPages pages : both(false))
            assertEquals("an RPG Maker game is one page", "index.html", pages.compatPage("/game.html", "index.html"));
    }

    @Test
    public void aPageTooLargeToBeReadWholeIsServedAsItWas() throws Exception {
        try (RandomAccessFile f = new RandomAccessFile(new File(root, "all-in-one.html"), "rw")) {
            f.setLength(AgvnHtmlAsar.MAX_PAGE + 1L);
        }
        AgvnHtmlPages pages = new AgvnHtmlPages(root, null, true);
        assertEquals("index.html", pages.compatPage("/all-in-one.html", "index.html"));
        assertEquals("game.html", pages.compatPage("/game.html", "index.html"));
    }

    @Test
    public void anRpgMakerOrTyranoGameStaysAsItWas() throws Exception {
        String[] engines = {"js/rpg_core.js", "js/rmmz_core.js", "tyrano/tyrano.js", "data/system/Config.tjs"};
        for (String file : engines) {
            AgvnHtmlPages packed = new AgvnHtmlPages(root, packed(file), true);
            assertEquals(file, "index.html", packed.compatPage("/game.html", "index.html"));
            assertTrue("its folders' addresses work all the same", packed.folder("/command-select"));
            File own = put(file);
            AgvnHtmlPages inFolder = new AgvnHtmlPages(root, null, true);
            assertEquals(file, "index.html", inFolder.compatPage("/game.html", "index.html"));
            assertTrue(own.delete());
        }
        assertEquals("game.html", new AgvnHtmlPages(root, null, true).compatPage("/game.html", "index.html"));
    }
}
