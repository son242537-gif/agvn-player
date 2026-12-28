/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** When the layer over a stopped game shows: ⏸ is pressed in the menu, which has to close first. */
public class AgvnPausedCoverTest {
    @Test
    public void aStoppedGameIsCovered() {
        assertTrue(AgvnPausedCover.up(true, 0f));
        assertFalse(AgvnPausedCover.up(false, 0f));
    }

    @Test
    public void theMenuIsNeverUnderTheCover() {
        assertFalse("⏸ was just pressed, the menu is still open", AgvnPausedCover.up(true, 1f));
        assertFalse("Back opens the menu over a stopped game", AgvnPausedCover.up(true, 0.01f));
        assertFalse(AgvnPausedCover.up(false, 1f));
    }
}
