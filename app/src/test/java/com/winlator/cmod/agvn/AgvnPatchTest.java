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
}
