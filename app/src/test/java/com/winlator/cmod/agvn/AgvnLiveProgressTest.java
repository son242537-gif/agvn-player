/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AgvnLiveProgressTest {
    /** Android shows the chip's text whole only when it has fewer than seven characters. */
    @Test
    public void theChipSaysThePercent() {
        assertEquals("42%", AgvnLiveProgress.chip(427));
        assertEquals("0%", AgvnLiveProgress.chip(5));
        assertEquals("100%", AgvnLiveProgress.chip(1000));
        assertEquals("100%", AgvnLiveProgress.chip(1200));
    }

    @Test
    public void workWithoutAPercentHasNone() {
        assertNull(AgvnLiveProgress.chip(0));
        assertNull(AgvnLiveProgress.chip(-1));
    }
}
