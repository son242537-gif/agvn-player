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

/** Which files of a page game go to Windows and back ({@link AgvnPagePaths}), also of one whose pages the app unpacked. */
public class AgvnPagePathsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File game, user, written;

    @Before
    public void setUp() throws IOException {
        game = tmp.newFolder("game");
        user = tmp.newFolder("xuser");
        written = new File(game, "agvn-files");
    }

    private static File write(File f, String text) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static Map<String, String> page(String... all) {
        Map<String, String> page = new TreeMap<>();
        for (int i = 0; i < all.length; i += 2) page.put(all[i], all[i + 1]);
        return page;
    }

    /** An NW.js game whose pages the app unpacked from beside, or out of, its exe. */
    private static void packed(File game) throws IOException {
        write(new File(game, "Game.exe"), "");
        write(new File(game, "agvn-web/package.json"), "{\"name\":\"sample\",\"main\":\"index.html\"}");
        write(new File(game, "agvn-web/index.html"), "");
    }

    private AgvnWindowsPageSaves of(File game, String index, List<File> library) {
        return new AgvnWindowsPageSaves(new File(game, index), user, () -> AgvnPageNames.others(game, false, library));
    }

    @Test
    public void anUnpackedGameHasItsNameAndItsWindowsSaves() throws Exception {
        packed(game);
        AgvnChromeStoreTest.sample(new File(user, "AppData/Local/sample/User Data/Default/Local Storage/leveldb"));
        AgvnWindowsPageSaves saves = of(game, "agvn-web/index.html", Collections.emptyList());
        assertEquals("two", saves.read().get("game_sf"));
        assertEquals("its first start here", "two", saves.first(written).get("game_sf"));
        assertEquals(AgvnWindowsPageSaves.Step.ASK, saves.step(page("game_sf", "three"), written, 0, false));
        assertTrue("it was opened there", saves.write(page("game_sf", "three"), written));
        assertEquals("three", saves.read().get("game_sf"));

        File other = tmp.newFolder("other");
        packed(other);
        assertEquals("[sample]", AgvnPageNames.others(other, false, Arrays.asList(game, other)).toString());
        assertTrue("another game of that name takes none", of(other, "agvn-web/index.html", Arrays.asList(game, other)).read().isEmpty());
    }

    @Test
    public void anUnpackedGamesFilesAreBesideItsExe() throws Exception {
        packed(game);
        File slot = write(new File(game, "save/slot1.json"), "10 hours");
        assertTrue(slot.setLastModified(2_000_000));
        Map<String, String> page = page("agvn_fs:/save/slot1.json", "1 hour", "agvn_fs:/save/slot2.json", "2", "agvn_fs:/index.html", "no save");
        AgvnWindowsPageSaves saves = of(game, "agvn-web/index.html", Collections.emptyList());
        assertEquals("the newer one there is seen", AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 1_000_000, true));
        assertFalse("and read where it is", saves.toLight(Collections.emptyMap(), page, 1_000_000, written).containsKey("agvn_fs:/save/slot1.json"));
        assertFalse(written.exists());
        assertTrue(saves.write(page, written));
        assertEquals("1 hour", read(slot));
        assertEquals("2", read(new File(game, "save/slot2.json")));
        assertFalse(new File(game, "agvn-web/save").exists());
        assertFalse(new File(game, "index.html").exists());
        assertEquals("", read(new File(game, "agvn-web/index.html")));
        String[] kept = game.list((d, n) -> n.startsWith("agvn-windows-save-"));
        assertEquals("10 hours", read(new File(game, kept[0] + "/save/slot1.json")));
    }

    /** The page reads its own folder before the exe's: a newer save beside the exe would not be seen there. */
    @Test
    public void aSaveBehindOneThatCamePackedIsTaken() throws Exception {
        packed(game);
        write(new File(game, "agvn-web/save/slot1.json"), "packed");
        assertTrue(write(new File(game, "save/slot1.json"), "newer").setLastModified(2_000_000));
        Map<String, String> page = page("agvn_fs:/save/slot1.json", "older");
        assertTrue(of(game, "agvn-web/index.html", Collections.emptyList()).toLight(Collections.emptyMap(), page, 1_000_000, written).isEmpty());
        assertEquals("newer", read(new File(written, "save/slot1.json")));
    }

    @Test
    public void aSaveIsKnownByItsOwnNameToo() throws Exception {
        write(new File(game, "package.json"), "{\"name\":\"sample\",\"window\":{}}");
        write(new File(game, "index.html"), "");
        Map<String, String> page = page("agvn_fs:/save.dat", "1", "agvn_fs:/data/autosave1.json", "1", "agvn_fs:/data/progress.json", "1");
        AgvnWindowsPageSaves saves = of(game, "index.html", Collections.emptyList());
        assertTrue(saves.write(page, written));
        assertFalse("all of it is there", saves.leaves(page, written, 0, false));
        page.replaceAll((path, text) -> "2");
        assertEquals("a second trip", AgvnWindowsPageSaves.Step.ASK, saves.step(page, written, 0, false));
        assertTrue(saves.write(page, written));
        assertEquals("2", read(new File(game, "save.dat")));
        assertEquals("2", read(new File(game, "data/autosave1.json")));
        assertEquals("may be the game's own", "1", read(new File(game, "data/progress.json")));
        assertTrue("which the player is told", saves.leaves(page, written, 0, false));

        long now = System.currentTimeMillis();
        for (String f : new String[]{"save.dat", "data/progress.json"}) assertTrue(write(new File(game, f), "3").setLastModified(now + 60_000));
        assertTrue("back: a newer one there stays there", saves.leaves(page, written, now, true));
        assertFalse("an older one is no loss", saves.leaves(page, written, now + 120_000, true));
        assertEquals("[agvn_fs:/data/autosave1.json, agvn_fs:/data/progress.json]",
                saves.toLight(Collections.emptyMap(), page, now, written).keySet().toString());
    }

    @Test
    public void whatIsNoSaveIsNotWrittenOver() throws Exception {
        for (String f : new String[]{"js/save.js", "save/index.html", "data/actors.json", "data/save1.json"}) write(new File(game, f), "");
        AgvnPagePaths paths = new AgvnPagePaths(game, game, user, false, Collections.emptySet());
        for (String f : new String[]{"/js/save.js", "/save/index.html", "/data/actors.json", "/data", "/save/../../x"}) assertNull(f, paths.of(f));
        assertEquals(new File(game, "data/save1.json"), paths.of("/data/save1.json"));
        assertEquals("nothing is there", new File(game, "js/new.js"), paths.of("/js/new.js"));
    }

    /** To a page of NW.js too the user folder is '/' (os.homedir()): its saves there went into the game's folder. */
    @Test
    public void whatThePageMeansByTheUserFolderIsThere() throws Exception {
        AgvnPagePaths paths = new AgvnPagePaths(game, game, user, false, new TreeSet<>(Collections.singleton("other")));
        assertEquals(new File(user, "Documents/sample/one.json"), paths.of("/Documents/sample/one.json"));
        assertNull("another game's", paths.of("/Saved Games/other/one.json"));
        assertNull("nobody knows", paths.of("/.sample/one.json"));
        assertEquals("a new folder of the game's", new File(game, "sample/one.json"), paths.of("/sample/one.json"));
        write(new File(user, "sample/two.json"), "");
        assertEquals("the user's, who has one", new File(user, "sample/one.json"), paths.of("/sample/one.json"));
        write(new File(game, "Documents/readme.txt"), "");
        assertNull("the game has one of that name", paths.of("/Documents/sample/one.json"));
        AgvnPageWritten own = new AgvnPageWritten(page("agvn_fs:/Documents/sample/one.json", "1"), written, 1_000_000);
        assertTrue("told", paths.leaves(own, false));
        assertFalse("nothing is there to miss", paths.leaves(own, true));
        write(new File(user, "Documents/sample/one.json"), "2");
        assertTrue("a newer one is", paths.leaves(own, true));
    }

    /** '/' is the page's folder and the exe's (process.cwd(), execPath), which are two for Electron. */
    @Test
    public void whatWindowsHasTellsWhichFolderAnElectronPageMeans() throws Exception {
        File app = new File(game, "resources/app");
        write(new File(app, "index.html"), "");
        AgvnPagePaths paths = new AgvnPagePaths(game, app, user, true, Collections.emptySet());
        assertNull("either", paths.of("/save/one.json"));
        assertTrue("told", paths.leaves(new AgvnPageWritten(page("agvn_fs:/save/one.json", "1"), written, 0), false));
        write(new File(game, "save/two.json"), "");
        assertEquals(new File(game, "save/one.json"), paths.of("/save/one.json"));
        assertFalse("the page looks in its own folder", paths.reads("/save/one.json", new File(game, "save/one.json")));
        write(new File(app, "save/one.json"), "");
        assertEquals(new File(app, "save/one.json"), paths.of("/save/one.json"));
        assertNull("both have the folder", paths.of("/save/three.json"));

        AgvnPagePaths packed = new AgvnPagePaths(game, new File(game, "resources/app.asar"), user, true, Collections.emptySet());
        assertEquals("no archive is written to", new File(game, "save/one.json"), packed.of("/save/one.json"));
        assertNull(packed.of("/other/one.json"));

        AgvnPagePaths www = new AgvnPagePaths(game, new File(game, "www"), user, false, Collections.emptySet());
        assertEquals("NW.js: the exe's, where it saved", new File(game, "save/one.json"), www.of("/save/one.json"));
        assertEquals("else the page's", new File(game, "www/data/one.json"), www.of("/data/one.json"));
    }

    /** The phone's own storage knows "save" from "Save", Windows does not: of two folders it saw one. Tells on Linux only. */
    @Test
    public void aFolderIsFoundInAnyCase() throws Exception {
        write(new File(game, "Save/Old/two.json"), "");
        AgvnPagePaths paths = new AgvnPagePaths(game, game, user, false, Collections.emptySet());
        assertEquals(new File(game, "Save/Old/new/one.json").getCanonicalPath(), paths.of("/save/old/new/one.json").getCanonicalPath());
        write(new File(user, "Documents/Sample/two.json"), "");
        assertEquals(new File(user, "Documents/Sample/one.json").getCanonicalPath(), paths.of("/Documents/sample/one.json").getCanonicalPath());
    }

    @Test
    public void theDocumentsOfAnElectronGamesMainScriptAreTheUsers() throws Exception {
        for (String f : new String[]{"Game.exe", "chrome_100_percent.pak", "v8_context_snapshot.bin"}) write(new File(game, f), "");
        write(new File(game, "resources/app/package.json"), "{\"name\":\"sample\",\"main\":\"main.js\"}");
        write(new File(game, "resources/app/index.html"), "");
        AgvnWindowsPageSaves saves = of(game, "resources/app/index.html", Collections.emptyList());
        Map<String, String> page = page("agvn_fs:/Documents/sample/one.txt", "1");
        assertTrue(saves.write(page, written));
        File there = new File(user, "Documents/sample/one.txt");
        assertEquals("1", read(there));
        assertFalse(new File(game, "resources/app/Documents").exists());
        assertTrue(write(there, "2").setLastModified(2_000_000));
        assertTrue(saves.toLight(Collections.emptyMap(), page, 1_000_000, written).isEmpty());
        assertEquals("the page finds it only so", "2", read(new File(written, "Documents/sample/one.txt")));

        Set<String> taken = new TreeSet<>(Collections.singleton("sample"));
        AgvnPagePaths paths = new AgvnPagePaths(game, new File(game, "resources/app"), user, true, taken);
        assertNull("another game's", paths.of("/Documents/sample/one.txt"));
        assertNull(paths.of("/AppData/Roaming/sample/one.txt"));
        assertEquals(new File(user, "Documents/mine/one.txt"), paths.of("/Documents/mine/one.txt"));
    }

    /** "Không mang" was picked, and the page has files but nothing in its storage: its start took the Windows saves all the same. */
    @Test
    public void theFirstStartLeavesWhatThePlayerLeft() throws Exception {
        write(new File(game, "package.json"), "{\"name\":\"sample\",\"window\":{}}");
        write(new File(game, "index.html"), "");
        assertTrue(write(new File(game, "save/one.json"), "Windows").setLastModified(System.currentTimeMillis() + 60_000));
        write(new File(written, "save/one.json"), "here");
        AgvnChromeStoreTest.sample(new File(user, "AppData/Local/sample/User Data/Default/Local Storage/leveldb"));
        AgvnWindowsPageSaves saves = of(game, "index.html", Collections.emptyList());
        assertTrue(saves.first(written).isEmpty());
        assertEquals("here", read(new File(written, "save/one.json")));
        assertEquals("nothing here", "two", saves.first(new File(game, "none")).get("game_sf"));
    }
}
