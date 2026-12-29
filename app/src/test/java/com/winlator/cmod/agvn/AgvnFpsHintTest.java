package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** "Try 60": only on a strong phone, and only under a limit that holds the game back. */
public class AgvnFpsHintTest {
    @Test
    public void onlyWhereTheLimitHoldsAStrongPhoneBack() {
        assertTrue("where such a phone starts", AgvnFpsHint.helps(DeviceTier.FLAGSHIP, AgvnQuality.Level.HIGH.fps));
        assertFalse(AgvnFpsHint.helps(DeviceTier.FLAGSHIP, 60));
        assertFalse(AgvnFpsHint.helps(DeviceTier.FLAGSHIP, 90));
        assertFalse("no limit", AgvnFpsHint.helps(DeviceTier.FLAGSHIP, 0));
        assertFalse(AgvnFpsHint.helps(DeviceTier.TRUNG_BINH, 30));
        assertFalse(AgvnFpsHint.helps(DeviceTier.YEU, 20));
    }

    @Test
    public void theStartLimitItselfStays() {
        assertEquals(30, AgvnQuality.Level.HIGH.fps);
    }
}
