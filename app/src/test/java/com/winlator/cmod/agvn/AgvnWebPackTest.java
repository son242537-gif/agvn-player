/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.GameExeResolver.Engine;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class AgvnWebPackTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();
    private static final AgvnUnpackFixtures.Quiet QUIET = new AgvnUnpackFixtures.Quiet();
    static final String[] MV = {"package.json", "www/index.html", "www/js/rpg_core.js", "www/data/System.json", "www/img/絵.png",
            "nw.dll", "locales/en-US.pak", "nw_100_percent.pak", "icudtl.dat"};

    private static byte[] content(String name) {
        return AgvnUnpackFixtures.bytes(name.equals("package.json") ? "{\"name\":\"\",\"main\":\"www/index.html\"}" : name + " and what it holds");
    }

    static byte[] zip(String... names) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (String name : names) {
                out.putNextEntry(new ZipEntry(name));
                out.write(content(name));
            }
        }
        return bytes.toByteArray();
    }

    private static byte[] join(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.write(part);
        return out.toByteArray();
    }

    private File game(String name, String file, byte[] bytes) throws IOException {
        File dir = tmp.newFolder(name);
        AgvnUnpackFixtures.write(new File(dir, "Game.exe"), AgvnUnpackFixtures.bytes("MZ and the program"));
        AgvnUnpackFixtures.write(new File(dir, file), bytes);
        return dir;
    }

    /** Unpacks what is found; the game's own files must be as they were. */
    private static File unpacked(File dir) throws Exception {
        File exe = new File(dir, "Game.exe");
        byte[] before = AgvnUnpackFixtures.readBytes(exe);
        assertEquals(Engine.UNKNOWN, GameExeResolver.detectEngine(dir));
        AgvnWebPack pack = AgvnWebPack.find(dir, exe);
        assertNotNull(pack);
        File pages = pack.unpack(dir, QUIET, -1);
        assertEquals(new File(dir, "agvn-web"), pages);
        assertArrayEquals(before, AgvnUnpackFixtures.readBytes(exe));
        return pages;
    }

    private static void isMv(File dir, File pages) throws Exception {
        assertArrayEquals(content("www/js/rpg_core.js"), AgvnUnpackFixtures.readBytes(new File(pages, "www/js/rpg_core.js")));
        assertTrue(new File(pages, "www/img/絵.png").isFile());
        for (String runtime : new String[]{"nw.dll", "locales", "nw_100_percent.pak", "icudtl.dat"})
            assertFalse(runtime + " is NW.js, not the game", new File(pages, runtime).exists());
        assertEquals(Engine.RPGMAKER_MV, GameExeResolver.detectEngine(dir));
        File index = AgvnHtmlGame.indexFor(dir, Engine.RPGMAKER_MV);
        assertEquals(new File(pages, "www/index.html"), index);
        assertEquals("its saves go by the game's folder", dir, AgvnLightGame.folderOf(index));
        assertEquals("where the exe has them", new File(dir, "www/save"), AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV").get(0).dir);
        assertEquals("the exe still starts it on Windows", "Game.exe", GameExeResolver.resolveExe(dir, Engine.RPGMAKER_MV));
        List<File> games = AgvnGameScanner.find(Collections.singletonList(new AgvnGameScanner.Root(dir.getParentFile(), 4))).games;
        assertTrue(games.contains(dir));
        assertFalse("listed once", games.contains(pages));
        assertNull("nothing to unpack twice", AgvnWebPack.find(dir, new File(dir, "Game.exe")));
    }

    @Test
    public void packageNwBesideTheExe() throws Exception {
        File dir = game("nw", "package.nw", zip(MV));
        isMv(dir, unpacked(dir));
    }

    @Test
    public void aZipJoinedToTheExe() throws Exception {
        File dir = game("joined", "Game.exe", join(AgvnUnpackFixtures.bytes("MZ the whole of NW.js"), new byte[5000], zip(MV)));
        isMv(dir, unpacked(dir));
    }

    @Test
    public void aPageGameWithoutAWindow() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            out.putNextEntry(new ZipEntry("Hoa/package.json"));
            out.write(AgvnUnpackFixtures.bytes("{\"name\":\"hoa\",\"main\":\"start.html\"}"));
            out.putNextEntry(new ZipEntry("Hoa/start.html"));
        }
        File dir = game("page", "package.nw", bytes.toByteArray());
        File pages = unpacked(dir);
        assertEquals(new File(pages, "start.html"), AgvnHtmlGame.indexFor(dir, Engine.UNKNOWN));
        assertTrue("without a DLL too", AgvnGameScanner.isGameDir(dir));
    }

    @Test
    public void whatIsNoSuchGameStaysOnWindows() throws Exception {
        assertNull("no page", AgvnWebPack.find(game("love", "Game.exe", join(AgvnUnpackFixtures.bytes("MZ"), zip("main.lua", "conf.lua"))), null));
        File node = game("node", "package.nw", zip("package.json", "index.html", "node_modules/a/index.js"));
        assertNull("needs Node itself", AgvnWebPack.find(node, new File(node, "Game.exe")));
        File half = game("half", "package.nw", Arrays.copyOf(zip(MV), 300));
        assertNull("half a download", AgvnWebPack.find(half, new File(half, "Game.exe")));
        File plain = game("plain", "readme.txt", new byte[10]);
        assertNull(AgvnWebPack.find(plain, new File(plain, "Game.exe")));
    }

    @Test
    public void aFileThatFailsItsCheckLeavesNothing() throws Exception {
        byte[] zip = zip(MV);
        String text = new String(zip, StandardCharsets.ISO_8859_1);
        zip[text.indexOf("www/data/System.json") + 25] ^= 0x55;
        File dir = game("damaged", "package.nw", zip);
        failsAndLeavesNothing(dir, -1, AgvnUnpackException.Reason.DAMAGED);
    }

    @Test
    public void theRoomIsLookedAtFirst() throws Exception {
        failsAndLeavesNothing(game("full", "package.nw", zip(MV)), 1000, AgvnUnpackException.Reason.NO_SPACE);
    }

    private static void failsAndLeavesNothing(File dir, long free, AgvnUnpackException.Reason why) {
        String[] before = dir.list();
        try {
            AgvnWebPack.find(dir, new File(dir, "Game.exe")).unpack(dir, QUIET, free);
            fail();
        } catch (AgvnUnpackException e) {
            assertEquals(why, e.reason);
        }
        assertArrayEquals(before, dir.list());
    }

    @Test
    public void anExeOfEnigmaVirtualBox() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (String name : MV) files.put(name, content(name));
        File dir = game("enigma", "Game.exe", enigma(files, 0));
        isMv(dir, unpacked(dir));
    }

    @Test
    public void whatLiesBesideTheExeIsTheGamesToo() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (String name : MV) files.put(name, content(name));
        File dir = game("loose", "Game.exe", enigma(files, 0)), song = new File(dir, "www/audio/bgm/a.ogg"), save = new File(dir, "www/save/file1.rpgsave");
        for (File file : new File[]{song, save, new File(dir, "lng.txt"), new File(dir, "www/data/Map001.json"), new File(dir, "www/data/System.json")})
            AgvnUnpackFixtures.write(file, AgvnUnpackFixtures.bytes("loose"));
        File www = new File(unpacked(dir), "www");
        assertEquals(song, AgvnHtmlFiles.fileFor(www, "/audio/bgm/a.ogg"));
        assertEquals("in its other format", song, AgvnHtmlFiles.fileFor(www, "/audio/bgm/a.m4a"));
        assertEquals("above www", new File(dir, "lng.txt"), AgvnHtmlFiles.fileFor(www, "/lng.txt"));
        assertEquals("the packed one first", new File(www, "data/System.json"), AgvnHtmlFiles.fileFor(www, "/data/System.json"));
        assertNull(AgvnHtmlFiles.fileFor(www, "/audio/bgm/b.ogg"));
        assertNull("not above the game", AgvnHtmlFiles.resolve(www, "/../../../loose/lng.txt"));
        assertEquals(song.getParentFile(), AgvnHtmlFs.find(www, "/audio/bgm"));
        assertEquals("loose", new AgvnHtmlSaves(AgvnWebPackPlace.savesIn(www)).read("file1.rpgsave"));
        assertEquals(save.getParentFile(), AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV").get(0).dir);
        assertEquals("another game has its saves by its page", dir, AgvnWebPackPlace.savesIn(dir));
    }

    @Test
    public void savesThatCamePackedAreTheFirstOnes() throws Exception {
        String[] names = Arrays.copyOf(MV, MV.length + 1);
        names[MV.length] = "www/save/config.rpgsave";
        File dir = game("saves", "package.nw", zip(names)), save = new File(dir, "www/save/config.rpgsave");
        isMv(dir, unpacked(dir));
        assertArrayEquals(content(names[MV.length]), AgvnUnpackFixtures.readBytes(save));

        AgvnUnpackFixtures.write(save, AgvnUnpackFixtures.bytes("the player's"));
        names[0] = "Package.json";
        AgvnUnpackFixtures.write(new File(dir, "package.nw"), zip(names));
        AgvnWebPack.find(dir, null).unpack(dir, QUIET, -1);
        assertArrayEquals(AgvnUnpackFixtures.bytes("the player's"), AgvnUnpackFixtures.readBytes(save));
    }

    @Test
    public void aNewVersionIsUnpackedInPlaceOfTheOldPages() throws Exception {
        for (String packed : new String[]{"package.nw", "Game.exe"}) {
            byte[] exe = packed.equals("Game.exe") ? AgvnUnpackFixtures.bytes("MZ the whole of NW.js") : new byte[0];
            File dir = game("new " + packed, packed, join(exe, zip(MV))), file = new File(dir, packed), pages = unpacked(dir);
            assertTrue(file.setLastModified(1_000_000_000_000L));
            assertNull("moved to the card: another time, the same file", AgvnWebPackMark.changed(dir, null));

            byte[] broken = zip(MV);
            broken[new String(broken, StandardCharsets.ISO_8859_1).indexOf("www/data/System.json") + 25] ^= 0x55;
            AgvnUnpackFixtures.write(file, join(exe, broken));
            // the list at the end tells nothing of it, the bytes do
            assertEquals(file, AgvnWebPackMark.changed(dir, null));
            try (AgvnWebPack pack = AgvnWebPack.find(dir, null)) {
                pack.unpack(dir, QUIET, -1);
                fail();
            } catch (AgvnUnpackException e) {
                assertTrue("the pages of before stay", new File(pages, "www/img/絵.png").isFile());
            }

            String[] names = MV.clone();
            names[4] = "www/img/new.png";
            AgvnUnpackFixtures.write(file, join(exe, zip(names)));
            assertEquals(file, AgvnWebPackMark.changed(dir, null));
            assertEquals(pages, AgvnWebPack.find(dir, null).unpack(dir, QUIET, -1));
            assertTrue(new File(pages, "www/img/new.png").isFile());
            assertFalse("nothing of the old ones", new File(pages, "www/img/絵.png").exists());
            assertNull(AgvnWebPackMark.changed(dir, null));
            assertNull(AgvnWebPack.find(dir, new File(dir, "Game.exe")));
            String[] left = dir.list((d, name) -> name.contains("agvn"));
            assertArrayEquals("no second folder, nothing hidden", new String[]{"agvn-web"}, left);
        }
    }

    /** {@code dir} as the phone has it when the app is ended now, in another folder. */
    private File ended(File dir, String name) throws IOException {
        File copy = new File(tmp.getRoot(), name);
        try (Stream<Path> all = Files.walk(dir.toPath())) {
            for (Path from : (Iterable<Path>) all::iterator) Files.copy(from, copy.toPath().resolve(dir.toPath().relativize(from).toString()));
        }
        return copy;
    }

    @Test
    public void anAppEndedWhileThePagesChangeLeavesTheGameWholeOnes() throws Exception {
        File dir = game("ended", "package.nw", zip(MV)), first = new File(tmp.getRoot(), "first");
        AgvnUnpack.Listener stops = new AgvnUnpackFixtures.Quiet() {
            @Override
            public void onProgress(long done, long total, String name) {
                if (name.isEmpty()) try { // all of it is there, and gets its name next
                    ended(dir, first.exists() ? "second" : "first");
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
        };
        File pages = AgvnWebPack.find(dir, new File(dir, "Game.exe")).unpack(dir, stops, -1);
        AgvnWebPackPlace.mend(first);
        assertTrue(new File(first, "agvn-web/www/img/絵.png").isFile());
        assertNull("known, so a later version is told of", AgvnWebPackMark.changed(first, null));

        String[] names = MV.clone();
        names[4] = "www/img/new.png";
        AgvnUnpackFixtures.write(new File(dir, "package.nw"), zip(names));
        AgvnWebPack.find(dir, null).unpack(dir, stops, -1);
        File second = new File(tmp.getRoot(), "second"), work = AgvnWebPackPlace.work(second), third = ended(second, "third");
        assertFalse(AgvnWebPack.folder(second) != null);
        assertNull("no half of a copy to delete", AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(work, "Hoa", 1)));
        assertTrue(new File(second, "agvn-web/www/img/new.png").isFile());
        assertArrayEquals("the old ones are gone", new String[]{"agvn-web"}, second.list((d, name) -> name.contains("agvn")));
        // the new ones are not whole: those of before are the game's again
        assertTrue(new File(AgvnWebPackPlace.work(third), ".agvn-nguon").delete());
        AgvnWebPackPlace.mend(third);
        assertTrue(new File(third, "agvn-web/www/img/絵.png").isFile());
        assertEquals(new File(third, "package.nw"), AgvnWebPackMark.changed(third, null));

        AgvnUnpackFixtures.write(new File(dir, "package.nw"), zip(MV));
        try {
            AgvnWebPack.find(dir, null).unpack(dir, new AgvnUnpackFixtures.Quiet() {
                @Override
                public void onProgress(long done, long total, String name) {
                    if (name.isEmpty()) throw new IllegalStateException();
                }
            }, -1);
            fail();
        } catch (IllegalStateException e) {
            assertTrue("the pages of before are back", new File(pages, "www/img/new.png").isFile());
        }
        assertArrayEquals(new String[]{"agvn-web"}, dir.list((d, name) -> name.contains("agvn")));
    }

    @Test
    public void aNewVersionMayHaveAnotherName() throws Exception {
        byte[] program = AgvnUnpackFixtures.bytes("MZ the whole of NW.js");
        File dir = game("named", "Game.exe", join(program, zip(MV))), old = new File(dir, "Game.exe"), now = new File(dir, "Game 1.1.exe"), pages = unpacked(dir);
        AgvnUnpackFixtures.write(now, AgvnUnpackFixtures.readBytes(old));
        assertNull("the same game, renamed", AgvnWebPackMark.changed(dir, now));
        AgvnUnpackFixtures.write(now, program);
        assertNull("another program", AgvnWebPack.find(dir, now));
        assertFalse("of which there is nothing to say", AgvnWebPackMark.had(dir, now));
        String[] names = MV.clone();
        names[4] = "www/img/new.png";
        AgvnUnpackFixtures.write(now, join(program, zip(names)));
        assertNull("the game is still the old one", AgvnWebPackMark.changed(dir, old));
        assertEquals(now, AgvnWebPackMark.changed(dir, now));
        assertTrue(old.delete());
        assertEquals(now, AgvnWebPackMark.changed(dir, now));
        AgvnWebPack.find(dir, now).unpack(dir, QUIET, -1);
        assertTrue(new File(pages, "www/img/new.png").isFile());
        assertNull(AgvnWebPack.find(dir, now));

        assertTrue(new File(pages, ".agvn-nguon").delete()); // nothing is known of the pages: they may be old
        try (AgvnWebPack pack = AgvnWebPack.find(dir, now)) {
            assertNotNull(pack);
        }
    }

    @Test
    public void thePlayersSavesAreWhereTheNewVersionLooks() throws Exception {
        File dir = game("moves", "package.nw", zip(MV));
        unpacked(dir);
        assertTrue(new AgvnHtmlSaves(new File(dir, "agvn-web/www")).write("file1.rpgsave", "the player's"));
        AgvnUnpackFixtures.write(new File(dir, "package.nw"), zip("package.json", "index.html", "js/rpg_core.js", "save/file1.rpgsave"));
        AgvnWebPack.find(dir, null).unpack(dir, QUIET, -1);
        assertEquals("the player's", new AgvnHtmlSaves(AgvnHtmlGame.indexFor(dir, Engine.RPGMAKER_MV).getParentFile()).read("file1.rpgsave"));
        assertEquals("game/save", AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV").get(0).zipPath);
        assertTrue(new File(dir, "save/file1.rpgsave").isFile());
    }

    @Test
    public void aFolderIsListedWithWhatLiesBesideTheExe() throws Exception {
        File dir = game("listed", "package.nw", zip("package.json", "index.html", "js/rmmz_core.js", "js/plugins/DKTools.js", "mods/a.js")), pages = unpacked(dir);
        AgvnUnpackFixtures.write(new File(dir, "Mods/b.js"), new byte[1]);
        AgvnUnpackFixtures.write(new File(dir, "movies/c.webm"), new byte[1]);
        assertEquals("[{\"name\":\"a.js\",\"dir\":false},{\"name\":\"b.js\",\"dir\":false}]", AgvnHtmlFs.list(pages, "/mods"));
        String top = AgvnHtmlFs.list(pages, "/");
        assertTrue(top, top.contains("\"movies\"") && top.contains("\"Game.exe\"") && !top.contains("\"agvn-web\""));
        String stamp = AgvnHtmlStamp.json(pages);
        assertTrue(stamp, stamp.contains("\"movies\"") && stamp.contains("\"b.js\"") && !stamp.contains("\"agvn-web\""));
    }

    @Test
    public void onlyNwjsOwnFilesAreLeftOut() throws Exception {
        String[] names = {"package.json", "index.html", "js/rmmz_core.js", "credits.html", "locales/en.json", "locales/vi/translation.json",
                "locales/vi.pak", "locales/vi.pak.info"};
        File pages = unpacked(game("texts", "package.nw", zip(names)));
        for (int i = 0; i < names.length; i++) assertEquals(names[i], i < 6, new File(pages, names[i]).exists());
    }

    @Test
    public void aTableThatDoesNotAddUpIsLeftAlone() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (String name : MV) files.put(name, content(name));
        File older = game("older", "Game.exe", enigma(files, 7));
        assertNull(AgvnWebPack.find(older, new File(older, "Game.exe")));
        byte[] cut = enigma(files, 0);
        File half = game("cut", "Game.exe", Arrays.copyOf(cut, cut.length - 40));
        assertNull(AgvnWebPack.find(half, new File(half, "Game.exe")));
    }

    /** An exe with the section .enigma1, then the table and the files; every other file packed. {@code off}: a wrong count. */
    private static byte[] enigma(Map<String, byte[]> files, int off) throws IOException {
        ByteBuffer pe = ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN);
        pe.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, 0x40).putInt(0x40, 0x4550);
        pe.putShort(0x44, (short) 0x14c).putShort(0x46, (short) 1).putShort(0x54, (short) 0xE0).putShort(0x58, (short) 0x10b);
        int section = 0x58 + 0xE0;
        for (int i = 0; i < 8; i++) pe.put(section + i, (byte) ".enigma1".charAt(i));
        pe.putInt(section + 20, 1024);

        ByteArrayOutputStream data = new ByteArrayOutputStream(), table = new ByteArrayOutputStream();
        Map<String, byte[]> outside = new LinkedHashMap<>();
        outside.put("other.txt", new byte[33]);
        node(table, "%SYSTEM FOLDER%", 1, 3, null, null);
        level(table, data, outside);
        node(table, "%DEFAULT FOLDER%", 0, 3, null, null);
        byte[] top = table.toByteArray();
        table.reset();
        int inside = level(table, data, files);
        ByteBuffer.wrap(top).order(ByteOrder.LITTLE_ENDIAN).putInt(top.length - 25 - 1 - 2 * 17 - 4, inside + off);

        byte[] nodes = join(top, table.toByteArray());
        // the first node begins with the last byte of the main one: its own first byte says nothing
        ByteBuffer head = ByteBuffer.allocate(80).order(ByteOrder.LITTLE_ENDIAN);
        head.put(AgvnUnpackFixtures.bytes("EVB\0"));
        head.putInt(64, nodes.length + 11).putInt(76, 2);
        return join(pe.array(), new byte[100], AgvnUnpackFixtures.bytes("EVB\0 but not the mark"), new byte[200], Arrays.copyOf(head.array(), 79),
                nodes, data.toByteArray());
    }

    /** The files and folders right in one folder; returns how many. */
    private static int level(ByteArrayOutputStream table, ByteArrayOutputStream data, Map<String, byte[]> files) throws IOException {
        Map<String, Map<String, byte[]>> folders = new LinkedHashMap<>();
        int count = 0;
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            int slash = e.getKey().indexOf('/');
            if (slash >= 0) {
                folders.computeIfAbsent(e.getKey().substring(0, slash), k -> new LinkedHashMap<>()).put(e.getKey().substring(slash + 1), e.getValue());
                continue;
            }
            byte[] stored = data.size() % 2 == 0 ? packed(e.getValue()) : e.getValue();
            node(table, e.getKey(), 0, 2, e.getValue(), stored);
            data.write(stored);
            count++;
        }
        for (Map.Entry<String, Map<String, byte[]>> e : folders.entrySet()) {
            ByteArrayOutputStream inner = new ByteArrayOutputStream();
            int inside = level(inner, data, e.getValue());
            node(table, e.getKey(), inside, 3, null, null);
            table.write(inner.toByteArray());
            count++;
        }
        return count;
    }

    private static void node(ByteArrayOutputStream table, String name, int count, int type, byte[] file, byte[] stored) throws IOException {
        table.write(ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putInt(12, count).array());
        table.write(name.getBytes(StandardCharsets.UTF_16LE));
        table.write(new byte[2]);
        table.write(type);
        table.write(file == null ? new byte[25] : ByteBuffer.allocate(53).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(2, file.length).putInt(49, stored.length).array());
    }

    /** In blocks of 9 bytes, letter by letter; the last block's record is cut short. */
    private static byte[] packed(byte[] file) throws IOException {
        ByteArrayOutputStream list = new ByteArrayOutputStream(), blocks = new ByteArrayOutputStream();
        for (int at = 0; at < file.length; at += 9) {
            AgvnAplibTest.Bits bits = new AgvnAplibTest.Bits(file[at]);
            for (int i = at + 1; i < Math.min(file.length, at + 9); i++) bits.literal(file[i]);
            byte[] block = bits.end();
            boolean last = at + 9 >= file.length;
            list.write(ByteBuffer.allocate(last ? 4 : 12).order(ByteOrder.LITTLE_ENDIAN).putInt(0, block.length).array());
            blocks.write(block);
        }
        return join(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(list.size() + 8).array(), list.toByteArray(), blocks.toByteArray());
    }
}
