/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** fs.readdirSync and fs.statSync of "Chạy nhẹ" (an RPG Maker MV game's mod loader, 0.1.77, 06/11/2026). */
public class AgvnHtmlFsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void foldersAndFilesOfAGameFolder() throws Exception {
        File game = tmp.newFolder("game");
        File img = new File(game, "Mods/ModA/img");
        assertTrue(img.mkdirs());
        assertTrue(new File(img, "a.png").createNewFile());
        assertEquals("list", AgvnHtmlFs.op("/__agvn/fs/list/mods/moda"));
        assertEquals("stat", AgvnHtmlFs.op("/__agvn/fs/stat"));
        assertEquals("", AgvnHtmlFs.op("/__agvn/fs/delete/x"));
        assertEquals("/mods/moda", AgvnHtmlFs.path("/__agvn/fs/list/mods/moda"));
        assertEquals("/", AgvnHtmlFs.path("/__agvn/fs/list"));
        assertEquals("ignoring case, as on Windows", new File(game, "Mods/ModA"), AgvnHtmlFs.find(game, "/mods/moda"));
        assertEquals(game, AgvnHtmlFs.find(game, "/"));
        assertEquals(new File(img, "a.png"), AgvnHtmlFs.find(game, "/mods/ModA/img/a%2Epng"));
        assertNull(AgvnHtmlFs.find(game, "/mods/nope"));
        assertNull("never above the game", AgvnHtmlFs.find(img, "/../../.."));
        assertEquals("[{\"name\":\"a.png\",\"dir\":false},{\"name\":\"sub\",\"dir\":true}]",
                AgvnHtmlFs.list(Arrays.asList("a.png", "sub"), new HashSet<>(Arrays.asList("sub"))));
        assertEquals("{\"dir\":true,\"size\":0,\"mtime\":5}", AgvnHtmlFs.stat(true, 0, 5));
    }

    @Test
    public void foldersOfAnAppAsar() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("index.html", "<html>".getBytes(StandardCharsets.UTF_8));
        files.put("Mods/ModA/img/a.png", new byte[]{1});
        files.put("Mods/ModB/info.json", new byte[]{2});
        File archive = new File(tmp.getRoot(), "app.asar");
        AgvnElectronGameTest.asar(archive, files);
        AgvnAsar asar = AgvnAsar.of(archive);
        Set<String> dirs = new HashSet<>();
        List<String> top = asar.children("", dirs);
        assertEquals(Arrays.asList("index.html", "Mods"), top);
        assertEquals(new HashSet<>(Arrays.asList("Mods")), dirs);
        assertEquals(Arrays.asList("ModA", "ModB"), asar.children("/mods/", new HashSet<>()));
        assertEquals(Arrays.asList("a.png"), asar.children("mods/moda/img", new HashSet<>()));
        assertNull(asar.children("mods/nope", new HashSet<>()));
    }

    /** {@code op} ("list/js") as the page asks an Electron game whose page is {@code page} in {@code archive}. */
    private static String answer(File archive, String page, String op) {
        return AgvnHtmlAsar.forPage(new File(archive, page)).fsJson(AgvnHtmlFs.PREFIX + op);
    }

    @Test
    public void thePatchFolderOfAnElectronGameCountsAsItsFilesDo() throws Exception {
        // resources/patch/ wins over app.asar in serve(); stat told the archive's size, and an added file was not there
        for (String root : new String[]{"", "web desktop/"}) {
            File archive = new File(tmp.newFolder(), "resources/app.asar");
            Map<String, byte[]> files = new LinkedHashMap<>();
            files.put(root + "index.html", new byte[]{1});
            files.put(root + "js/plugins.js", new byte[]{1, 2});
            files.put(root + "js/z.js", new byte[]{1, 2, 3});
            AgvnElectronGameTest.asar(archive, files);
            assertTrue(archive.setLastModified(1000000));
            String page = root + "index.html", before = "[{\"name\":\"plugins.js\",\"dir\":false},{\"name\":\"z.js\",\"dir\":false}]";
            assertEquals(before, answer(archive, page, "list/js"));
            File js = new File(archive.getParentFile(), "patch/" + root + "JS");
            assertTrue(new File(js, "more").mkdirs());
            for (String name : new String[]{"Plugins.js", "new file.js"}) {
                Files.write(new File(js, name).toPath(), new byte[]{1, 2, 3, 4, 5});
                assertTrue(new File(js, name).setLastModified(2000000));
            }
            assertEquals("{\"dir\":false,\"size\":5,\"mtime\":2000000}", answer(archive, page, "stat/js/plugins.js"));
            assertEquals("the archive's own", "{\"dir\":false,\"size\":3,\"mtime\":1000000}", answer(archive, page, "stat/js/z.js"));
            assertEquals("only there", "{\"dir\":false,\"size\":5,\"mtime\":2000000}", answer(archive, page, "stat/js/new%20file.js"));
            assertEquals("{\"dir\":true,\"size\":0,\"mtime\":1000000}", answer(archive, page, "stat/js"));
            assertEquals("{\"dir\":true,\"size\":0,\"mtime\":1000000}", answer(archive, page, "stat/js/more/"));
            assertEquals("each name once", "[{\"name\":\"more\",\"dir\":true},{\"name\":\"new file.js\",\"dir\":false},"
                    + "{\"name\":\"plugins.js\",\"dir\":false},{\"name\":\"z.js\",\"dir\":false}]", answer(archive, page, "list/js"));
            assertEquals("[{\"name\":\"index.html\",\"dir\":false},{\"name\":\"js\",\"dir\":true}]", answer(archive, page, "list/"));
            assertEquals("[]", answer(archive, page, "list/js/more"));
            for (String none : new String[]{"stat/nope", "list/nope", "list/js/z.js", "stat/patch/js", "stat/../app.asar", "delete/js"})
                assertNull(none, answer(archive, page, none));
        }
    }

    @Test
    public void aFolderBesidePackageJsonIsFoundAsItsFilesAre() throws Exception {
        // RPG Maker MV for a PC: the page is www/index.html, and what the game reads by name lies beside package.json
        File game = tmp.newFolder("Game"), www = new File(game, "www"), mods = new File(game, "Mods");
        assertTrue(new File(www, "data").mkdirs() && mods.mkdirs() && new File(game, "Data").mkdirs());
        assertTrue(new File(mods, "list.txt").createNewFile());
        assertNull("no package.json: nothing above the page's folder", AgvnHtmlFs.find(www, "/mods"));
        assertTrue(new File(game, "package.json").createNewFile());
        assertEquals(new File(mods, "list.txt"), AgvnHtmlFiles.fileFor(www, "/mods/list.txt"));
        assertEquals(mods, AgvnHtmlFs.find(www, "/mods"));
        assertEquals(new File(mods, "list.txt"), AgvnHtmlFs.find(www, "/mods/list.txt"));
        assertEquals("the page's own folder first", new File(www, "data"), AgvnHtmlFs.find(www, "/data"));
        assertNull(AgvnHtmlFs.find(www, "/none"));
        assertNull(AgvnHtmlFs.find(www, "/../Mods"));
    }

    @Test
    public void aWwwPathInAGameWhoseRootIsItsWwwFolder() throws Exception {
        // SRD_PreloaderCore (0.1.93, 14/11/2026): the plugin found the game folder as "/www/" from the page's address
        File www = tmp.newFolder("Game", "www");
        File pictures = new File(www, "img/pictures");
        assertTrue(pictures.mkdirs());
        assertTrue(new File(pictures, "a.png").createNewFile());
        assertEquals(pictures, AgvnHtmlFs.find(www, "/www/img/pictures"));
        assertEquals(www, AgvnHtmlFs.find(www, "/www"));
        assertEquals(new File(pictures, "a.png"), AgvnHtmlFiles.fileFor(www, "/www/img/pictures/a.png"));
        assertEquals("/img/pictures", AgvnHtmlFiles.withoutRootName(www, "/WWW/img/pictures"));
        assertNull("another game's root", AgvnHtmlFiles.withoutRootName(tmp.newFolder("other"), "/www/img"));
        File inner = new File(www, "www");
        assertTrue(inner.mkdirs());
        assertNull("a real www folder inside wins", AgvnHtmlFiles.withoutRootName(www, "/www/img"));
    }
}
