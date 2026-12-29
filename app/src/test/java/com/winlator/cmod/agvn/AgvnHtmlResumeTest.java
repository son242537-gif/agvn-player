/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

/** The place kept in an RPG Maker MV/MZ game: when it stays, when it goes, and at which battery it is asked for. */
public class AgvnHtmlResumeTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();
    private File dir;

    @Before
    public void folder() {
        dir = new File(tmp.getRoot(), "agvn/html-resume"); // made with the first write
    }

    private AgvnHtmlResumeFile open() {
        return new AgvnHtmlResumeFile(dir, "g1.agvn.game");
    }

    @Test
    public void aGameThePhoneEndedGoesOnNextTime() {
        AgvnHtmlResumeFile file = open();
        assertFalse(file.exists());
        assertEquals("", file.read());
        assertTrue(file.write("{}\nbản đồ 1"));
        assertTrue(file.write("{}\nbản đồ 2"));
        file.close(false); // the screen ended without the player quitting
        AgvnHtmlResumeFile next = open();
        assertTrue(next.exists());
        assertEquals("{}\nbản đồ 2", next.read());
        assertFalse(new AgvnHtmlResumeFile(dir, "g2.agvn.game").exists()); // another game's is its own
        assertEquals(1, dir.list().length); // no half-written file beside it
    }

    @Test
    public void quittingLeavesNothingAndNothingComesAfter() {
        AgvnHtmlResumeFile file = open();
        file.write("{}\na");
        file.close(true);
        assertFalse(file.write("{}\nb")); // the page is told it is hidden once more as the screen goes
        assertFalse(open().exists());
    }

    @Test
    public void quittingBeforeTheOfferKeepsItForNextTime() {
        open().write("{}\na");
        open().close(true); // quit while the game still loaded
        assertTrue(open().exists());
        AgvnHtmlResumeFile file = open();
        file.offered();
        file.close(true);
        assertFalse(open().exists());
    }

    @Test
    public void goingOnWithoutItDropsWhatWasOffered() {
        open().write("{}\na");
        AgvnHtmlResumeFile file = open();
        file.passed(); // another bar was up all the time, and the player never saw the question
        assertTrue(open().exists());
        file.offered();
        file.passed();
        assertFalse(open().exists());
    }

    @Test
    public void aPlaceThePlayerSavedAfterIsNotOffered() throws IOException {
        File saves = tmp.newFolder("save");
        assertTrue(open().write("{}\na"));
        long kept = open().time();
        assertTrue(open().stands(new File(saves, "none"))); // never saved
        for (String name : new String[] {"config.rpgsave", "global.rmmzsave", "fileMy Plugin Data.rpgsave"}) save(saves, name, kept + 60_000);
        save(saves, "file1.rpgsave", kept - 60_000);
        assertTrue(open().stands(saves));
        for (String name : new String[] {"file2.rpgsave", "file12.rmmzsave"}) {
            open().write("{}\na");
            save(saves, name, open().time() + 60_000);
            assertFalse(name, open().stands(saves));
            assertFalse(name, open().exists());
            save(saves, name, kept - 60_000);
        }
    }

    private static void save(File dir, String name, long time) throws IOException {
        File f = new File(dir, name);
        f.createNewFile();
        assertTrue(f.setLastModified(time));
    }

    @Test
    public void anEmptyTextIsNotKept() {
        AgvnHtmlResumeFile file = open();
        file.write("{}\na");
        assertFalse(file.write(""));
        assertFalse(file.write(null));
        assertEquals("{}\na", file.read());
    }

    @Test
    public void theBatteryAsksAtEachPercentFromTen() {
        assertFalse(AgvnHtmlResume.asks(11, 12, false));
        assertTrue(AgvnHtmlResume.asks(10, 11, false));
        assertFalse(AgvnHtmlResume.asks(10, 10, false)); // Android tells of its warmth and voltage too
        assertTrue(AgvnHtmlResume.asks(9, 10, false));
        assertFalse(AgvnHtmlResume.asks(9, 10, true)); // charging
        assertEquals(50, AgvnHtmlResume.percent(100, 200));
        assertEquals(100, AgvnHtmlResume.percent(-1, 100)); // the phone does not say
    }
}
