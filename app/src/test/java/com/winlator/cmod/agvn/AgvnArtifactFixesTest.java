/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What "Tự sửa lỗi" tries for black spots, stripes and wrong colours, and in which order. */
public class AgvnArtifactFixesTest {
    private static final String A710 = "Adreno (TM) 710";
    private static AgvnProblemCatalog catalog;
    private static List<String> fixes;

    @BeforeClass
    public static void load() throws Exception {
        try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath(),
                StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        fixes = catalog.byId("report-artifacts").fixes;
    }

    /** AgvnTurnipTiles: the chips on which Turnip leaves old tiles in the picture draw without tiles first. */
    @Test
    public void chipsWithTurnipsTileFaultDrawWithoutTilesFirst() throws Exception {
        assertNotEquals("the list itself does not change", "render-sysmem", fixes.get(0));
        List<String> others = new ArrayList<>(fixes);
        assertTrue(others.remove("render-sysmem"));
        for (String gpu : Arrays.asList(A710, "Adreno (TM) 720", "Adreno (TM) 722")) {
            List<String> order = AgvnTurnipTiles.order(fixes, gpu, "", "");
            assertEquals(gpu, "render-sysmem", order.get(0));
            assertEquals(gpu + ": then the others as they were", others, order.subList(1, order.size()));
        }
        for (String gpu : Arrays.asList("Adreno (TM) 702", "Adreno (TM) 725", "Adreno (TM) 730", "Adreno (TM) 810",
                "Adreno (TM) 830", "Adreno (TM) 642L", "Mali-G710 MC10", "Mali-G720 MC12", "", null))
            assertEquals(gpu, fixes, AgvnTurnipTiles.order(fixes, gpu, "", ""));
        String list = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnFixes.java")
                .toPath()), StandardCharsets.UTF_8);
        assertTrue("the buttons come in that order", list.contains("AgvnTurnipTiles.order(a, s, finding)"));
    }

    /** "Chế độ dựng hình" of the game's settings: Gmem and the autotuner are the player's choice. */
    @Test
    public void theDrawingModeThePlayerChoseIsNotTheFirstToGo() {
        for (String env : Arrays.asList("TU_DEBUG=gmem", "WINEESYNC=1 TU_DEBUG=noconform,gmem", "TU_AUTOTUNE_ALGO=profiled"))
            assertEquals(env, fixes, AgvnTurnipTiles.order(fixes, A710, env, ""));
        assertEquals("its container's", fixes, AgvnTurnipTiles.order(fixes, A710, "WINEESYNC=1", "noconform,gmem"));
        // flags that choose no mode change nothing, and stay beside the fix's
        assertEquals("render-sysmem", AgvnTurnipTiles.order(fixes, A710, "TU_DEBUG=nolrz", "").get(0));
        assertEquals("TU_DEBUG=nolrz,sysmem", AgvnFixEdits.withRenderMode("TU_DEBUG=nolrz", "", "sysmem"));
    }

    /** Stripes and torn pictures can be frames shown before the GPU drew them, as flicker and a black screen can. */
    @Test
    public void framesShownTooSoonHaveTheirFix() {
        for (String id : Arrays.asList("report-flicker", "report-black", "report-artifacts"))
            assertTrue(id, catalog.byId(id).fixes.contains("present-sync"));
        // the game waits for each frame with it: after the driver's known faults, before another DXVK or driver
        int at = fixes.indexOf("present-sync");
        for (String before : Arrays.asList("turnip-nolrz", "turnip-noubwc", "render-sysmem", "bcn-full"))
            assertTrue(before, fixes.indexOf(before) < at);
        for (String after : Arrays.asList("dxvk-other", "driver-other")) assertTrue(after, fixes.indexOf(after) > at);
    }
}
