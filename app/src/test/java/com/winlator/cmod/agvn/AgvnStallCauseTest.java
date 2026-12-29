/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** What a "Đứng hình" line says the game did meanwhile. */
public class AgvnStallCauseTest {
    @Test
    public void theGameWorkedOrWaited() {
        assertEquals("; lúc đó luồng chính của game dùng 95%, cả game 140% một nhân CPU: game đang bận tính hoặc nạp",
                AgvnStallCause.words(0.95, 1.4));
        assertTrue("a loading thread", AgvnStallCause.words(0.02, 0.9).endsWith("chờ một luồng khác của game làm việc"));
        assertTrue("this one may be the limit's", AgvnStallCause.words(0, 0.03).endsWith("game đứng chờ, gần như không chạy"));
        assertTrue(AgvnStallCause.words(0.2, 0.3).endsWith("game chạy rất ít"));
        assertTrue("clock ticks round", AgvnStallCause.words(-0.01, 0).contains("dùng 0%"));
    }

    @Test
    public void nothingIsSaidOfAGameNotKnownYet() {
        AgvnStallCause.game = null;
        AgvnStallCause cause = new AgvnStallCause();
        cause.onFrame(1, 0);
        assertEquals("", cause.after(2_000_000_000L, 0));
    }
}
