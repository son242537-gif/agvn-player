/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnUnpackedKind.Kind;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** What an unpacked archive holds when it is no game the app can add, and what goes with the outer folder. */
public class AgvnUnpackedKindTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File dir(String name, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String f : files) {
            if (f.endsWith("/")) new File(dir, f).mkdirs();
            else AgvnUnpackFixtures.write(new File(dir, f), AgvnUnpackFixtures.bytes("x"));
        }
        return dir;
    }

    @Test
    public void aGameIsTheScannersWord() throws Exception {
        assertEquals(Kind.GAME, AgvnUnpackedKind.classify(dir("unity", "Game.exe", "UnityPlayer.dll", "Game_Data/app.info")).kind);
        assertEquals("a wrapper folder around the game", Kind.GAME, AgvnUnpackedKind.classify(dir("wrap", "Hoa/Hoa.exe", "Hoa/UnityPlayer.dll")).kind);
        assertEquals("a phone copy without an exe that Chạy nhẹ runs", Kind.GAME,
                AgvnUnpackedKind.classify(dir("mv", "www/index.html", "www/js/rpg_core.js", "www/data/System.json", "package.json")).kind);
        assertEquals("an exe of an engine no rule knows, with the game's data beside it", Kind.GAME,
                AgvnUnpackedKind.classify(dir("unsure", "X/play.exe", "X/data.pak")).kind);
        assertEquals("the same, its files loose at the top of the archive", Kind.GAME,
                AgvnUnpackedKind.classify(dir("loose", "play.exe", "data.pak")).kind);
        assertEquals("a program with only a text beside it is none", Kind.NOTHING,
                AgvnUnpackedKind.classify(dir("tool", "tool.exe", "readme.txt")).kind);
        assertEquals("a game with its Android version beside it is a game", Kind.GAME,
                AgvnUnpackedKind.classify(dir("both", "Game.exe", "UnityPlayer.dll", "Game_Data/app.info", "game.apk")).kind);
    }

    @Test
    public void theAndroidVersionIsNamed() throws Exception {
        File d = dir("apk", "Hoa/hoa-1.2.apk", "Hoa/readme.txt");
        AgvnUnpackedKind k = AgvnUnpackedKind.classify(d);
        assertEquals(Kind.ANDROID, k.kind);
        assertEquals("the one apk can be installed", new File(d, "Hoa/hoa-1.2.apk"), k.file);
        k = AgvnUnpackedKind.classify(dir("apks", "a.apk", "b.apk", "main.1.com.game.obb"));
        assertEquals(Kind.ANDROID, k.kind);
        assertNull("several: the player chooses in the file manager", k.file);
        assertNull("they may be two games", k.apks);
        k = AgvnUnpackedKind.classify(dir("splits", "Hoa/base.apk", "Hoa/split_config.vi.apk", "main.1.com.game.obb"));
        assertEquals("one game in two parts can be installed", 2, k.apks.parts.size());
        assertTrue(k.apks.data);
        k = AgvnUnpackedKind.classify(dir("xapk", "game.xapk"));
        assertEquals(Kind.ANDROID, k.kind);
        assertNull("not a file Android's installer takes", k.file);
        assertEquals(Kind.ANDROID, AgvnUnpackedKind.classify(dir("obb", "Android/obb/com.game/main.1.com.game.obb")).kind);
        assertEquals("with an installer for PC beside it: not said to be Android", Kind.INSTALLER,
                AgvnUnpackedKind.classify(dir("mixed", "setup.exe", "game.apk")).kind);
    }

    @Test
    public void anArchiveInTheArchiveIsFound() throws Exception {
        File d = dir("inner", "Hoa/Hoa.rar", "Hoa/Pass.txt", "Hoa/link.url");
        AgvnUnpackedKind k = AgvnUnpackedKind.classify(d);
        assertEquals(Kind.INNER_ARCHIVE, k.kind);
        assertEquals(Collections.singletonMap(new File(d, "Hoa/Hoa.rar"), 1L), k.archives);
        d = dir("set", "Game.7z.001", "Game.7z.002", "Game.7z.003");
        k = AgvnUnpackedKind.classify(d);
        assertEquals("a split archive is one archive", Kind.INNER_ARCHIVE, k.kind);
        assertEquals("with the size of its parts", Collections.singletonMap(new File(d, "Game.7z.001"), 3L), k.archives);
        d = dir("series", "Game.part1.zip", "Game.part2.zip");
        assertEquals(Collections.singletonMap(new File(d, "Game.part1.zip"), 2L), AgvnUnpackedKind.classify(d).archives);
        assertEquals("the Android version with its data packed", Kind.ANDROID, AgvnUnpackedKind.classify(dir("apkzip", "a.apk", "obb.zip")).kind);
    }

    @Test
    public void ofSeveralArchivesThePlayerPicksTheGame() throws Exception {
        File d = dir("two", "1. Game/Hoa.part1.rar", "1. Game/Hoa.part2.rar", "2. Viet hoa/VH.zip", "doc.txt");
        AgvnUnpackedKind k = AgvnUnpackedKind.classify(d);
        assertEquals(Kind.INNER_ARCHIVE, k.kind);
        assertEquals(new HashSet<>(Arrays.asList(new File(d, "1. Game/Hoa.part1.rar"), new File(d, "2. Viet hoa/VH.zip"))), k.archives.keySet());
        assertEquals("the set counts as one, with both its parts", Long.valueOf(2), k.archives.get(new File(d, "1. Game/Hoa.part1.rar")));
        assertEquals("an installer with its data is no archive of a game", Kind.INSTALLER,
                AgvnUnpackedKind.classify(dir("installer", "setup.exe", "data1.zip", "data2.zip")).kind);
    }

    /** game.rar and viet-hoa.rar, the second picked first and an archive in it too: game.rar was not offered again. */
    @Test
    public void theArchivesLeftAreOfferedUntilOneHoldsTheGame() throws Exception {
        File outer = dir("pack", "game.rar", "viet-hoa.rar"), vh = dir("vh", "fonts.zip"), fonts = dir("fonts", "a.ttf");
        AgvnUnpackedKind packed = AgvnUnpackedKind.classify(vh), nothing = AgvnUnpackedKind.classify(fonts);
        AgvnUnpackCheck.Offer first = AgvnUnpackCheck.next(outer, AgvnUnpackedKind.classify(outer), 0, null);
        assertEquals(2, first.archives.size());
        AgvnUnpackCheck.Offer inner = AgvnUnpackCheck.next(vh, packed, first.depth, first.without(new File(outer, "viet-hoa.rar")));
        assertEquals(Collections.singleton(new File(vh, "fonts.zip")), inner.archives.keySet());
        AgvnUnpackCheck.Offer left = AgvnUnpackCheck.next(fonts, nothing, inner.depth, inner.without(new File(vh, "fonts.zip")));
        assertEquals(Collections.singleton(new File(outer, "game.rar")), left.archives.keySet());
        assertEquals("closed without unpacking it: the same", left.archives, inner.rest.archives);
        assertEquals(outer, left.outer);
        assertNull("all were opened", AgvnUnpackCheck.next(fonts, nothing, left.depth, left.without(new File(outer, "game.rar"))));
        assertNull("too deep", AgvnUnpackCheck.next(vh, packed, inner.depth, null));
    }

    @Test
    public void anotherSystemsVersionIsNamed() throws Exception {
        AgvnUnpackedKind k = AgvnUnpackedKind.classify(dir("mac", "Hoa.app/Contents/MacOS/Hoa", "Hoa.app/Contents/Info.plist"));
        assertEquals(Kind.OTHER_OS, k.kind);
        assertEquals("macOS", k.system);
        assertEquals("macOS", AgvnUnpackedKind.classify(dir("dmg", "Hoa.dmg")).system);
        k = AgvnUnpackedKind.classify(dir("linux", "Hoa/Hoa.x86_64", "Hoa/Hoa_Data/level0", "Hoa/UnityPlayer.so"));
        assertEquals(Kind.OTHER_OS, k.kind);
        assertEquals("Linux", k.system);
        assertEquals("a patch, pictures, a text", Kind.NOTHING, AgvnUnpackedKind.classify(dir("patch", "data/Map001.json", "readme.txt")).kind);
        assertEquals(Kind.NOTHING, AgvnUnpackedKind.classify(dir("empty")).kind);
        assertEquals("a lone installer", Kind.INSTALLER, AgvnUnpackedKind.classify(dir("setup", "setup.exe")).kind);
    }

    /** A folder of the games folder {@code games} the app has just unpacked, with its .nomedia. */
    private static File unpacked(File games, String name, String... files) throws Exception {
        File dir = new File(games, name);
        AgvnUnpackFixtures.write(new File(dir, AgvnUnpack.NOMEDIA), new byte[0]);
        for (String f : files) AgvnUnpackFixtures.write(new File(dir, f), AgvnUnpackFixtures.bytes("content of " + f));
        return dir;
    }

    @Test
    public void theOuterFolderGoesOnceTheInnerArchiveIsOut() throws Exception {
        File games = tmp.newFolder("AGVN");
        File outer = unpacked(games, "Hoa", "sub/Hoa.rar"), game = unpacked(games, "Hoa (2)", "Hoa.exe");
        List<File> rar = Collections.singletonList(new File(outer, "sub/Hoa.rar"));
        File now = AgvnUnpackCheck.settle(outer, rar, game, games);
        assertEquals("the game takes the name the outer folder had", outer, now);
        assertTrue(new File(games, "Hoa/Hoa.exe").isFile());
        assertEquals(1, games.list().length);
        outer = unpacked(games, "Pack", "Game.rar");
        game = unpacked(games, "Mai", "Mai.exe");
        assertEquals("a name of its own stays", game,
                AgvnUnpackCheck.settle(outer, Collections.singletonList(new File(outer, "Game.rar")), game, games));
        assertFalse(outer.exists());
        // a folder outside the games folder is never touched, nor the game itself
        File far = tmp.newFolder("Download", "Hoa"), keep = AgvnUnpackFixtures.write(new File(far, "Hoa.rar"), new byte[1]);
        assertEquals(now, AgvnUnpackCheck.settle(far, Collections.singletonList(keep), now, games));
        assertTrue(keep.isFile());
        assertEquals(now, AgvnUnpackCheck.settle(now, Collections.singletonList(new File(now, "Hoa.exe")), now, games));
        assertTrue(new File(now, "Hoa.exe").isFile());
    }

    @Test
    public void whatLayBesideTheInnerArchiveStaysWithTheGame() throws Exception {
        File games = tmp.newFolder("AGVN"), download = tmp.newFolder("Download");
        File inner = AgvnUnpackFixtures.sevenZ(new File(download, "inner.7z"), "Hoa.exe", "MZ", "UnityPlayer.dll", "dll");
        File archive = new File(download, "Hoa.zip");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(archive))) {
            Object[] files = {"Hoa.7z", AgvnUnpackFixtures.readBytes(inner), "How to play.txt", AgvnUnpackFixtures.bytes("press start"),
                    "save/1.sav", AgvnUnpackFixtures.bytes("a full save")};
            for (int i = 0; i < files.length; i += 2) {
                zip.putNextEntry(new ZipEntry((String) files[i]));
                zip.write((byte[]) files[i + 1]);
                zip.closeEntry();
            }
        }
        File outer = AgvnUnpack.extract(archive, null, games, new AgvnUnpackFixtures.Quiet()).dir;
        File packed = AgvnUnpackedKind.classify(outer).archives.keySet().iterator().next();
        AgvnUnpack.Result r = AgvnUnpack.extract(packed, null, games, new AgvnUnpackFixtures.Quiet());
        File game = AgvnUnpackCheck.settle(outer, r.archiveFiles, r.dir, games);
        assertEquals(new File(games, "Hoa/Hoa"), game);
        assertEquals(Kind.GAME, AgvnUnpackedKind.classify(game).kind);
        assertEquals("press start", AgvnUnpackFixtures.read(new File(games, "Hoa/How to play.txt")));
        assertEquals("a full save", AgvnUnpackFixtures.read(new File(games, "Hoa/save/1.sav")));
        assertFalse("only the inner archive went", packed.exists());
        assertEquals(1, games.list().length);
        // an archive in that game's folder: one more step down, the same rule
        File deep = unpacked(games, "Hoa (2)", "Hoa.exe");
        AgvnUnpackFixtures.delete(new File(game, "Hoa.exe"));
        AgvnUnpackFixtures.delete(new File(game, "UnityPlayer.dll"));
        assertEquals(game, AgvnUnpackCheck.settle(game, Collections.emptyList(), deep, games));
        assertTrue(new File(games, "Hoa/Hoa/Hoa.exe").isFile());
        assertTrue(new File(games, "Hoa/How to play.txt").isFile());
    }

    @Test
    public void whereACopyIsIsSaidInThePlayersWords() {
        assertEquals("Bộ nhớ trong/Download/Hoa", AgvnImportTwin.where("/storage/emulated/0/Download/Hoa", "/storage/emulated/0", "Bộ nhớ trong"));
        assertEquals("Bộ nhớ trong", AgvnImportTwin.where("/storage/emulated/0", "/storage/emulated/0", "Bộ nhớ trong"));
        assertEquals("/storage/1A2B-3C4D/Games/Hoa", AgvnImportTwin.where("/storage/1A2B-3C4D/Games/Hoa", "/storage/emulated/0", "Bộ nhớ trong"));
        assertEquals("/storage/emulated/01/x", AgvnImportTwin.where("/storage/emulated/01/x", "/storage/emulated/0", "Bộ nhớ trong"));
    }
}
