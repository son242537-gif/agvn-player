/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** "Sao lưu cả thư viện": what comes out of its file is what went in, and no other file is taken for one. */
public class AgvnWholeCopyTest {
    private static final String KEYS = "{\"id\":7,\"name\":\"Phím của tôi\",\"cursorSpeed\":1.5,\"elements\":"
            + "[{\"type\":\"BUTTON\",\"bindings\":[\"KEY_Z\"],\"x\":0.5,\"y\":0.5}],\"controllers\":[{\"id\":\"pad\"}]}";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static Map<String, String> extras(String... pairs) {
        Map<String, String> out = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put(pairs[i], pairs[i + 1]);
        return out;
    }

    private File file(String name, String text) throws Exception {
        File file = new File(tmp.getRoot(), name);
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private byte[] written() throws Exception {
        AgvnWholeGame game = new AgvnWholeGame();
        game.take(extras("uuid", "abc", "agvnEngine", "WOLFRPG", "screenSize", "1280x720", "envVars", "A=1 B=x=y",
                "controlsProfile", "7", "favorite", "1", "agvnGameDir", "/sdcard/Toeha"));
        game.name = "Tồ Hà";
        game.folder = "Toeha";
        game.exe = "Game.exe";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AgvnWholeCopy.Writer copy = new AgvnWholeCopy.Writer(out, "Xiaomi POCO");
        copy.keys("7", KEYS);
        copy.keys(AgvnWholeKeys.OWN + copy.games, KEYS);
        Map<String, File> files = new LinkedHashMap<>();
        files.put(AgvnWholeCopy.SAVES, file("a.zip", "the saves"));
        files.put("cover.png", new File(tmp.getRoot(), "not there.png"));
        copy.game(game, files);
        copy.game(new AgvnWholeGame(), new HashMap<>());
        copy.close();
        byte[] all = out.toByteArray();
        assertEquals(all.length, copy.size);
        assertTrue(copy.is(new ByteArrayInputStream(all)));
        assertFalse("a full cloud keeps a part", copy.is(new ByteArrayInputStream(all, 0, all.length - 1)));
        return all;
    }

    @Test
    public void allOfItComesBack() throws Exception {
        File zip = new File(tmp.getRoot(), "library.zip");
        Files.write(zip.toPath(), written());
        assertTrue(AgvnWholeCopy.is(AgvnSaveTransfer.file(zip)));
        try (AgvnWholeCopy.Reader copy = AgvnWholeCopy.open(zip)) {
            assertNotNull(copy);
            assertEquals("Xiaomi POCO", copy.phone);
            assertTrue(Math.abs(copy.made() - System.currentTimeMillis()) < 60_000);
            assertEquals(2, copy.games.size());
            assertEquals(KEYS, copy.keys.get("7"));
            assertEquals(KEYS, copy.keys.get("own-0"));
            AgvnWholeGame game = copy.games.get(0);
            assertEquals("Tồ Hà", game.name);
            assertEquals("Toeha", game.folder);
            assertEquals("Game.exe", game.exe);
            assertEquals("7", game.keys);
            assertEquals("A=1 B=x=y", game.settings.get("envVars"));
            assertNull("where it was is not where it is", game.settings.get("agvnGameDir"));
            File saves = new File(tmp.getRoot(), "out/save.zip");
            assertTrue(copy.take(game, AgvnWholeCopy.SAVES, saves));
            assertArrayEquals("the saves".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(saves.toPath()));
            assertFalse(copy.take(game, "cover.png", new File(tmp.getRoot(), "cover.png")));
            assertFalse(copy.take(copy.games.get(1), AgvnWholeCopy.SAVES, saves));
        }
    }

    @Test
    public void anotherFileOrAPartIsNone() throws Exception {
        assertNull(AgvnWholeCopy.open(file("a.txt", "text")));
        File save = new File(tmp.getRoot(), "Kana_save_20261229-150000.zip");
        AgvnSaveTransfer.export(new java.util.ArrayList<>(), Arrays.asList("\"gold\"=dword:00000001"), "Kana", save);
        assertNull(AgvnWholeCopy.open(save));
        assertFalse(AgvnWholeCopy.is(AgvnSaveTransfer.file(save)));
        byte[] all = written();
        File part = new File(tmp.getRoot(), "part.zip");
        Files.write(part.toPath(), Arrays.copyOf(all, all.length / 2));
        assertNull(AgvnWholeCopy.open(part));
    }

    /** The driver and the FPS of an old phone do not go to another one; the keys and the variables do. */
    @Test
    public void anotherPhoneKeepsItsOwnSettings() {
        AgvnWholeGame game = new AgvnWholeGame();
        game.take(extras("graphicsDriverConfig", "version=turnip", "screenSize", "1280x720", "nativeFpsLimit", "30", "agvnTier", "WEAK",
                "envVars", "A=1", "autoSaveBackup", "off", "favorite", "1", "controlsProfile", "0"));
        Map<String, String> other = game.settings(false);
        for (String key : AgvnWholeGame.PHONE) assertFalse(key, other.containsKey(key));
        assertEquals("A=1", other.get("envVars"));
        assertEquals("off", other.get("autoSaveBackup"));
        assertEquals("1", other.get("favorite"));
        assertEquals("the keys were turned off", "0", other.get("controlsProfile"));
        assertEquals("", other.get("agvnControlsAuto"));
        assertEquals("version=turnip", game.settings(true).get("graphicsDriverConfig"));
        for (String key : AgvnWholeGame.PHONE) assertTrue(key, AgvnReimport.PLAYER.contains(key));
    }

    /** The app picks its keys anew; a set the player picked is named, as its number changes. */
    @Test
    public void whichKeysGoAlong() {
        AgvnWholeGame auto = new AgvnWholeGame(), own = new AgvnWholeGame(), layout = new AgvnWholeGame();
        auto.take(extras("controlsProfile", "9002", "agvnControlsAuto", "1"));
        assertEquals("", auto.keys);
        assertFalse(auto.settings(true).containsKey("controlsProfile"));
        own.take(extras("controlsProfile", "12", "agvnControlsOwn", "12"));
        assertEquals("12", own.keys);
        assertFalse(own.settings(true).containsKey("controlsProfile") || own.settings(true).containsKey("agvnControlsOwn"));
        layout.take(extras("controlsProfile", "9004"));
        assertEquals("", layout.keys);
        assertEquals("9004", layout.settings(true).get("controlsProfile"));
    }

    @Test
    public void aKeySetIsAddedOnce() throws Exception {
        File dir = tmp.newFolder("profiles");
        Files.write(new File(dir, "controls-7.icp").toPath(), "{\"id\":7,\"name\":\"RTS\",\"elements\":[]}".getBytes(StandardCharsets.UTF_8));
        int id = AgvnWholeKeys.put(dir, KEYS, "Phím của tôi");
        assertEquals("7 is another set here", 8, id);
        assertEquals("opened again", id, AgvnWholeKeys.put(dir, KEYS, "Phím của tôi"));
        String json = AgvnKeySets.json(dir, id);
        assertEquals("Phím của tôi", AgvnWholeKeys.name(json));
        assertTrue(json, json.contains("\"controllers\"") && json.contains("1.5"));
        int other = AgvnWholeKeys.put(dir, KEYS.replace("KEY_Z", "KEY_X"), "Phím của tôi");
        assertEquals(9, other);
        assertEquals("Phím của tôi (1)", AgvnWholeKeys.name(AgvnKeySets.json(dir, other)));
        assertEquals(-1, AgvnWholeKeys.put(dir, "{}", "x"));
        assertEquals(new java.util.HashSet<>(Arrays.asList("7", "8", "9")), AgvnWholeKeys.of(dir).keySet());
    }
}
