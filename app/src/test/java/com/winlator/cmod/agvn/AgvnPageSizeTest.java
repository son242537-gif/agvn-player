/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public class AgvnPageSizeTest {
    @Test
    public void theLogsNameThePageAndWhatALargeOneMeans() {
        assertEquals("Trang nhớ: 4 KB", AgvnPageSize.line(4096));
        assertEquals("Trang nhớ: ?", AgvnPageSize.line(0));
        assertTrue(AgvnPageSize.line(16384).startsWith("Trang nhớ: 16 KB (Wine của app"));
        assertFalse(AgvnPageSize.large(4096));
        assertFalse("not known: nothing is said", AgvnPageSize.large(0));
        assertTrue(AgvnPageSize.large(16384));
    }

    @Test
    public void everyLogHasItAndAWindowsGameIsAsked() throws Exception {
        for (String file : new String[]{"AgvnDeviceReport", "AgvnSessionLog", "DiagnosticsExporter"})
            assertTrue(file, source(file).contains("AgvnPageSize.line(AgvnPageSize.bytes())"));
        assertTrue(source("PreLaunchCheck").contains("AgvnPageSize.ask(activity, shortcut, runner,"));
        String ask = source("AgvnPageSize");
        assertTrue("not a Chạy nhẹ game, nor one that ran well here", ask.contains("AgvnHtmlGame.isLight(runner) || AgvnGoodConfig.hasGood("));
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")), StandardCharsets.UTF_8);
    }
}
