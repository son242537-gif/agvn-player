/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The session summary says in words why Android ended the app. */
public class AgvnExitReasonTest {
    @Test
    public void killedAppsAreExplained() {
        assertTrue(AgvnExitReason.describe(2).contains("SIGKILL"));
        assertTrue(AgvnExitReason.describe(2).contains("HyperOS"));
        assertEquals("app đang mở", AgvnExitReason.importance(100));
        assertEquals("chạy nền có thông báo giữ app", AgvnExitReason.importance(125));
        assertEquals("app vẫn hiện trên màn hình", AgvnExitReason.importance(200));
        assertEquals("chạy nền, không được giữ", AgvnExitReason.importance(300));
    }

    @Test
    public void android17sRamLimitIsOneReasonHoweverItIsTold() {
        // Android 17 and its first update: "other" (13), the limiter in the description; then a reason of its own
        assertEquals(17, new AgvnExitReason.Exit(13, 100, "[MemoryLimiter:AnonSwap] 5243904kB").cause());
        assertEquals(17, new AgvnExitReason.Exit(17, 125, null).cause());
        assertTrue(AgvnExitReason.describe(17).contains("app dùng quá mức RAM máy cho phép"));
        assertEquals("other, for something else", 13, new AgvnExitReason.Exit(13, 100, "system update done").cause());
        assertEquals("Lý do khác (13)", AgvnExitReason.describe(13));
        assertEquals(3, new AgvnExitReason.Exit(3, 100, null).cause());
        assertTrue(AgvnExitReason.describe(18).contains("ANOMALY"));
    }
}
