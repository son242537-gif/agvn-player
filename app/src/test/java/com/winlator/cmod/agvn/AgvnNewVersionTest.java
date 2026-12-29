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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.zip.ZipFile;

/** "Đây là bản mới": what goes on with the new version, and when the old one may go ({@link AgvnOldVersion}). */
public class AgvnNewVersionTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File write(String path) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), path.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private File at(String path) {
        return new File(tmp.getRoot(), path);
    }

    @Test
    public void thePlayersSettingsGoOnAndTheFilesFactsDoNot() {
        Map<String, String> old = new HashMap<>(), gave = new HashMap<>();
        for (String[] e : new String[][]{{"screenSize", "1600x900"}, {"audioDriver", "alsa"}, {"controlsProfile", "9004"}, {"agvnControlsOwn", "9004"},
                {"favorite", "1"}, {"lastRunAt", "17"}, {"uuid", "old"}, {"agvnGameDir", "/a"}, {"agvnEngine", "UNITY"}, {"agvnRunner", "wine"}}) old.put(e[0], e[1]);
        gave.put("audioDriver", "alsa");
        Map<String, String> taken = AgvnNewVersion.taken(old, gave);
        assertEquals("1600x900", taken.get("screenSize"));
        assertFalse("the profile's: the new one's stands", taken.containsKey("audioDriver"));
        assertEquals("9004", taken.get("controlsProfile"));
        assertFalse("edited, it gets a key set of its own", taken.containsKey("agvnControlsOwn"));
        assertEquals("1", taken.get("favorite"));
        assertEquals("17", taken.get("lastRunAt"));
        assertEquals("the player knows its keys", "", taken.get(AgvnKeyCard.EXTRA));
        for (String key : new String[]{"uuid", "agvnGameDir", "agvnEngine", "agvnRunner"}) assertFalse(key, taken.containsKey(key));
    }

    @Test
    public void onWindowsWhenTheOldOneWasPutThere() throws Exception {
        File exe = write("new/Game.exe");
        assertTrue(AgvnNewVersion.toWindows("wine", "html", exe));
        assertFalse("never asked", AgvnNewVersion.toWindows(null, "html", exe));
        assertFalse(AgvnNewVersion.toWindows("html", "html", exe));
        assertFalse("runs there anyway", AgvnNewVersion.toWindows("wine", "", exe));
        assertFalse("nothing to run there", AgvnNewVersion.toWindows("wine", "html", at("new/Other.exe")));
        assertFalse(AgvnNewVersion.toWindows("wine", "html", write("new/index.html")));
    }

    @Test
    public void theLightKeysOfTheGamesFolder() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(tmp.getRoot());
        prefs.setLayout("/g/Rina 1", "{a}", 7);
        prefs.setKeysHidden("/g/Rina 1/www", true);
        prefs.setFastSpeed("/g/Rina 1", 4);
        prefs.setFastSpeed("/g/Rina 10", 8);
        prefs.setFastSpeed("/g/Rina 2", 2);
        prefs.setOpacity(0.5f);
        prefs.carry("/g/Rina 1", "/g/Rina 2");
        AgvnLightPrefs read = new AgvnLightPrefs(tmp.getRoot());
        assertEquals("{a}", read.layout("/g/Rina 2"));
        assertEquals(7, read.layoutBase("/g/Rina 2"));
        assertTrue(read.keysHidden("/g/Rina 2/www"));
        assertEquals("its own stays", 2, read.fastSpeed("/g/Rina 2"));
        assertEquals("the old version keeps its own", "{a}", read.layout("/g/Rina 1"));
        assertEquals(0, read.fastSpeed("/g/Rina 20"));
        assertEquals(0.5f, read.opacity(), 0);
    }

    @Test
    public void onlyThePlayersPictures() throws Exception {
        write("icons/A.user.png");
        write("icons/A.png");
        write("covers/A.png");
        write("banners/A.png");
        write("banners/A.png.agvn"); // the app made it, with the old name on it
        AgvnNamedFiles.pictures(tmp.getRoot(), "A", "B");
        assertTrue(at("icons/B.user.png").isFile());
        assertTrue(at("covers/B.png").isFile());
        assertFalse(at("icons/B.png").exists());
        assertFalse(at("banners/B.png").exists());
        assertTrue(at("covers/A.png").isFile());
    }

    @Test
    public void theLightGameRanWell() {
        Properties last = new Properties();
        last.setProperty(AgvnLightSession.STARTED, "1");
        assertFalse("still open, or killed", AgvnOldVersion.ranLight(last, AgvnOldVersion.PLAYED_MS));
        last.setProperty(AgvnLightSession.ENDED, "1");
        assertTrue(AgvnOldVersion.ranLight(last, AgvnOldVersion.PLAYED_MS));
        assertFalse("only looked at", AgvnOldVersion.ranLight(last, 30_000));
        last.setProperty(AgvnLightSession.ERROR, "x");
        assertFalse(AgvnOldVersion.ranLight(last, AgvnOldVersion.PLAYED_MS));
    }

    @Test
    public void aFolderIsDeletedOnlyWhenTheGameIsAloneInIt() throws Exception {
        write("phone/Download/Rina 1/Game.exe");
        write("phone/Download/Rina 10/Game.exe");
        write("phone/Game.exe");
        write("elsewhere/Rina/Game.exe");
        write("phone/Download/Mix/DCIM/IMG_20260102_101112.jpg");
        List<File> volumes = Collections.singletonList(at("phone")), none = Collections.emptyList();
        File old = at("phone/Download/Rina 1");
        assertTrue(AgvnOldFolder.alone(old, Arrays.asList(at("phone/Download/Rina 10"), null), volumes));
        assertFalse("the new version was unpacked into it", AgvnOldFolder.alone(old, Collections.singletonList(at("phone/Download/Rina 1/v2")), volumes));
        assertFalse("another card has it, under another case", AgvnOldFolder.alone(old, Collections.singletonList(at("phone/download/RINA 1")), volumes));
        assertFalse("it lies in another game's", AgvnOldFolder.alone(old, Collections.singletonList(at("phone/Download")), volumes));
        assertFalse("Download itself", AgvnOldFolder.alone(at("phone/Download"), none, volumes));
        assertFalse("the storage itself", AgvnOldFolder.alone(at("phone"), none, volumes));
        assertFalse("not on the shared storage", AgvnOldFolder.alone(at("elsewhere/Rina"), none, volumes));
        assertFalse("the player's photos are in it", AgvnOldFolder.alone(at("phone/Download/Mix"), none, volumes));
        assertFalse(AgvnOldFolder.alone(at("phone/Download/Gone"), none, volumes));
        assertFalse(AgvnOldFolder.alone(null, none, volumes));
        assertEquals("phone/Download/Rina 1/Game.exe".length(), AgvnOldFolder.size(old));
    }

    @Test
    public void theSavesInTheFolderAreKeptFirst() throws Exception {
        File old = at("Rina 1");
        write("Rina 1/save/1.rpgsave");
        write("Roaming/Rina/2.rpgsave");
        AgvnSaveLocations.Location in = new AgvnSaveLocations.Location(at("Rina 1/save"), "game/save", null);
        AgvnSaveLocations.Location out = new AgvnSaveLocations.Location(at("Roaming/Rina"), "profile/Rina", null);
        File zip = AgvnOldFolder.keepSaves(Arrays.asList(in, out), old, at("Saves/Rina 1"), "Rina 1");
        assertEquals(at("Saves/Rina 1"), zip.getParentFile());
        try (ZipFile z = new ZipFile(zip)) {
            assertTrue(z.stream().anyMatch(e -> e.getName().endsWith("1.rpgsave")));
            assertFalse("that one stays where it is", z.stream().anyMatch(e -> e.getName().endsWith("2.rpgsave")));
        }
        assertNull(AgvnOldFolder.keepSaves(Collections.singletonList(out), old, at("Saves/Rina 1"), "Rina 1"));
    }

    private static final List<AgvnSaveLocations.Location> NONE = Collections.emptyList();

    /** Known by its name alone: the only save of a game of no known engine went with the folder, and nothing was said. */
    @Test
    public void savesOfNoKnownEngineAreKeptToo() throws Exception {
        for (String file : new String[]{"save/1.dat", "SaveData/1.dat", "Game_Data/MySaves/a/1.dat", "Rina.sav", "bin/save01.bin", "User Data/Default/x"}) {
            File old = at(file.replace('/', '_'));
            write(old.getName() + "/Game.exe");
            assertEquals(AgvnOldFolder.Where.NOWHERE, AgvnOldFolder.where(AgvnOldFolder.places(NONE, old), old));
            write(old.getName() + "/" + file);
            List<AgvnSaveLocations.Location> places = AgvnOldFolder.places(AgvnSaveLocations.inGameFolder(old, "UNKNOWN"), old);
            assertEquals(file, AgvnOldFolder.Where.INSIDE, AgvnOldFolder.where(places, old));
            try (ZipFile z = new ZipFile(AgvnOldFolder.keepSaves(places, old, at("Saves/" + old.getName()), "Rina"))) {
                assertTrue(file, z.getEntry("game/" + file) != null);
                assertNull(z.getEntry("game/Game.exe"));
            }
        }
    }

    @Test
    public void aPlaceTheAppKnowsIsZippedOnce() throws Exception {
        File mv = at("Mv"), ace = at("Ace");
        write("Mv/www/save/file1.rpgsave");
        write("Ace/Save01.rvdata2");
        write("Ace/extra.sav");
        for (File old : new File[]{mv, ace}) {
            List<AgvnSaveLocations.Location> known = AgvnSaveLocations.inGameFolder(old, old == mv ? "RPGMAKER_MV" : "RPGMAKER");
            try (ZipFile z = new ZipFile(AgvnOldFolder.keepSaves(AgvnOldFolder.places(known, old), old, at("Saves/" + old.getName()), "x"))) {
                assertEquals("with the file that says it is an export", old == mv ? 2 : 3, z.size());
            }
        }
    }

    @Test
    public void theFolderIsNotOfferedWhenNoSaveWasFound() throws Exception {
        File old = at("Rina 1");
        write("Rina 1/Game.exe");
        write("LocalLow/Rina/Player.log");
        List<AgvnSaveLocations.Location> places = Collections.singletonList(new AgvnSaveLocations.Location(at("LocalLow/Rina"), "profile/Rina", null));
        assertEquals("a log is no save", AgvnOldFolder.Where.NOWHERE, AgvnOldFolder.where(places, old));
        write("LocalLow/Rina/1.es3");
        assertEquals(AgvnOldFolder.Where.ELSEWHERE, AgvnOldFolder.where(places, old));
        String code = AgvnGamePlaceTest.read("AgvnOldVersion");
        assertTrue(code.contains("folder = found != AgvnOldFolder.Where.NOWHERE ? dir : null;"));
        assertTrue(code.contains("keepSaves(AgvnOldFolder.places("));
        assertTrue("said when none was copied", AgvnGamePlaceTest.read("AgvnNewVersion").contains("R.string.agvn_nc_ver_no_saves"));
    }

    /** "Trang game" and the plugins turned off are kept by the address of the page, which a new folder changes. */
    @Test
    public void theChoicesOfThePageGoOn() {
        Map<String, Object> kept = new HashMap<>();
        kept.put("wrap.gold.agvn.game", true);
        kept.put("files.gold.agvn.game", false);
        kept.put("plugins.gold.agvn.game", Collections.singleton("A"));
        kept.put("main.gother.agvn.game", true);
        kept.put("files.gnew.agvn.game", true);
        Map<String, Object> more = AgvnNewVersion.choices(kept, "gold.agvn.game", "gnew.agvn.game");
        assertEquals("{plugins.gnew.agvn.game=[A], wrap.gnew.agvn.game=true}", new java.util.TreeMap<>(more).toString());
        assertTrue("one address", AgvnNewVersion.choices(kept, "gold.agvn.game", "gold.agvn.game").isEmpty());
    }
}
