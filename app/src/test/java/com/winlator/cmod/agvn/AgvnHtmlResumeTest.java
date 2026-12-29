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
