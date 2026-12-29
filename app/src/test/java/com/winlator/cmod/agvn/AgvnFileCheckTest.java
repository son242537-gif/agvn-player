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
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Locale;

/** "Kiểm tra tệp của game": which .sha256 is the game's, and which of its files are missing or changed. */
public class AgvnFileCheckTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File games, hoa;

    @Before
    public void folders() throws Exception {
        games = tmp.newFolder("AGVN");
        hoa = new File(games, "Hoa");
        file("Game.exe", "MZ");
        file("www/data/Map001.json", "{}");
        file("www/img/a.png", "png");
    }

    private void file(String path, String content) throws Exception {
        AgvnUnpackFixtures.write(new File(hoa, path), AgvnUnpackFixtures.bytes(content));
    }

    /** A line of a list, for a file with {@code content}. */
    private static String line(String content, String mark, String path) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(AgvnUnpackFixtures.bytes(content));
        return String.format("%064x", new BigInteger(1, hash)) + mark + path + "\n";
    }

    /** The list of the game as packed; {@code start}: what its paths begin with. */
    private static String listed(String start) throws Exception {
        return line("MZ", "  ", start + "Game.exe") + line("{}", "  ", start + "www/data/Map001.json") + line("png", "  ", start + "www/img/a.png");
    }

    private File list(File folder, String name, String text) throws Exception {
        return AgvnUnpackFixtures.write(new File(folder, name), AgvnUnpackFixtures.bytes(text));
    }

    private AgvnFileCheck check() {
        return AgvnFileCheck.run(hoa, new AgvnUnpackFixtures.Quiet());
    }

    @Test
    public void aGoodGameAndOneWithAChangedAndAMissingFile() throws Exception {
        list(games, "Hoa.sha256", listed("Hoa/"));
        AgvnUnpackFixtures.Quiet seen = new AgvnUnpackFixtures.Quiet();
        AgvnFileCheck check = AgvnFileCheck.run(hoa, seen);
        assertTrue(check.good());
        assertEquals(3, check.files);
        assertEquals("all bytes read", 7, seen.done);
        assertEquals(7, seen.total);

        file("www/data/Map001.json", "{ }");
        assertTrue(new File(hoa, "www/img/a.png").delete());
        file("www/save/file1.rpgsave", "a save is on no list");
        check = check();
        assertFalse(check.good());
        assertEquals("[www/img/a.png]", check.missing.toString());
        assertEquals("[www/data/Map001.json]", check.changed.toString());
    }

    @Test
    public void theListLiesBesideTheGameOrInIt() throws Exception {
        assertEquals("no list came with the game", 0, check().files);
        // paths from the game's folder, as some are made; its name in other letters
        File beside = list(games, "HOA.SHA256", listed(""));
        assertTrue(check().good());
        assertEquals(3, check().files);
        assertTrue(beside.delete());
        // in the folder: from there, or with the name the game had where it was packed
        File inside = list(hoa, "SHA.sha256", listed(""));
        assertEquals(3, check().files);
        list(hoa, "SHA.sha256", listed("Hoa v1.2 (PC)/"));
        assertEquals(3, check().files);
        assertTrue(inside.delete());
        // the exe lies deeper than the folder the list is of: all of the game is looked at
        list(games, "Hoa.sha256", listed("Hoa/"));
        file("Game.exe", "other");
        AgvnFileCheck check = AgvnFileCheck.run(new File(hoa, "www"), new AgvnUnpackFixtures.Quiet());
        assertEquals("[Game.exe]", check.changed.toString());
    }

    @Test
    public void aListOfAnotherGameIsNotUsed() throws Exception {
        // the same engine: files of the same names
        list(games, "Lan.sha256", line("MZ of Lan", "  ", "Lan/Game.exe") + line("[]", "  ", "Lan/www/data/Map001.json"));
        list(games, "Mai.sha256", line("MZ of Mai", "  ", "Game.exe"));
        list(games, "Lan.zip.sha256", line("zip", " *", "Lan.zip"));
        assertEquals(0, check().files);
        // one list for all that was delivered: only what it says of this game
        list(games, "SUMS.sha256", listed("Hoa/") + listed("Lan/") + line("zip", "  ", "Lan.zip"));
        assertEquals(3, check().files);
        assertTrue(check().good());
    }

    @Test
    public void aListOfOneFileDoesNotStandForTheGame() throws Exception {
        list(hoa, "Game.exe.sha256", line("MZ", " *", "Game.exe"));
        assertEquals("called as the file beside it: it says nothing of the others", 0, check().files);
        list(games, "Hoa.sha256", listed("Hoa/"));
        assertEquals("nor does it hide the game's own list", 3, check().files);
    }

    @Test
    public void aListIsReadAsItIsWritten() throws Exception {
        String unicode = AgvnUnpackFixtures.name("Truyện/đầu.txt", "Truyen/dau.txt"), hash = line("x", "", "").trim();
        File list = list(games, "a.sha256", "\uFEFF" + hash.toUpperCase(Locale.ROOT) + " *Hoa\\data\\b.bin\r\n# a remark\n\n"
                + line("x", "  ", "./" + unicode) + line("x", "  ", "../../Download/private.txt") + "0123  short.txt\n");
        assertEquals("[Hoa/data/b.bin, " + unicode + "]", AgvnFileList.read(list).keySet().toString());
        assertEquals(hash, AgvnFileList.read(list).get("Hoa/data/b.bin"));
        assertTrue("not there", AgvnFileList.read(new File(games, "none.sha256")).isEmpty());
    }

    @Test
    public void itStopsWhenCancelled() throws Exception {
        list(games, "Hoa.sha256", listed("Hoa/"));
        assertNull(AgvnFileCheck.run(hoa, new AgvnUnpack.Listener() {
            @Override
            public void onProgress(long doneBytes, long totalBytes, String name) {}

            @Override
            public boolean cancelled() {
                return true;
            }
        }));
    }
}
