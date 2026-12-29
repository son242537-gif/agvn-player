/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The columns of the library on phones and tablets ({@link AgvnCardSize}). */
public class AgvnCardSizeTest {
    /** As GridCells.Adaptive counts them, with the library's 14 dp at each side and 10 dp between. */
    private static int columns(AgvnCardSize size, boolean covers, int width, int height, float font) {
        return Math.max(1, (width - 28 + 10) / (size.cell(covers, Math.min(width, height), font) + 10));
    }

    @Test
    public void aPhoneKeepsWhatItHad() {
        for (AgvnCardSize size : AgvnCardSize.values()) {
            assertEquals(2, columns(size, true, 393, 851, 1f));
            assertEquals("lying on its side", 4, columns(size, true, 851, 393, 1f));
            assertEquals("large letters", 240, size.cell(true, 393, 1.5f));
            assertEquals(1, columns(size, false, 393, 851, 1f));
        }
    }

    @Test
    public void aTabletHasFewerAndLargerCovers() {
        assertEquals("7 before", 5, columns(AgvnCardSize.MEDIUM, true, 1280, 800, 1f));
        assertEquals("4 before", 3, columns(AgvnCardSize.MEDIUM, true, 800, 1280, 1f));
        assertEquals("a folding phone, open", 2, columns(AgvnCardSize.MEDIUM, true, 673, 841, 1f));
        assertEquals("as before for who wants many", 6, columns(AgvnCardSize.SMALL, true, 1280, 800, 1f));
        assertEquals(4, columns(AgvnCardSize.LARGE, true, 1280, 800, 1f));
        assertEquals("the words need the room", 240, AgvnCardSize.SMALL.cell(true, 800, 1.5f));
        assertEquals("the list has its own", 360, AgvnCardSize.LARGE.cell(false, 800, 1f));
    }

    @Test
    public void theChoiceIsKept() {
        assertEquals(AgvnCardSize.LARGE, AgvnCardSize.of("LARGE"));
        assertEquals(AgvnCardSize.MEDIUM, AgvnCardSize.of(null));
        assertEquals(AgvnCardSize.MEDIUM, AgvnCardSize.of("HUGE"));
        assertTrue(AgvnCardSize.wide(600));
        assertFalse(AgvnCardSize.wide(599));
    }
}
