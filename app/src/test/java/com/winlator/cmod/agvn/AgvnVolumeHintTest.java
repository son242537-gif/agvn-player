/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A game started with the phone's volume at zero: the player is told, and not at every game (01/12/2026). */
public class AgvnVolumeHintTest {
    private static final long NOW = 1_800_000_000_000L, HOUR = 3600_000L;

    @Test
    public void aSilentPhoneIsSaidOnceADay() {
        assertTrue("never told", AgvnVolumeHint.due(true, NOW, 0));
        assertFalse("the volume is up: nothing to say", AgvnVolumeHint.due(false, NOW, 0));
        assertFalse("told an hour ago, at another game", AgvnVolumeHint.due(true, NOW, NOW - HOUR));
        assertFalse(AgvnVolumeHint.due(true, NOW, NOW - 23 * HOUR));
        assertTrue("a day later, still silent", AgvnVolumeHint.due(true, NOW, NOW - 24 * HOUR));
        assertTrue("the phone's clock was set back: not silent for ever", AgvnVolumeHint.due(true, NOW, NOW + HOUR));
    }
}
