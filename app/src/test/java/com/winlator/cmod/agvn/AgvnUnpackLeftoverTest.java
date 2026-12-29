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
import java.util.List;

/** What a stopped unpacking left in the games folder: found, measured and deleted, and nothing else is. */
public class AgvnUnpackLeftoverTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File games;

    @Before
    public void folders() throws Exception {
        games = tmp.newFolder("AGVN");
    }

    /** The folder an unpacking of {@code name} works in, as the app was ended in the middle of it. */
    private File stopped(String name, long began, String... files) throws Exception {
        File dir = AgvnUnpackFiles.begin(games, name);
        for (String file : files) AgvnUnpackFixtures.write(new File(dir, file), new byte[1000]);
        assertTrue(new File(dir, AgvnUnpack.NOMEDIA).setLastModified(began));
        return dir;
    }

    @Test
    public void onlyWhatAStoppedUnpackingLeftIsFound() throws Exception {
        assertTrue("no games folder yet", AgvnUnpackLeftover.find(new File(games, "none")).isEmpty());
        AgvnUnpackFixtures.write(new File(games, "Hoa/Game.exe"), new byte[5]);
        AgvnUnpackFixtures.write(new File(games, ".Khac/Game.exe"), new byte[5]); // hidden, not the app's
        AgvnUnpackFixtures.write(new File(games, "Hoa.agvn-dang-giai-nen/Game.exe"), new byte[5]); // not hidden
        AgvnUnpackFixtures.write(new File(games, ".Tep.agvn-dang-giai-nen"), new byte[5]); // a file
        AgvnUnpackFixtures.write(new File(games, "..agvn-dang-giai-nen/a.bin"), new byte[5]); // of no game
        AgvnUnpackFixtures.write(new File(games, ".Hoa.agvn-dang-giai-nen (2)/a.bin"), new byte[5]);
        assertTrue(AgvnUnpackLeftover.find(games).isEmpty());

        stopped("Hoa", 1_000_000_000_000L, "Game.exe", "www/data/a.json");
        stopped("Lan v1.2", 1_700_000_000_000L, "Lan.exe");
        List<AgvnUnpackLeftover> found = AgvnUnpackLeftover.find(games);
        assertEquals(2, found.size());
        assertEquals("the latest first", "Lan v1.2", found.get(0).name());
        assertEquals("Hoa", found.get(1).name());
        assertEquals("all its files, also those in folders", 2000, found.get(1).bytes());
    }

    @Test
    public void onlyWhatWasFoundIsDeleted() throws Exception {
        AgvnUnpackFixtures.write(new File(games, "Hoa/Game.exe"), new byte[5]);
        File dir = stopped("Hoa", 1_000_000_000_000L, "Game.exe", "www/data/a.json");
        AgvnUnpackLeftover left = AgvnUnpackLeftover.find(games).get(0);

        stopped("Hoa", 1_700_000_000_000L, "Game.exe"); // the same archive is being unpacked again by now
        assertFalse(left.delete());
        assertTrue(new File(dir, "Game.exe").isFile());
        assertFalse("another one: asked about on its own", left.key().equals(AgvnUnpackLeftover.find(games).get(0).key()));

        assertTrue(AgvnUnpackLeftover.find(games).get(0).delete());
        assertFalse(dir.exists());
        assertTrue("the game beside it stays", new File(games, "Hoa/Game.exe").isFile());
        assertTrue("already gone: nothing is left", left.delete());
    }

    @Test
    public void aLinkIsNotFollowed() throws Exception {
        File outside = tmp.newFolder("DCIM");
        AgvnUnpackFixtures.write(new File(outside, "anh.jpg"), new byte[700]);
        File dir = stopped("Hoa", 1_000_000_000_000L, "Game.exe");
        AgvnFilePasteTest.link(new File(dir, "link"), outside);
        AgvnFilePasteTest.link(new File(games, ".Anh.agvn-dang-giai-nen"), outside);
        List<AgvnUnpackLeftover> found = AgvnUnpackLeftover.find(games);
        assertEquals("a link with such a name is no folder of the app", 1, found.size());
        assertEquals(1000, found.get(0).bytes());
        assertTrue(found.get(0).delete());
        assertTrue(new File(outside, "anh.jpg").isFile());
    }

    @Test
    public void theArchiveIsTheOneNotedWhenItBegan() throws Exception {
        File archive = AgvnUnpackFixtures.write(new File(tmp.newFolder("Download"), "Hoa v1.zip"), new byte[5]);
        long noted = 1_700_000_000_000L;
        String note = AgvnUnpackLeftover.note(archive, noted);
        stopped("Hoa", noted - 1000, "Game.exe"); // a time in steps of two seconds
        AgvnUnpackLeftover left = AgvnUnpackLeftover.find(games).get(0);
        assertEquals(archive.getAbsoluteFile(), left.archive(note));
        assertNull("an unpacking that began after this one", left.archive(AgvnUnpackLeftover.note(archive, noted + 60_000)));
        assertNull("from a version that noted nothing", left.archive(null));
        assertNull(left.archive("?|" + archive));
        assertTrue(archive.delete());
        assertNull("deleted since", left.archive(note));
    }

    @Test
    public void aStoppedCopyIsFoundWhereItWasNoted() throws Exception {
        File download = tmp.newFolder("Download"), work = new File(download, AgvnFilePaste.PARTIAL);
        String note = AgvnUnpackLeftover.copying(work, "Hoa", 1_700_000_000_000L);
        assertNull("it ended", AgvnUnpackLeftover.ofCopy(note));
        AgvnUnpackFixtures.write(new File(work, "www/a.bin"), new byte[1000]);
        AgvnUnpackLeftover left = AgvnUnpackLeftover.ofCopy(note);
        assertEquals("Hoa", left.name());
        assertEquals(1000, left.bytes());
        assertFalse("a later one there is asked about on its own", left.key().equals(AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(work, "Hoa", 5)).key()));
        assertTrue(left.delete());
        assertFalse(work.exists());

        // of a patch only what was not copied yet: what it replaced is the game's
        File game = new File(games, "Hoa"), staging = AgvnPatch.staging(game), old = new File(staging.getParentFile(), "1/cu");
        AgvnUnpackFixtures.write(new File(staging, "ban va/a.dll"), new byte[10]);
        AgvnUnpackFixtures.write(new File(old, "a.dll"), new byte[10]);
        assertTrue(AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(staging, "viet.zip", 1)).delete());
        assertTrue(new File(old, "a.dll").isFile());

        // of a web game only the pages that were not all unpacked
        File pages = new File(games, "Hoa/agvn-web"), half = AgvnWebPackPlace.work(new File(games, "Hoa"));
        AgvnUnpackFixtures.write(new File(pages, "index.html"), new byte[10]);
        AgvnUnpackFixtures.write(new File(half, "www/a.bin"), new byte[10]);
        assertNull(AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(pages, "Hoa", 1)));
        assertTrue(AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(half, "Hoa", 1)).delete());
        assertTrue(new File(pages, "index.html").isFile());

        // nothing else is taken for one, whatever a note says
        for (File other : new File[]{old, old.getParentFile(), staging.getParentFile(), game, download})
            assertNull(other.getPath(), AgvnUnpackLeftover.ofCopy(AgvnUnpackLeftover.copying(other, "x", 1)));
        assertNull(AgvnUnpackLeftover.ofCopy("?\n" + work + "\nx"));
        assertNull(AgvnUnpackLeftover.ofCopy(""));
        AgvnFilePasteTest.link(work, game);
        assertNull("a link", AgvnUnpackLeftover.ofCopy(note));
    }
}
