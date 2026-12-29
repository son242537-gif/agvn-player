/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Where the file of a page game's saves is, for an export, an import and a new version of the game. */
public class AgvnHtmlStorePlaceTest extends AgvnHtmlStoreFixture {
    @Test
    public void aFolderThatCannotBeWrittenToHasItsFileInTheAppsFolder() throws Exception {
        File card = new File(tmp.getRoot(), "card/Vn"), own = new File(player, "web/Vn/agvn-page-save.json");
        Map<String, String> page = new TreeMap<>();
        play(card, page, "\"slot\"", "\"1\""); // no such folder: as one that is only read
        assertEquals(page, data(read(own)));
        assertTrue(card.mkdirs());
        AgvnHtmlStore store = open(card); // it can be written to now, and the page's storage is gone
        assertEquals(page, data(store.read(true)));
        store.taken(true);
        assertEquals(page, data(read(new File(card, "agvn-page-save.json"))));
    }

    private List<AgvnSaveLocations.Location> places(File index, boolean light) {
        List<AgvnSaveLocations.Location> places = new ArrayList<>();
        places.add(new AgvnSaveLocations.Location(tmp.getRoot(), "profile/AppData/Local/Vn", null));
        AgvnHtmlStorePlace.add(places, index, player, light);
        return places;
    }

    @Test
    public void thePlaceForExportAndImport() throws Exception {
        List<AgvnSaveLocations.Location> places = places(new File(game, "index.html"), true);
        assertEquals("web", places.get(0).zipPath);
        assertEquals(game, places.get(0).dir);
        assertTrue(places.get(0).takes("agvn-page-save.json"));
        assertFalse(places.get(0).takes("index.html")); // the rest of the game's folder is no save
        assertTrue(AgvnSaveLocations.known(places, true));
        places = places(new File(game, "index.html"), false); // on Windows its saves are the ones there
        assertEquals("web", places.get(1).zipPath);
        assertTrue(AgvnSaveLocations.known(places, false));
        assertFalse(AgvnSaveLocations.known(places.subList(1, 2), false));
        assertEquals(1, places(null, true).size()); // no page game

        // RPG Maker's page in an Electron game: its saves are files already, in its own folder
        File app = new File(game, "resources/app");
        write(new File(app, "package.json"), "{}");
        write(new File(app, "js/rmmz_core.js"), "");
        AgvnSaveLocations.Location mz = places(new File(app, "index.html"), true).get(0);
        assertEquals("game/resources/app/save", mz.zipPath);
        assertEquals(new File(app, "save"), mz.dir);
    }

    /** Its card may know no engine: the page and what keeps its saves went to different folders, and a delete took them unseen. */
    @Test
    public void unpackedPagesOfRpgMakerHaveTheirSavesWhereThePageWritesThem() throws Exception {
        for (String www : new String[]{"www/", ""}) {
            File dir = tmp.newFolder("Mv" + www.length()), index = new File(dir, "agvn-web/" + www + "index.html");
            write(index, "");
            write(new File(dir, "agvn-web/" + www + "js/rpg_core.js"), "");
            for (boolean light : new boolean[]{true, false}) {
                AgvnSaveLocations.Location place = places(index, light).get(light ? 0 : 1);
                assertTrue(new AgvnHtmlSaves(index.getParentFile()).write("file1.rpgsave", "1"));
                assertEquals(new File(dir, www + "save"), place.dir);
                assertTrue(new File(place.dir, "file1.rpgsave").delete());
                assertEquals("game/" + www + "save", place.zipPath);
                AgvnSaveLocations.Location known = AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV").get(0);
                assertEquals("as with a card that knows it", known.dir + known.zipPath, place.dir + place.zipPath);
            }
        }
        assertTrue("a card that follows its game learns of them", AgvnGamePlaceTest.read("AgvnMovedCard").contains("AgvnWebPackCard.refresh(now, dir)"));
    }

    private AgvnSavePutBack game(File dir) {
        AgvnSaveOwners alone = new AgvnSaveOwners(new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList());
        List<AgvnSaveLocations.Location> places = new ArrayList<>();
        AgvnHtmlStorePlace.add(places, new File(dir, "index.html"), player, true);
        AgvnSavePutBack game = new AgvnSavePutBack("Vn", places, alone, tmp.getRoot(), new File(tmp.getRoot(), "user.reg"), null);
        game.light = true;
        return game;
    }

    /** "Xóa save, chơi lại từ đầu": the page would write its saves to the file again, so it is to have nothing either. */
    @Test
    public void savesDeletedLeaveThePageToo() throws Exception {
        play(game, new TreeMap<>(), "\"slot\"", "\"1\"");
        File zip = new File(tmp.getRoot(), "Vn_truoc-khi-xoa_20261229-010203.zip"), reg = new File(tmp.getRoot(), "user.reg");
        AgvnSaveSet saves = new AgvnSaveSet("Vn", game(game).places, tmp.getRoot(), null, reg, null);
        assertTrue(saves.known && !saves.isEmpty());
        assertTrue(AgvnSaveReset.erase(saves, zip, () -> saves, reg, null));
        assertFalse(file.exists());
        assertEquals("{\"data\":{}}", open(game).read(false));
        // on Windows the game has other saves, which the app does not know: the file is none to delete
        List<AgvnSaveLocations.Location> windows = new ArrayList<>();
        AgvnHtmlStorePlace.add(windows, new File(game, "index.html"), player, false);
        assertFalse(new AgvnSaveSet("Vn", windows, tmp.getRoot(), null, reg, null).known);
    }

    @Test
    public void anExportGoesToAnotherPhone() throws Exception {
        Map<String, String> page = new TreeMap<>();
        play(game, page, "\"slot\"", "\"1\"");
        File zip = new File(tmp.getRoot(), "Vn_save_20261229-010203.zip"), kept = new File(tmp.getRoot(), "kept.zip");
        assertEquals(1, AgvnSaveTransfer.export(game(game).places, Collections.emptyList(), "Vn", zip));
        assertEquals(Arrays.asList("agvn-save.txt", "web/agvn-page-save.json"), AgvnSaveTransfer.names(AgvnSaveTransfer.file(zip)));

        assertEquals(0, game(game).run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept)); // it has these
        assertFalse(mark.exists());
        File there = tmp.newFolder("phone 2", "Vn");
        Map<String, String> played = new TreeMap<>();
        last = AgvnHtmlStoreFile.NONE;
        play(there, played, "\"slot\"", "\"played there\"");
        AgvnSavePutBack to = game(there);
        assertEquals(1, to.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept));
        assertTrue(to.found);
        assertFalse(to.lightOnly);
        play(there, played, "\"slot 2\"", "\"2\"");
        assertEquals("\"1\"", played.get("\"slot\""));
        assertEquals(1, there.list().length);

        assertEquals(1, game(there).restore(kept, new File(tmp.getRoot(), "again.zip"))); // and back
        play(there, played, "\"slot 2\"", "\"2\"");
        assertEquals("\"played there\"", played.get("\"slot\""));

        AgvnSavePutBack windows = game(there); // it runs on Windows now, which does not read the file: the player is told
        windows.light = false;
        assertEquals(1, windows.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept));
        assertTrue(windows.lightOnly);
    }

    @Test
    public void aNewVersionInAnotherFolderHasTheSaves() throws Exception {
        play(game, new TreeMap<>(), "\"slot\"", "\"1\"");
        File next = tmp.newFolder("Vn v2");
        assertEquals(1, AgvnGameVersions.copyFolderSaves(game(game).places, game(next).places));
        Map<String, String> page = new TreeMap<>();
        last = AgvnHtmlStoreFile.NONE;
        play(next, page, "\"slot 2\"", "\"2\"");
        assertEquals(2, page.size());
        assertEquals(1, next.list().length);
        assertEquals(0, AgvnGameVersions.copyFolderSaves(game(game).places, game(next).places)); // it has its own now
    }

    private File electron(String name) throws Exception {
        File dir = tmp.newFolder(name), app = new File(dir, "resources/app");
        write(new File(app, "package.json"), "{\"main\":\"main.js\"}");
        write(new File(app, "main.js"), "win.loadFile('index.html')");
        write(new File(app, "index.html"), "<html></html>");
        return dir;
    }

    @Test
    public void anElectronGamesNewVersionHasThemThoughItStartsOnWindows() throws Exception {
        File old = electron("Vn 1.0"), next = electron("Vn 1.1"), exe = new File(next, "Vn.exe");
        play(old, new TreeMap<>(), "\"slot\"", "\"1\"");
        List<AgvnSaveLocations.Location> from = new ArrayList<>(), to = new ArrayList<>();
        AgvnHtmlStorePlace.add(from, new File(old, "resources/app/index.html"), player, true);
        // "Thêm game" puts it on Windows; what "Cách chạy" offers has its page (AgvnHtmlStorePlace.addNext)
        assertNull(AgvnRunMode.atImport(AgvnProfile.defaultFor("Vn"), GameExeResolver.Engine.UNKNOWN, next, exe, null));
        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, GameExeResolver.Engine.UNKNOWN, next, exe);
        AgvnHtmlStorePlace.add(to, new File(light.index), player, false);
        assertFalse(AgvnRenpySaves.any(to));
        assertEquals(1, AgvnGameVersions.copyFolderSaves(from, to));
        assertTrue(AgvnRenpySaves.any(to)); // the player is told to put it on "Chạy nhẹ"
        assertTrue(new File(next, "agvn-page-save.json").isFile());
        Map<String, String> page = new TreeMap<>();
        last = AgvnHtmlStoreFile.NONE;
        play(next, page, "\"slot 2\"", "\"2\"");
        assertEquals("\"1\"", page.get("\"slot\""));
    }

    /** Vn on Windows, of whose saves no more is known than {@code places}. */
    private AgvnSavePutBack windows(List<AgvnSaveLocations.Location> places) {
        AgvnSaveOwners alone = new AgvnSaveOwners(new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList());
        return new AgvnSavePutBack("Vn", places, alone, tmp.getRoot(), new File(tmp.getRoot(), "user.reg"), null);
    }

    @Test
    public void onWindowsThePageIsNoPlaceTheGameReads() throws Exception {
        List<AgvnSaveLocations.Location> page = new ArrayList<>(), roaming = new ArrayList<>();
        AgvnHtmlStorePlace.add(page, new File(game, "index.html"), player, false);
        File save = new File(tmp.getRoot(), "AppData/Roaming/Vn/slot.sav"), other = new File(tmp.getRoot(), "Documents/x/a.sav");
        roaming.add(new AgvnSaveLocations.Location(save.getParentFile(), "profile/AppData/Roaming/Vn", null));
        roaming.add(new AgvnSaveLocations.Location(other.getParentFile(), "profile/Documents/x", null));
        write(save, "1");
        write(other, "1");
        File zip = new File(tmp.getRoot(), "Vn_save_20261229-010203.zip"), kept = new File(tmp.getRoot(), "kept.zip");
        AgvnSaveTransfer.export(roaming, Collections.emptyList(), "Vn", zip);
        write(save, "2");
        write(other, "2");
        assertTrue(save.setLastModified(1_700_000_000_000L) && other.setLastModified(1_700_000_500_000L));
        for (List<AgvnSaveLocations.Location> places : Arrays.asList(Collections.<AgvnSaveLocations.Location>emptyList(), page))
            assertEquals(1_700_000_500_000L, windows(places).lastPlayed(zip)); // whose it is no one knows: it may be this game's
        AgvnSavePutBack back = windows(page);
        assertEquals(2, back.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept));
        assertTrue(back.found); // where a Windows game of this name reads them
        assertFalse(back.lightOnly);

        // an Electron game that was never on "Chạy nhẹ" on this phone has no place for a page's file: nothing comes, and why
        write(file, text(1, "\"slot\":\"1\""));
        AgvnSaveTransfer.export(page, Collections.emptyList(), "Vn", zip);
        back = windows(Collections.emptyList());
        assertEquals(0, back.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept));
        assertTrue(back.lightOnly);
        AgvnSaveTransfer.export(page, Collections.emptyList(), "Another", zip); // another game's, picked by mistake
        back = windows(Collections.emptyList());
        assertEquals(0, back.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), kept));
        assertFalse(back.lightOnly);
    }
}
