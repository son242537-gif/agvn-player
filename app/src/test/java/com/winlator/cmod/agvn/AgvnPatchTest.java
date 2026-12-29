/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** A patch copied into a game replaces what the player was shown, and undoing it gives back every byte. */
public class AgvnPatchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File game;

    @Before
    public void game() throws Exception {
        game = tmp.newFolder("Hoa");
        put(game, "Hoa.exe", "exe");
        put(game, "readme.txt", "game");
        put(game, "Hoa_Data/Managed/Assembly-CSharp.dll", "goc");
        put(game, "Hoa_Data/StreamingAssets/lang/en.json", "en");
    }

    private static void put(File root, String path, String text) throws IOException {
        File file = new File(root, path);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    /** Every file and folder but the app's own hidden one. */
    private static Map<String, String> all(File dir) throws IOException {
        Map<String, String> out = new TreeMap<>();
        for (File f : dir.listFiles()) {
            if (f.getName().equals(AgvnPatch.DIR)) continue;
            if (!f.isDirectory()) out.put(f.getName(), new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            else {
                out.put(f.getName(), "/");
                for (Map.Entry<String, String> e : all(f).entrySet()) out.put(f.getName() + "/" + e.getKey(), e.getValue());
            }
        }
        return out;
    }

    /** As an archive with these files ("path=text") is unpacked for the game. */
    private File unpacked(String... files) throws IOException {
        File dir = new File(AgvnPatch.staging(game), "ban va");
        put(dir, AgvnUnpack.NOMEDIA, "");
        for (String file : files) put(dir, file.substring(0, file.indexOf('=')), file.substring(file.indexOf('=') + 1));
        return dir;
    }

    private static AgvnUnpack.Listener listener(int cancelAfter) {
        return new AgvnUnpack.Listener() {
            private int asked;

            @Override
            public void onProgress(long doneBytes, long totalBytes, String name) {
                assertTrue(doneBytes <= totalBytes);
            }

            @Override
            public boolean cancelled() {
                return asked++ >= cancelAfter;
            }
        };
    }

    private AgvnPatch apply(String name, File patch) throws IOException {
        AgvnPatch done = AgvnPatch.apply(game, name, AgvnPatchPlace.find(game, patch, null), listener(Integer.MAX_VALUE));
        AgvnPatch.clear(game);
        return done;
    }

    @Test
    public void aPatchIsCopiedAndUndoneToTheByte() throws Exception {
        Map<String, String> before = all(game);
        File patch = unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=viet", "Hoa_Data/StreamingAssets/lang/vi.json=vi", "BepInEx/core/a.dll=a");
        AgvnPatchPlace place = AgvnPatchPlace.find(game, patch, null);
        assertEquals("", place.into);
        assertEquals("what the player is shown", Collections.singleton("Hoa_Data/Managed/Assembly-CSharp.dll"), place.replaced);
        assertEquals(3, place.files.size());
        assertEquals("nothing is touched before the yes", before, all(game));

        assertNotNull(apply("viet-hoa.zip", patch));
        Map<String, String> now = all(game);
        assertEquals("viet", now.get("Hoa_Data/Managed/Assembly-CSharp.dll"));
        assertEquals("vi", now.get("Hoa_Data/StreamingAssets/lang/vi.json"));
        assertEquals("a", now.get("BepInEx/core/a.dll"));
        assertFalse("the app's own marker is no part of it", now.containsKey(AgvnUnpack.NOMEDIA));

        List<AgvnPatch> applied = AgvnPatch.applied(game);
        assertEquals(1, applied.size());
        assertEquals("viet-hoa.zip", applied.get(0).name());
        applied.get(0).undo();
        assertEquals(before, all(game));
        assertFalse("nothing of the app stays in the game", new File(game, AgvnPatch.DIR).exists());
    }

    @Test
    public void twoPatchesOnTopOfEachOtherAreUndoneBackwards() throws Exception {
        Map<String, String> before = all(game);
        apply("1.zip", unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=mot", "them/moi.txt=1", "them/x.dat=1"));
        Map<String, String> first = all(game);
        apply("2.zip", unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=hai", "them/x.dat=2", "them/sau/y.dat=2"));
        assertEquals("hai", all(game).get("Hoa_Data/Managed/Assembly-CSharp.dll"));

        List<AgvnPatch> applied = AgvnPatch.applied(game);
        assertEquals("the last one is last", "2.zip", applied.get(1).name());
        applied.get(1).undo();
        assertEquals(first, all(game));
        AgvnPatch.applied(game).get(0).undo();
        assertEquals(before, all(game));
        assertTrue(AgvnPatch.applied(game).isEmpty());
    }

    @Test
    public void whatTheGameMadeInANewFolderStays() throws Exception {
        AgvnPatch patch = apply("1.zip", unpacked("Hoa_Data/StreamingAssets/lang/en.json=vi", "mod/a.dll=a"));
        put(game, "mod/config.ini", "game");
        patch.undo();
        assertEquals("game", all(game).get("mod/config.ini"));
        assertFalse(all(game).containsKey("mod/a.dll"));
    }

    @Test
    public void cancelledOrFailedLeavesTheGameAsItWas() throws Exception {
        Map<String, String> before = all(game);
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=viet", "moi/a.dll=a", "z.dll=z"), null);
        assertNull(AgvnPatch.apply(game, "1.zip", place, listener(2)));
        assertEquals(before, all(game));
        AgvnPatch.clear(game);
        assertFalse(new File(game, AgvnPatch.DIR).exists());

        place = AgvnPatchPlace.find(game, unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=viet", "moi/a.dll=a", "z.dll=z"), null);
        assertTrue(place.files.get("z.dll").delete()); // gone meanwhile
        try {
            AgvnPatch.apply(game, "1.zip", place, listener(Integer.MAX_VALUE));
            fail();
        } catch (IOException expected) {
            assertEquals(before, all(game));
            assertTrue(AgvnPatch.applied(game).isEmpty());
        }
    }

    @Test
    public void onePartlyCopiedWhenThePhoneStoppedIsUndoneToo() throws Exception {
        Map<String, String> before = all(game);
        apply("1.zip", unpacked("Hoa_Data/Managed/Assembly-CSharp.dll=viet", "Hoa_Data/StreamingAssets/lang/en.json=vi", "moi/a.dll=a"));
        // as if it had stopped after the first file: the others are as they were
        File old = new File(game, AgvnPatch.DIR + "/1/cu/Hoa_Data/StreamingAssets/lang/en.json");
        Files.move(old.toPath(), new File(game, "Hoa_Data/StreamingAssets/lang/en.json").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        assertTrue(new File(game, "moi/a.dll").delete());
        AgvnPatch.applied(game).get(0).undo();
        assertEquals(before, all(game));
    }

    @Test
    public void neverOutOfTheGamesFolder() throws Exception {
        put(tmp.getRoot(), "save.dat", "save");
        apply("1.zip", unpacked("moi/a.dll=a"));
        // the list lies in shared storage: another app may have written to it
        put(game, AgvnPatch.DIR + "/1/danh-sach.txt", "1.zip\nN|../save.dat");
        try {
            AgvnPatch.applied(game).get(0).undo();
            fail();
        } catch (IOException expected) {
            assertTrue(new File(tmp.getRoot(), "save.dat").isFile());
        }
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked("b.dll=b"), null);
        place.files.put("../save.dat", place.files.get("b.dll"));
        Map<String, String> before = all(game);
        try {
            AgvnPatch.apply(game, "2.zip", place, listener(Integer.MAX_VALUE));
            fail();
        } catch (IOException expected) {
            assertEquals(before, all(game));
        }
    }

    @Test
    public void theFolderItBelongsInIsFound() throws Exception {
        // its one folder was left out when it was unpacked, as for a game
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked("Managed/Assembly-CSharp.dll=viet"), "Hoa_Data");
        assertEquals("Hoa_Data", place.into);
        assertEquals(Collections.singleton("Hoa_Data/Managed/Assembly-CSharp.dll"), place.replaced);
        AgvnPatch.clear(game);

        // only the folder deep in the game, in a folder of its own beside a readme, names as Windows takes them
        place = AgvnPatchPlace.find(game, unpacked("README.txt=doc", "Ban dich/LANG/EN.json=vi"), "Viet hoa v1");
        assertEquals("Hoa_Data/StreamingAssets", place.into);
        assertEquals(Collections.singleton("Hoa_Data/StreamingAssets/lang/en.json"), place.replaced);
        assertEquals(1, place.files.size());
        AgvnPatch.clear(game);

        // nothing in common but a readme: all of it is new, in the game's folder
        place = AgvnPatchPlace.find(game, unpacked("readme.txt=doc", "BepInEx/a.dll=a"), "Mod");
        assertEquals("", place.into);
        assertEquals(new TreeSet<>(java.util.Arrays.asList("readme.txt", "BepInEx/a.dll")), new TreeSet<>(place.files.keySet()));
        AgvnPatch.clear(game);

        // a new file for a folder the game has
        assertTrue(new File(game, "mods").mkdir());
        place = AgvnPatchPlace.find(game, unpacked("a.pak=a"), "Mods");
        assertEquals(Collections.singleton("mods/a.pak"), place.files.keySet());
    }

    /** A Ren'Py game with its scripts beside each other ({@code loose}), or in an archive. */
    private void renpy(boolean loose) throws IOException {
        game = tmp.newFolder("Lan" + loose);
        put(game, "Lan.exe", "exe");
        put(game, "renpy/common/00start.rpy", "renpy");
        put(game, "game/images/a.png", "a");
        if (!loose) put(game, "game/scripts.rpa", "goc");
        else for (String name : new String[]{"script", "options", "screens"}) {
            put(game, "game/" + name + ".rpy", "goc");
            put(game, "game/" + name + ".rpyc", "goc");
        }
    }

    @Test
    public void aRenpyTranslationIsNoneOfTheGamesScripts() throws Exception {
        String[] names = {"script.rpy=vi", "options.rpy=vi", "screens.rpy=vi", "common.rpy=vi"};
        // the folders its files are in, in the archive without its one top folder, and that folder
        String[][] packed = {{"game/tl/vietnamese/", null}, {"game/tl/vietnamese/", "Viet hoa"}, {"vietnamese/", "tl"},
                {"tl/vietnamese/", "Viet hoa"}, {"Ban Viet hoa/game/tl/vietnamese/", null}, {"Viet/game/tl/vietnamese/", "Goi"}};
        for (boolean loose : new boolean[]{true, false}) {
            renpy(loose);
            for (String[] in : packed) for (boolean note : new boolean[]{true, false}) {
                String what = in[0] + " of " + in[1] + (note ? " and a readme" : "") + (loose ? "" : ", scripts in an archive");
                String[] files = java.util.Arrays.stream(names).map(name -> in[0] + name).toArray(String[]::new);
                File patch = unpacked(files);
                if (note) put(patch, "doc.txt", "doc");
                AgvnPatchPlace place = AgvnPatchPlace.find(game, patch, in[1]);
                assertEquals(what, Collections.emptySet(), place.replaced);
                for (String name : names) assertTrue(what + ": " + place.files.keySet(),
                        place.files.containsKey("game/tl/vietnamese/" + name.substring(0, name.indexOf('='))));
                AgvnPatch.clear(game);
            }
        }
    }

    /** The pages of a web game, as unpacked from its exe of version {@code version}. */
    private void pages(String version, String... files) throws IOException {
        put(game, "Hoa.exe", "exe " + version);
        File pages = new File(game, AgvnWebPack.FOLDER);
        AgvnFilePaste.delete(pages, () -> false);
        for (String file : files) put(pages, file, version);
        AgvnWebPackMark.note(pages, game, new File(game, "Hoa.exe"));
    }

    @Test
    public void pagesUnpackedAfterAPatchStayWhenItIsUndone() throws Exception {
        pages("1.0", "www/index.html", "www/data/Map001.json");
        Map<String, String> before = all(game);
        String[] files = {"www/data/Map001.json=vi", "www/data/Map002.json=vi"};
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked(files), null);
        assertEquals(Collections.singleton("agvn-web/www/data/Map001.json"), place.replaced);
        apply("viet.zip", unpacked(files)).undo();
        assertEquals("the same pages: as they were", before, all(game));

        apply("viet.zip", unpacked(files));
        pages("1.1", "www/index.html", "www/data/Map001.json", "www/data/Map002.json");
        Map<String, String> now = all(game);
        AgvnPatch.applied(game).get(0).undo();
        assertEquals("nothing of 1.0 among them", now, all(game));
        assertTrue(AgvnPatch.applied(game).isEmpty());
    }

    @Test
    public void aPatchThatBringsASaveGoesToThePagesAllTheSame() throws Exception {
        pages("1.0", "www/index.html", "www/data/Map001.json", "www/save/config.rpgsave");
        put(game, "www/save/config.rpgsave", "the player's");
        for (String top : new String[]{"", "Viet hoa/"}) {
            AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked(top + "www/data/Map001.json=vi", top + "www/data/Map002.json=vi", top + "www/save/config.rpgsave=vi"), null);
            assertTrue(top + place.files.keySet(), place.files.containsKey("agvn-web/www/data/Map002.json"));
            assertFalse("the player's stays", place.replaced.contains("www/save/config.rpgsave"));
            AgvnPatch.clear(game);
        }
        AgvnPatchPlace saves = AgvnPatchPlace.find(game, unpacked("www/save/config.rpgsave=all", "www/save/file1.rpgsave=all"), null);
        assertEquals("saves alone go where the game reads them", Collections.singleton("www/save/config.rpgsave"), saves.replaced);
        AgvnPatch.clear(game);
        AgvnPatchPlace exe = AgvnPatchPlace.find(game, unpacked("Hoa.exe=1.1", "www/data/Map001.json=1.1"), null);
        assertTrue("a new version's exe is the game's", exe.replaced.contains("Hoa.exe"));
        AgvnPatch.clear(game);
    }

    @Test
    public void changedScriptsOfARenpyGameReplaceItsOwn() throws Exception {
        renpy(true);
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked("doc.txt=doc", "Viet hoa/script.rpy=vi", "Viet hoa/zz.rpy=vi"), null);
        assertEquals("game", place.into);
        assertEquals(Collections.singleton("game/script.rpy"), place.replaced);
        AgvnPatch.clear(game);
    }

    @Test
    public void whatRenpyMadeOfAPatchIsUndoneWithIt() throws Exception {
        game = tmp.newFolder("Mai");
        put(game, "game/script.rpyc", "goc");
        put(game, "game/lib_ren.py", "goc");
        assertTrue(new File(game, "game/script.rpyc").setLastModified(1_000_000_000_000L));
        Map<String, String> before = all(game);
        AgvnPatch patch = apply("viet.zip", unpacked("game/script.rpy=vi", "game/zz.rpy=vi", "game/m.rpym=vi", "game/lib_ren.py=vi",
                "game/tl/vi/a.rpy=vi", "game/tl/vi/a.rpyc=vi"));
        assertEquals("the game still has its own until Ren'Py writes a new one", "goc", all(game).get("game/script.rpyc"));
        assertEquals("a newer one could pass for one of the patch", 1_000_000_000_000L, new File(game, "game/script.rpyc").lastModified());
        assertEquals("vi", all(game).get("game/tl/vi/a.rpyc"));
        for (String made : new String[]{"script.rpyc", "zz.rpyc", "m.rpymc", "lib.rpyc", "tl/vi/a.rpyc"}) put(game, "game/" + made, "cua ban va");
        patch.undo();
        assertEquals(before, all(game));

        // stopped by the player after some of it, or by the phone before the copy was made
        AgvnPatchPlace place = AgvnPatchPlace.find(game, unpacked("game/script.rpy=vi", "game/zz.rpy=vi"), null);
        assertNull(AgvnPatch.apply(game, "viet.zip", place, listener(2)));
        assertEquals(before, all(game));
        apply("viet.zip", unpacked("game/script.rpy=vi"));
        assertTrue(new File(game, "game/script.rpyc").delete());
        AgvnPatch.applied(game).get(0).undo();
        assertEquals(before, all(game));
    }
}
