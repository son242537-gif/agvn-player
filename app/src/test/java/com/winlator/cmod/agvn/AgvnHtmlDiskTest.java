/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The files a page game writes with fs, in a folder of their own ({@link AgvnHtmlDisk}); the page's side: browser/disk_cases.js. */
public class AgvnHtmlDiskTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File game, dir;
    private int told;

    @Before
    public void setUp() throws IOException {
        game = tmp.newFolder("game", "www").getParentFile();
        dir = new File(game, "agvn-files");
    }

    private AgvnHtmlDisk disk(boolean on) {
        return new AgvnHtmlDisk(new File(game, "www"), () -> game, on, () -> told++);
    }

    private String text(String path) throws IOException {
        return new String(Files.readAllBytes(new File(dir, path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void writesReadsAndDeletes() throws Exception {
        AgvnHtmlDisk disk = disk(true);
        assertEquals("on", disk.state());
        assertFalse(dir.exists());
        assertTrue(disk.write("/save/Ảnh 100%.txt", "chữ", false));
        assertEquals("chữ", text("save/Ảnh 100%.txt"));
        assertTrue("as on Windows", disk.write("/SAVE/ảnh 100%.TXT", "hai", false));
        assertEquals("hai", text("save/Ảnh 100%.txt"));
        assertTrue(disk.append("/save/Ảnh 100%.txt", "+"));
        assertEquals("hai+", text("save/Ảnh 100%.txt"));
        assertFalse("a new file goes the way of any", disk.append("/none.txt", "x"));
        assertTrue(disk.write("/a.bin", "AP8Q", true));
        assertArrayEquals(new byte[]{0, -1, 16}, Files.readAllBytes(new File(dir, "a.bin").toPath()));
        assertTrue(disk.has("/A.BIN"));
        assertTrue(disk.remove("/a.bin"));
        assertFalse(disk.has("/a.bin"));
        assertFalse(disk.remove("/a.bin"));
        assertArrayEquals("nothing half written", new String[]{"save"}, dir.list());
    }

    @Test
    public void theFolderNamedAsThePagesIsThePages() {
        AgvnHtmlDisk disk = disk(true);
        assertTrue("/www/ is the root a plugin finds", disk.write("/www/img/a.png", "x", false));
        assertTrue(new File(dir, "img/a.png").isFile());
        assertTrue(disk.has("/img/a.png"));
    }

    @Test
    public void whatCannotBeWrittenIsLeft() throws Exception {
        AgvnHtmlDisk disk = disk(true);
        assertFalse(disk.write("/../out.txt", "x", false));
        assertFalse(disk.write("/", "x", false));
        assertTrue(disk.write("/a/b.txt", "x", false));
        assertFalse("a folder", disk.write("/a", "x", false));
        assertFalse("under a file", disk.write("/a/b.txt/c", "x", false));
        assertFalse("not base64", disk.write("/a/b.txt", "?!", true));
        assertEquals("x", text("a/b.txt"));
        assertNull(new File(tmp.getRoot(), "out.txt").isFile() ? "written" : null);
        assertArrayEquals(new String[]{"a"}, dir.list());
    }

    @Test
    public void offButThereIsSomething() {
        assertEquals("", disk(false).state());
        disk(true).write("/a.txt", "x", false);
        AgvnHtmlDisk off = disk(false);
        assertEquals("used", off.state());
        assertTrue(off.has("/a.txt"));
        off.wrote();
        assertEquals(1, told);
    }

    @Test
    public void aFolderIsTheGamesAndThePages() {
        AgvnHtmlDisk disk = disk(true);
        disk.write("/a.txt", "x", false);
        disk.write("/B.txt", "x", false);
        disk.write("/new/c.txt", "x", false);
        String list = AgvnHtmlDisk.list("[{\"name\":\"b.txt\",\"dir\":false}]", dir);
        assertEquals(1, list.split("(?i)b\\.txt", -1).length - 1);
        assertTrue(list, list.contains("a.txt") && list.contains("{\"name\":\"new\",\"dir\":true}"));
    }

    @Test
    public void theyAreSavesAfterTheGamesOwn() throws Exception {
        File page = new File(game, "www/index.html");
        assertTrue(page.createNewFile());
        List<AgvnSaveLocations.Location> places = new ArrayList<>();
        AgvnHtmlDisk.add(places, "", tmp.getRoot(), true);
        assertEquals("no page game", Collections.emptyList(), places);
        AgvnHtmlStorePlace.add(places, page, tmp.getRoot(), true);
        AgvnHtmlDisk.add(places, page.getPath(), tmp.getRoot(), true);
        assertEquals(2, places.size());
        assertEquals("web", places.get(0).zipPath);
        assertEquals("web-files", places.get(1).zipPath);
        assertTrue(places.get(1).takes("anything.bin") && places.get(1).sure);
        assertEquals("nothing written, nothing kept", Collections.emptyList(), AgvnSaveCopy.files(places.get(1)));
    }
}
