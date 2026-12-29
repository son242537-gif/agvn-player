/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** The sentences of "Khung đọc" ({@link AgvnReadFrame}), and what is kept of how the player has it. */
public class AgvnLinesTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theLatestIsLastAndTheSameAgainIsNotNew() {
        AgvnLines lines = new AgvnLines();
        assertNull(lines.last());
        assertNull("no words", lines.add("Lan", " \n\u3000"));
        assertEquals("Xin chào.", lines.add("Lan", "Xin chào."));
        assertNull(lines.add("Lan", "Xin chào.\n"));
        assertEquals("Another speaker's", "Xin chào.", lines.add("", "Xin chào."));
        assertEquals("Trời mưa.\nVề thôi.", lines.add(null, "\u3000Trời mưa. \n\n  Về thôi. "));
        assertEquals("[Lan: Xin chào., Xin chào., Trời mưa.\nVề thôi.]", lines.all().toString());
    }

    @Test
    public void aSentenceThatGrowsStaysOneAndOnlyItsNewPartIsRead() {
        AgvnLines lines = new AgvnLines();
        lines.add("Lan", "Tôi nghĩ...");
        assertEquals("mưa rồi.", lines.add("Lan", "Tôi nghĩ...\nmưa rồi."));
        assertEquals(1, lines.all().size());
        assertEquals("Tôi nghĩ...\nmưa rồi.", lines.last().what);
    }

    /** RPG Maker MV/MZ closes its window after each message: the next one is whole, though it begins with the last. */
    @Test
    public void afterTheWindowClosedASentenceIsNew() {
        AgvnLines lines = new AgvnLines();
        lines.add("", "Không");
        lines.over();
        assertEquals("Không được đâu!", lines.add("", "Không được đâu!"));
        assertNull("the same window", lines.add("", "Không được đâu!"));
        lines.over();
        lines.add("", "...");
        lines.over();
        assertEquals("said twice", "...", lines.add("", "..."));
        assertEquals("[Không, Không được đâu!, ..., ...]", lines.all().toString());
    }

    @Test
    public void theOldestGo() {
        AgvnLines lines = new AgvnLines();
        for (int i = 0; i < AgvnLines.MOST + 5; i++) lines.add("", "Câu " + i + ".");
        assertEquals(AgvnLines.MOST, lines.all().size());
        assertEquals("Câu 5.", lines.all().get(0).what);
    }

    /** Read back from the file, as the game's next start does. */
    @Test
    public void theFrameIsKeptForEachGameAndItsLettersForAll() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(tmp.getRoot());
        assertFalse("off until the player turns it on", prefs.readFrame("a"));
        assertEquals(24, prefs.readSize());
        prefs.setReadFrame("a", true);
        prefs.setReadSize(30);
        prefs = new AgvnLightPrefs(tmp.getRoot());
        assertTrue(prefs.readFrame("a"));
        assertFalse(prefs.readFrame("b"));
        assertEquals(30, prefs.readSize());
        prefs.setReadSize(100);
        assertEquals(40, prefs.readSize());
        prefs.setReadSize(2);
        assertEquals(16, prefs.readSize());
        prefs.setReadFrame("a", false);
        assertFalse(new AgvnLightPrefs(tmp.getRoot()).readFrame("a"));
    }
}
