/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** The saves of a page game's Windows version, to "Chạy nhẹ" and back ({@link AgvnWindowsPageSaves}). */
public class AgvnWindowsPageSavesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File game, user, written;
    private final Set<String> others = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    @Before
    public void setUp() throws IOException {
        game = tmp.newFolder("game");
        user = tmp.newFolder("xuser");
        written = new File(game, "agvn-files");
    }

    private static void write(File f, String text) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private AgvnWindowsPageSaves saves(String index) {
        return new AgvnWindowsPageSaves(new File(game, index), user, () -> others);
    }

    @Test
    public void aTyranoGameWithSavesInFiles() throws Exception {
        write(new File(game, "index.html"), "");
        write(new File(game, "tyrano/libs.js"), "");
        write(new File(game, "data/system/Config.tjs"), ";System.title = x;\n;configSave=file\n");
        write(new File(game, "story_tyrano_data.sav"), "%7B%22t%22%3A%22%u1EEF%22%7D");
        write(new File(game, "other.sav"), "x");
        Map<String, String> windows = saves("index.html").read();
        assertEquals("{story_tyrano_data=%7B%22t%22%3A%22%u1EEF%22%7D}", windows.toString());
        assertEquals(windows, saves("index.html").toLight(windows, Collections.emptyMap(), 0, written));
        assertFalse(written.exists());

        windows.put("story_sf", "1");
        windows.put("story_tyrano_data", "new");
        windows.put("volume", "3");
        assertTrue(saves("index.html").write(windows, written));
        assertEquals("new", read(new File(game, "story_tyrano_data.sav")));
        assertEquals("1", read(new File(game, "story_sf.sav")));
        assertFalse(new File(game, "volume.sav").exists());
    }

    @Test
    public void anNwjsGameBothWays() throws Exception {
        write(new File(game, "package.json"), "{\"name\":\"sample\",\"main\":\"index.html\",\"window\":{}}");
        write(new File(game, "index.html"), "");
        assertTrue(saves("index.html").read().isEmpty());
        assertFalse("never opened on Windows", saves("index.html").write(Collections.singletonMap("a", "b"), written));
        AgvnChromeStoreTest.sample(new File(user, "AppData/Local/sample/User Data/Default/Local Storage/leveldb"));
        Map<String, String> windows = saves("index.html").read();
        assertEquals("two", windows.get("game_sf"));

        Map<String, String> light = new TreeMap<>(windows);
        light.put("game_sf", "three");
        light.put("agvn_fs:/save/one.json", "{}");
        light.put("agvn_fs:/save/two.bin", "\0agvn-b64:AAEC");
        light.put("agvn_fs:/index.html", "not over a file of the game");
        light.put("agvn_fs:/../out.txt", "x");
        write(new File(written, "save/three.txt"), "3");
        assertTrue(saves("index.html").write(light, written));
        windows.put("game_sf", "three");
        assertEquals("and no file among them", windows, saves("index.html").read());
        assertEquals("{}", read(new File(game, "save/one.json")));
        assertEquals("\0\1\2", read(new File(game, "save/two.bin")));
        assertEquals("3", read(new File(game, "save/three.txt")));
        assertEquals("", read(new File(game, "index.html")));
        assertFalse(new File(tmp.getRoot(), "out.txt").exists());

        // Windows then writes one of them: that one is read, the others as the page has them
        new File(game, "save/one.json").setLastModified(2_000_000);
        new File(game, "save/two.bin").setLastModified(500_000);
        Map<String, String> again = saves("index.html").toLight(windows, light, 1_000_000, written);
        assertFalse(again.containsKey("agvn_fs:/save/one.json"));
        assertTrue(again.containsKey("agvn_fs:/save/two.bin"));
        assertEquals("three", again.get("game_sf"));
    }

    @Test
    public void aProfileInTheGamesFolder() throws Exception {
        write(new File(game, "package.json"), "{\"name\":\"sample\",\"chromium-args\":\"--foo --user-data-dir='./data'\"}".replace("'./data'", "data"));
        AgvnChromeStoreTest.sample(new File(game, "data/Default/Local Storage/leveldb"));
        assertEquals(4, saves("index.html").read().size());
    }

    @Test
    public void theFilesOfAnElectronGamesMainScript() throws Exception {
        for (String f : new String[]{"Game.exe", "chrome_100_percent.pak", "v8_context_snapshot.bin"}) write(new File(game, f), "");
        write(new File(game, "resources/app/package.json"), "{\"name\":\"sample\",\"productName\":\"Sample Game\",\"main\":\"main.js\"}");
        write(new File(game, "resources/app/index.html"), "");
        File home = new File(user, "AppData/Roaming/Sample Game");
        write(new File(home, "saves/one.json"), "1");
        write(new File(home, "config.json"), "c");
        write(new File(home, "Preferences"), "Chromium's");
        write(new File(home, "GPUCache/data_0"), "Chromium's");
        write(new File(home, "Local Storage/leveldb/LOCK"), "");
        AgvnWindowsPageSaves saves = saves("resources/app/index.html");
        assertEquals("[AppData/Roaming/Sample Game/config.json, AppData/Roaming/Sample Game/saves/one.json]", saves.files().keySet().toString());
        Map<String, String> page = Collections.singletonMap("volume", "3");
        assertEquals("the page keeps what it has", page, saves.toLight(Collections.emptyMap(), page, 0, written));
        assertEquals("1", read(new File(written, "AppData/Roaming/Sample Game/saves/one.json")));

        write(new File(written, "AppData/Roaming/Sample Game/saves/one.json"), "2");
        assertTrue(saves.write(Collections.emptyMap(), written));
        assertEquals("2", read(new File(home, "saves/one.json")));
        assertEquals("1", read(new File(kept("windows", ""), "AppData/Roaming/Sample Game/saves/one.json")));
        write(new File(home, "saves/one.json"), "3");
        assertTrue(new File(home, "saves/one.json").setLastModified(System.currentTimeMillis() + 60_000));
        saves.toLight(Collections.emptyMap(), page, 0, written);
        assertEquals("the newest", "3", read(new File(written, "AppData/Roaming/Sample Game/saves/one.json")));
        assertEquals("2", read(new File(kept("light", ""), "AppData/Roaming/Sample Game/saves/one.json")));
    }

    /** What was kept of {@code side}'s saves before others took their place, the one there is. */
    private File kept(String side, String end) {
        String[] names = game.list((d, n) -> n.matches("agvn-" + side + "-save-[\\d-]+" + end));
        assertEquals(1, names.length);
        return new File(game, names[0]);
    }

    private void nwjsGame() throws IOException {
        write(new File(game, "package.json"), "{\"name\":\"sample\",\"main\":\"index.html\",\"window\":{}}");
        write(new File(game, "index.html"), "");
    }

    @Test
    public void aSaveWindowsWroteInTheGamesFolderIsNotLost() throws Exception {
        nwjsGame();
        File slot = new File(game, "save/slot1.json");
        write(slot, "10 hours");
        assertTrue(slot.setLastModified(2_000_000));
        Map<String, String> page = new TreeMap<>(Collections.singletonMap("agvn_fs:/save/slot1.json", "1 hour"));
        AgvnWindowsPageSaves saves = saves("index.html");
        assertTrue("no other save on Windows", saves.read().isEmpty() && saves.files().isEmpty());
        assertEquals("to Windows", AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 1_000_000, false));
        assertEquals("back, with the newer one there", AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 1_000_000, true));
        assertEquals("back, with the older one there", AgvnWindowsPageSaves.Step.NOTHING, saves.step(page, written, 3_000_000, true));
        assertTrue("and the newer one is read", saves.toLight(Collections.emptyMap(), page, 1_000_000, written).isEmpty());

        assertTrue(saves.write(page, written));
        assertEquals("1 hour", read(slot));
        assertEquals("10 hours", read(new File(kept("windows", ""), "save/slot1.json")));
        assertEquals("the same both ways", AgvnWindowsPageSaves.Step.NOTHING, saves.step(page, written, 1_000_000, false));
        assertEquals(AgvnWindowsPageSaves.Step.NOTHING, saves.step(page, written, 1_000_000, true));
        assertTrue(saves.write(page, written));
        kept("windows", "");
    }

    @Test
    public void aPageWithSavesAsksBeforeWindowsOnesChange() throws Exception {
        nwjsGame();
        Map<String, String> page = new TreeMap<>(Collections.singletonMap("game_sf", "10 hours"));
        assertEquals("nothing there", AgvnWindowsPageSaves.Step.MOVE, saves("index.html").step(page, written, 0, false));
        AgvnChromeStoreTest.sample(new File(user, "AppData/Local/sample/User Data/Default/Local Storage/leveldb"));
        AgvnWindowsPageSaves saves = saves("index.html");
        assertEquals(AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 0, false));
        assertEquals(AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 0, true));
        assertEquals("nothing here", AgvnWindowsPageSaves.Step.MOVE, saves.step(Collections.emptyMap(), written, 0, true));
        assertEquals(AgvnWindowsPageSaves.Step.NOTHING, saves.step(Collections.emptyMap(), written, 0, false));
        Map<String, String> was = saves.read();
        assertTrue(saves.write(page, written));
        assertEquals(was, AgvnPageData.read(kept("windows", "\\.json")));
        assertEquals("it has them now", AgvnWindowsPageSaves.Step.NOTHING, saves.step(page, written, 0, false));
    }

    /** An Electron game in {@code dir} with the name its tool gives every game. */
    private File electronGame(String dir, String more) throws IOException {
        File game = tmp.newFolder(dir);
        for (String f : new String[]{"Game.exe", "chrome_100_percent.pak", "v8_context_snapshot.bin"}) write(new File(game, f), "");
        write(new File(game, "resources/app/package.json"), "{\"name\":\"tool-runtime\",\"main\":\"main.js\"" + more + "}");
        write(new File(game, "resources/app/index.html"), "");
        return game;
    }

    private AgvnWindowsPageSaves of(File game, List<File> library) {
        return new AgvnWindowsPageSaves(new File(game, "resources/app/index.html"), user, () -> AgvnPageNames.others(game, true, library));
    }

    @Test
    public void twoGamesOfOneNameKeepTheirSavesApart() throws Exception {
        File a = electronGame("a", ""), b = electronGame("b", ""), c = electronGame("c", ",\"productName\":\"C\"");
        File home = new File(user, "AppData/Roaming/tool-runtime");
        AgvnChromeStoreTest.sample(new File(home, "Local Storage/leveldb"));
        write(new File(home, "saves/one.json"), "a's");
        List<File> library = Arrays.asList(a, b, c, tmp.newFolder("none"));
        assertEquals("alone with its name, twice in the library", 4, of(a, Arrays.asList(a, a, c)).read().size());

        AgvnWindowsPageSaves saves = of(b, library);
        File own = new File(b, "agvn-files");
        assertTrue(saves.shared);
        assertTrue("a's saves are not b's", saves.read().isEmpty() && saves.files().isEmpty());
        assertTrue(saves.toLight(saves.read(), Collections.emptyMap(), 0, own).isEmpty());
        assertFalse(own.exists());
        Map<String, String> page = new TreeMap<>(Collections.singletonMap("game_sf", "b's"));
        page.put("agvn_fs:/AppData/Roaming/tool-runtime/saves/one.json", "b's");
        assertFalse(saves.write(page, own));
        assertEquals("two", of(a, Collections.emptyList()).read().get("game_sf"));
        assertEquals("a's", read(new File(home, "saves/one.json")));

        assertFalse("it goes by a name of its own", of(c, library).shared);
        assertTrue("and what is under the tool's is not its", of(c, library).read().isEmpty());
    }

    @Test
    public void savesOfAPcPutInByThePlayer() throws Exception {
        AgvnSaveLocations.Location place = new AgvnSaveLocations.Location(game, AgvnHtmlStorePlace.ZIP, null);
        AgvnHtmlStoreFile.put(game, Collections.singletonMap("volume", "3"));
        new File(game, AgvnHtmlStoreFile.TAKE).delete();
        write(new File(game, "old_sf.sav"), "not picked now");
        write(new File(tmp.getRoot(), "in.sav"), "%7B%22a%22%3A%22\u00e9%22%7D");
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.add(new File(tmp.getRoot(), "in.sav"), new File(game, "story_tyrano_data.sav").getCanonicalFile());
            copy.finish(false);
            AgvnTyranoSav.into(place, copy);
        }
        assertTrue("the page takes them", new File(game, AgvnHtmlStoreFile.TAKE).isFile());
        assertEquals("{story_tyrano_data=%7B%22a%22%3A%22\u00e9%22%7D, volume=3}", AgvnPageData.read(new File(game, AgvnHtmlStoreFile.NAME)).toString());
        assertEquals("the file from before is kept", 1, game.list((d, n) -> n.matches("agvn-page-save-.*json")).length);
    }

    @Test
    public void whatAPageKeepsGoesThroughItsFile() throws Exception {
        Map<String, String> values = new TreeMap<>();
        values.put("a\"\\\n", "chữ \ud800 \ud83d\ude00 \u2028 \0");
        values.put("", "");
        File file = new File(game, "x.json");
        AgvnHtmlStoreFile.keep(file, values);
        assertEquals(values, AgvnPageData.read(file));
        assertTrue(AgvnPageData.read(new File(game, "none.json")).isEmpty());
    }
}
