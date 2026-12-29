/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The bar over a Windows game shows every button on any screen width. */
public class AgvnBarRowsTest {
    /** ⌨ ✎ 👁 🗂 ⛶ 🩺 ✕ ☰ in Vietnamese, about, in dp. */
    private static final int[] BAR = {54, 68, 62, 54, 54, 100, 82, 54};

    @Test
    public void oneRowOnAPhoneHeldSideways() {
        assertArrayEquals(new int[8], AgvnBarRows.rows(BAR, 640));
        assertEquals(528, AgvnBarRows.width(BAR, AgvnBarRows.rows(BAR, 640), 0));
    }

    @Test
    public void whatDoesNotFitGoesOnANextRow() {
        for (int screen : new int[]{320, 360, 411, 480}) {
            int[] rows = AgvnBarRows.rows(BAR, screen);
            assertTrue(screen + " dp", rows[7] >= 1);
            for (int row = 0; row <= rows[7]; row++) {
                int width = AgvnBarRows.width(BAR, rows, row);
                assertTrue(screen + " dp, row " + row + ": " + width, width > 0 && width <= screen);
            }
        }
    }

    @Test
    public void aButtonWiderThanTheScreenHasItsOwnRow() {
        assertArrayEquals(new int[]{0, 1, 2}, AgvnBarRows.rows(new int[]{54, 400, 54}, 360));
        assertArrayEquals(new int[]{0, 1}, AgvnBarRows.rows(new int[]{400, 54}, 360));
    }
}
