/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/** "Thêm tất cả" takes only what a tap would add without a word, and the list knows what was added. */
public class AgvnAddAllTest {
    private static final AgvnProfileCatalog NONE = AgvnProfileCatalog.EMPTY;
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File file(String path, String text) throws IOException {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private void game(String folder, String... files) throws IOException {
        for (String name : files) file("AGVN/" + folder + "/" + name, "x");
    }

    /** "Chưa thêm", as {@link AgvnImportEntry#build} makes it of what the scanner finds in AGVN. */
    private List<AgvnImportEntry> listed() {
        List<AgvnImportEntry> rows = new ArrayList<>();
        for (File dir : AgvnGameScanner.scan(Collections.singletonList(new AgvnGameScanner.Root(new File(tmp.getRoot(), "AGVN"), 4)))) {
            GameExeResolver.Engine engine = GameExeResolver.detectEngine(dir);
            boolean profile = AgvnGameImporter.profileFor(dir, NONE, new HashMap<>()) != null;
            List<String> games = profile ? Collections.emptyList() : GameExeResolver.gameExes(dir, engine);
            for (String variant : games.size() > 1 ? games : Collections.<String>singletonList(null)) {
                AgvnImportEntry row = new AgvnImportEntry(dir, AgvnGameTitle.pretty(dir.getName()), "", profile, null, engine, null, variant);
                row.sure = variant == null && AgvnImportEntry.sure(dir, engine, profile);
                rows.add(row);
            }
        }
        AgvnImportEntry.sort(rows);
        return rows;
    }

    private static List<String> names(List<AgvnGameImporter.Candidate> games) {
        List<String> names = new ArrayList<>();
        for (AgvnGameImporter.Candidate c : games) names.add(c.profile.name);
        return names;
    }

    @Test
    public void tenGamesGoInAtOnce() throws Exception {
        game("An", "An.exe", "UnityPlayer.dll", "An_Data/globalgamemanagers", "An_Data/level0");
        game("Body", "Game.exe", "Game.ini", "Game.rgss3a");
        game("Chim", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "RPG_RT.ini");
        game("Dao", "Game.exe", "Config.exe", "Data.wolf");
        game("Em", "game.exe", "data.dts", "runtime.rts");
        game("Gio", "Gio.exe", "data.win");
        game("Hoa", "Hoa.exe", "renpy/x", "lib/windows-i686/x", "game/script.rpa");
        file("AGVN/In/package.json", "{\"name\":\"in\",\"main\":\"index.html\",\"window\":{}}");
        game("In", "index.html");
        game("Khoa", "Khoa.exe", "x.dll");
        file("AGVN/Khoa/agvn-profile.json", "{\"schemaVersion\":1,\"name\":\"Khóa Học\",\"exe\":\"Khoa.exe\"}");
        game("Lan", "Clean.exe", "Engine/x", "Clean/Binaries/Win64/Clean-Win64-Shipping.exe", "Clean/Content/x");
        List<AgvnGameImporter.Candidate> games = AgvnAddAll.plain(listed(), NONE, Collections.emptyList());
        assertEquals(Arrays.asList("An", "Body", "Chim", "Dao", "Em", "Gio", "Hoa", "In", "Khóa Học", "Lan"), names(games));
        for (AgvnGameImporter.Candidate c : games) assertNull("the folder's own game", c.variant);
    }

    @Test
    public void whatNeedsALookOfItsOwnStaysInTheList() throws Exception {
        game("Tot", "Game.exe", "Game.ini", "Game.rgss3a");
        game("Rina v1.1", "Game.exe", "Game.ini", "Game.rgss3a");
        game("Rina v1.2 VietHoa", "Rina.exe", "Data.wolf");
        game("Đường Về", "Game.exe", "Data.wolf");
        game("Cut", "Cut.exe", "Cut.wolf");
        file("AGVN/Cut/Cut.wolf", "");
        game("Phim", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/mo dau.avi"); // "Chạy nhẹ" skips it: asked about
        game("Tool", "tool.exe", "x.dll");
        game("Collection", "one.exe", "two.exe", "x.dll");
        file("AGVN/Sai/agvn-profile.json", "{\"schemaVersion\":1,\"name\":\"Sai\",\"env\":{\"A B\":\"1\"}}");
        game("Sai", "Sai.exe", "x.dll");
        file("AGVN/Goi/agvn-profile.json", "{\"schemaVersion\":1,\"name\":\"Goi\",\"exe\":\"Goi.exe\"}");
        game("Goi", "Goi.exe", "x.dll"); // its pages are packed: "Thêm game" asks whether to unpack them
        Files.write(new File(tmp.getRoot(), "AGVN/Goi/package.nw").toPath(), AgvnWebPackTest.zip(AgvnWebPackTest.MV));
        file("AGVN/Thieu/agvn-profile.json", "{\"schemaVersion\":1,\"name\":\"Thieu\",\"exe\":\"None.exe\"}");
        List<AgvnImportEntry> rows = listed();
        assertEquals("a row for each, two for the collection", 12, rows.size());
        List<AgvnAddAll.Game> library = Collections.singletonList(new AgvnAddAll.Game("Duong Ve 1.0", new File("/x/Game.exe")));
        assertEquals(Collections.singletonList("Tot"), names(AgvnAddAll.plain(rows, NONE, library)));

        AgvnImportEntry tot = rows.stream().filter(r -> r.title.equals("Tot")).findFirst().get();
        AgvnImportEntry has = new AgvnImportEntry(tot.dir, tot.title, "", false, null, tot.engine,
                new AgvnLibraryIndex.Existing(null, "Tot", "", ""), null);
        has.sure = true;
        assertTrue("added already", AgvnAddAll.plain(Collections.singletonList(has), NONE, Collections.emptyList()).isEmpty());
    }

    /** Unity keeps saves by company and product: two such games share them, whatever their folders are called. */
    @Test
    public void unityGamesAreTheSameByTheirOwnNames() throws Exception {
        for (String name : new String[]{"Alpha", "Beta", "Gamma"}) game(name, name + ".exe", "UnityPlayer.dll", name + "_Data/globalgamemanagers", name + "_Data/level0");
        file("AGVN/Alpha/Alpha_Data/app.info", "Studio\nHoa");
        file("AGVN/Beta/Beta_Data/app.info", "studio\nhoa");
        file("AGVN/Gamma/Gamma_Data/app.info", "Studio\nLan");
        assertEquals(Collections.singletonList("Gamma"), names(AgvnAddAll.plain(listed(), NONE, Collections.emptyList())));
        File card = new File(tmp.getRoot(), "AGVN/Gamma/Gamma.exe");
        assertTrue(AgvnAddAll.plain(listed(), NONE, Collections.singletonList(new AgvnAddAll.Game("My name for it", card))).isEmpty());
        AgvnAddAll.Game nameless = new AgvnAddAll.Game("", new File("/x/a.exe"));
        assertFalse("no title says nothing", nameless.twin(new AgvnAddAll.Game("", new File("/x/b.exe"))));
    }

    @Test
    public void theListShowsWhatWasAddedWithoutAnotherSearch() {
        String root = "/storage/emulated/0/AGVN/"; // as on the phone
        AgvnLibraryIndex.Existing old = new AgvnLibraryIndex.Existing(null, "C", "", ""), now = new AgvnLibraryIndex.Existing(null, "A", "wine", "");
        now.chosen = "Vi.exe";
        AgvnImportEntry a = row(root + "A", null), b = row(root + "B", null), c = row(root + "C", old);
        a.sure = true;
        b.unsure = true;
        AgvnLibraryIndex library = new AgvnLibraryIndex(Collections.emptyList());
        library.add(root + "C", "\"" + root + "C/Game.exe\"", old);
        library.add(root + "A", "\"" + root + "A/Vi.exe\"", now);
        List<AgvnImportEntry> rows = AgvnAdded.marked(Arrays.asList(a, b, c), library);
        assertEquals("B is what is left to add", Arrays.asList(b.key, a.key, c.key), Arrays.asList(rows.get(0).key, rows.get(1).key, rows.get(2).key));
        assertTrue(rows.get(0).unsure && rows.get(0).existing == null && !rows.get(0).sure);
        assertSame(now, rows.get(1).existing);
        assertEquals("\"Cập nhật\" keeps the exe chosen", "Vi.exe", rows.get(1).chosen);
        assertTrue(rows.get(1).sure);
        assertSame(old, rows.get(2).existing);
        assertNull("the rows on the screen are not changed under it", a.existing);
    }

    /** The library cannot be opened while the app is out of sight, where such work may well end: that closed the app. */
    @Test
    public void whatEndsInTheBackgroundOpensNoLibraryThere() throws Exception {
        for (String name : new String[]{"AgvnImportDialog", "AgvnMovedGame"}) {
            String code = AgvnGamePlaceTest.read(name);
            assertTrue(name, code.contains("AgvnProfileUpdate.reload(a"));
            assertFalse(name, code.contains("navigateToMainDestination"));
        }
        assertTrue(AgvnGamePlaceTest.read("AgvnProfileUpdate").contains("isStateSaved()) return false;"));
    }

    private static AgvnImportEntry row(String dir, AgvnLibraryIndex.Existing existing) {
        File folder = new File(dir);
        return new AgvnImportEntry(folder, folder.getName(), "", false, null, GameExeResolver.Engine.WOLFRPG, existing, null);
    }

    @Test
    public void eachWayOfAddingGoesThroughTheImporterAndCanGoOn() throws Exception {
        String all = AgvnGamePlaceTest.read("AgvnAddAll"), dialog = AgvnGamePlaceTest.read("AgvnImportDialog");
        assertTrue(all.contains("AgvnImportDialog.add(a, c, tier, null, "));
        assertTrue(dialog.contains("AgvnGameImporter.importGame(ctx, container, candidate, tier)"));
        int box = dialog.indexOf("added.tell(activity, onImported);");
        assertTrue("only a new game has the box", box > dialog.indexOf("if (existing == null) {") && box < dialog.indexOf("Toast.makeText"));
        assertTrue(AgvnGamePlaceTest.read("AgvnImportEntry").contains("row.sure = sure(dir, engine, hasProfile);"));
        String host = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnAddGameHost.kt").toPath()), StandardCharsets.UTF_8);
        for (String way : new String[]{"AgvnUnpackFlow.run(activity, archive, screen)", "previewFile(activity, file, screen)",
                "preview(activity, entry, screen)", "AgvnAddAll.start(activity, rows, screen)"}) assertTrue(way, host.contains(way));
    }
}
