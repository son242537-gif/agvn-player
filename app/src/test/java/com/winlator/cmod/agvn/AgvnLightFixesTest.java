/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** "Chạy nhẹ" among the fixes of a game on Windows that is slow, black, frozen or closes by itself. */
public class AgvnLightFixesTest {
    private static final List<String> ENGINES = Arrays.asList("rgss-light", "easyrpg-light", "renpy-light");
    /** What changes the graphics driver, DXVK or how Turnip draws. */
    private static final List<String> DRIVER = Arrays.asList("driver-other", "dxvk-other", "dxvk-arm64ec", "wined3d",
            "render-gmem", "render-auto", "render-sysmem", "godot-renderer", "godot-angle");
    private static AgvnProblemCatalog catalog;

    @BeforeClass
    public static void load() throws IOException {
        File json = new File("src/main/assets/" + AgvnProblemCatalog.ASSET);
        try (Reader in = Files.newBufferedReader(json.toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
    }

    private static void assertBeforeTheDriver(String problem, String light) {
        List<String> fixes = catalog.byId(problem).fixes;
        int at = fixes.indexOf(light);
        assertTrue(problem + " has no " + light, at >= 0);
        for (String driver : DRIVER) {
            int other = fixes.indexOf(driver);
            assertTrue(problem + ": " + light + " after " + driver, other < 0 || at < other);
        }
    }

    /** An old RPG Maker game had it only when it closed by itself or did not open. */
    @Test
    public void aSlowBlackOrFrozenGameHasItBeforeTheDriver() {
        for (String problem : Arrays.asList("slow-gpu", "slow-cpu", "slow", "slow-unknown", "report-slow", "report-black",
                "report-freeze", "deadlock", "froze-loading", "froze-waiting", "swapchain-frozen", "report-crash",
                "crash", "no-start"))
            for (String light : ENGINES) assertBeforeTheDriver(problem, light);
    }

    @Test
    public void aSlowBlackOrFrozenPageGameHasItsPageBeforeTheDriver() {
        for (String problem : Arrays.asList("slow-gpu", "slow-cpu", "slow", "slow-unknown", "report-slow", "report-black",
                "report-freeze", "deadlock", "froze-loading", "froze-waiting", "swapchain-frozen", "no-start"))
            assertBeforeTheDriver(problem, "page-light");
    }

    /** Another entry's settings (AgvnGameTwin) are no answer to a game that only loads slowly, as before. */
    @Test
    public void chayNheIsNoSettingOfWines() {
        assertFalse(AgvnFixes.changesSettings(catalog.byId("froze-loading").fixes));
        assertTrue(AgvnFixes.changesSettings(catalog.byId("froze-waiting").fixes));
    }

    /** The bar over a slow game asks them where it is called, off the UI thread: they read the game's folder. */
    @Test
    public void theSlowBarReadsNoFolderOnTheUiThread() throws IOException {
        String bar = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnSlowBar.java").toPath()), StandardCharsets.UTF_8);
        int fixes = bar.indexOf("AgvnFixes.applicable("), ui = bar.indexOf("a.runOnUiThread(");
        assertTrue(fixes > 0 && fixes < ui);
        assertEquals("asked once", fixes, bar.lastIndexOf("AgvnFixes.applicable("));
    }
}
