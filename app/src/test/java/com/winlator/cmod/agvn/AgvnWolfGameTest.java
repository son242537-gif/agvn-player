/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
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

/** WOLF RPG on "Chạy nhẹ": which game, its files for the engine, its saves, and nothing of it before the engine is published. */
public class AgvnWolfGameTest {
    private static final GameExeResolver.Engine WOLF = GameExeResolver.Engine.WOLFRPG;
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String name, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String f : files) {
            File file = new File(dir, f);
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), f.getBytes(StandardCharsets.UTF_8));
        }
        return dir;
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/" + path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void whichGame() throws Exception {
        File loose = game("loose", "Game.exe", "Data/BasicData/Game.dat", "bin/Game.exe"), exe = new File(loose, "Game.exe");
        File packed = game("packed", "GamePro.exe", "data.wolf");
        assertEquals(exe, AgvnWolfGame.find(WOLF, loose, exe));
        assertEquals(new File(packed, "GamePro.exe"), AgvnWolfGame.find(WOLF, packed, new File(packed, "GamePro.exe")));
        assertNull("another engine", AgvnWolfGame.find(GameExeResolver.Engine.UNITY, loose, exe));
        assertNull("its data is not beside this exe", AgvnWolfGame.find(WOLF, loose, new File(loose, "bin/Game.exe")));
        assertNull(AgvnWolfGame.find(WOLF, loose, new File(loose, "none.exe")));
        assertNull(AgvnWolfGame.find(WOLF, loose, null));
        File other = game("other", "Game.exe", "readme.txt");
        assertNull(AgvnWolfGame.find(WOLF, other, new File(other, "Game.exe")));
    }

    @Test
    public void nothingChangesBeforeTheEngineIsPublished() throws Exception {
        assertTrue("a build that deletes no download of it", Arrays.asList(AgvnParts.ALL).contains(AgvnWolfWeb.PART));
        boolean on = AgvnWolfWeb.PART.published();
        assertEquals("size and SHA-256 come together", on, AgvnWolfWeb.PART.sha256.length() == 64);
        File dir = game("game", "Game.exe", "Data.wolf"), exe = new File(dir, "Game.exe");
        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, WOLF, dir, exe);
        assertEquals("Cách chạy", on, light != null);
        if (on) assertEquals(exe.getPath(), light.index);
        assertNull("never the importer's", AgvnHtmlGame.indexFor(dir, WOLF));
        assertTrue("its saves stay apart, and the player is told", AgvnRunMode.savesApart("html", exe.getPath()));
        assertFalse(AgvnRunMode.savesApart(null, null));
        assertFalse(AgvnRunMode.savesApart("html", "/game/www/index.html"));
    }

    @Test
    public void theListOfFiles() throws Exception {
        File dir = game("files", "Game.exe", "GuruGuruSMF4.dll", "Data/BasicData/Game.dat", "Data/地図 1.mps", "Save/SaveData01.sav",
                AgvnWolfSaves.FOLDER + "/save/savedata01.sav", "agvn-profile.json", ".nomedia", "Game.ini");
        String list = AgvnWolfGame.files(dir);
        for (String has : new String[]{"\"Data/BasicData/Game.dat\",\"sizeBytes\":23}", "\"Data/地図 1.mps\"", "\"Game.ini\",\"sizeBytes\":8}"})
            assertTrue(has + " in " + list, list.contains("{\"path\":" + has));
        assertEquals(list, 3, list.split("\"path\"", -1).length - 1);
        assertTrue(list, list.startsWith("[{") && list.endsWith("}]") && list.contains("},\n{"));
        assertEquals("[]", AgvnWolfGame.files(new File(dir, "none")));
    }

    @Test
    public void partsOfFiles() throws Exception {
        File dir = game("read", "Data/Map 100%.mps");
        byte[] all = Files.readAllBytes(new File(dir, "Data/Map 100%.mps").toPath());
        String path = "/Data/Map%20100%25.mps";
        assertArrayEquals(all, AgvnWolfGame.read(dir, "0/" + all.length + path));
        assertArrayEquals("Map".getBytes(StandardCharsets.UTF_8), AgvnWolfGame.read(dir, "5/3/data/map%20100%25.MPS"));
        assertEquals(0, AgvnWolfGame.read(dir, "0/0" + path).length);
        assertNull("the engine takes the whole part or an error", AgvnWolfGame.read(dir, "1/" + all.length + path));
        String[] wrong = {"0/1/../read/Data/Map%20100%25.mps", "0/1/none", "-1/1" + path, "0/-1" + path, "x/1" + path, "0/1", "",
                "0/" + (AgvnWolfGame.MAX_READ + 1) + path, "0/1/%2e%2e/x"};
        for (String asked : wrong) assertNull(asked, AgvnWolfGame.read(dir, asked));
    }

    @Test
    public void savesAreFilesOfTheirOwn() throws Exception {
        File dir = game("saves", "Save/SaveData01.sav");
        AgvnWolfSaves saves = new AgvnWolfSaves(dir);
        assertEquals("[]", saves.all());
        assertTrue(saves.write("save/savedata01.sav", "AAEC"));
        assertTrue(saves.write("save/savedata01.sav", "AAED")); // over the one before
        assertTrue(saves.write("system.sav", ""));
        File mine = new File(dir, AgvnWolfSaves.FOLDER + "/save/savedata01.sav");
        assertArrayEquals(new byte[]{0, 1, 3}, Files.readAllBytes(mine.toPath()));
        String all = saves.all();
        assertTrue(all, all.contains("{\"path\":\"save/savedata01.sav\",\"data\":\"AAED\"}") && all.contains("{\"path\":\"system.sav\",\"data\":\"\"}"));
        assertEquals("nothing half written stays", 1, mine.getParentFile().list().length);
        saves.remove("save/savedata01.sav");
        assertFalse(mine.exists());
        assertEquals("the ones of Windows", "Save/SaveData01.sav",
                new String(Files.readAllBytes(new File(dir, "Save/SaveData01.sav").toPath()), StandardCharsets.UTF_8));
        for (String path : new String[]{null, "", "../SaveData01.sav", "save/../../SaveData01.sav", "/x", "a//b", "a\\b", "c:x", "x/", "a\nb", ".", "a\"b"}) {
            assertFalse(String.valueOf(path), saves.write(path, "AAEC"));
            saves.remove(path);
        }
        assertFalse("no Base64", saves.write("a.sav", "?"));
        assertTrue(new File(dir, "Save/SaveData01.sav").isFile());
    }

    @Test
    public void thePageAsksWhereTheAppAnswers() throws Exception {
        String page = source("assets/agvn/wolf.html"), activity = source("java/com/winlator/cmod/agvn/AgvnHtmlActivity.java");
        assertTrue(page.contains("var AT = '/__agvn/wolf/'") && page.contains("AT + 'engine/'") && page.contains("AT + 'files.json'")
                && page.contains("AT + 'read/' + offset + '/' + length + '/'") && page.contains("window." + AgvnWolfSaves.NAME));
        assertEquals("/__agvn/wolf/engine/", AgvnWolfGame.ENGINE);
        assertEquals("/__agvn/wolf/files.json", AgvnWolfGame.FILES);
        assertEquals("/__agvn/wolf/read/", AgvnWolfGame.READ);
        assertTrue(activity.contains("new AgvnWolfSaves(root), AgvnWolfSaves.NAME"));
        assertTrue(page.contains("AT + 'soundfont.sf2'"));
        assertEquals("/__agvn/wolf/soundfont.sf2", AgvnWolfGame.SOUND_FONT);
    }
}
