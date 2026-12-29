/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.DefaultVersion;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The graphics drivers a phone may download: which phone gets which, the way back, and what a start does without one. */
public class AgvnDriverPartsTest {
    private static final AgvnDriverParts.Driver[] ALL = {AgvnDriverParts.TURNIP};

    @Test
    public void aSnapdragonGetsTheNewTurnip() {
        for (String chip : Arrays.asList("619", "650", "702", "710", "720", "722", "725", "730", "735", "740", "750", "810",
                "812", "825", "829", "830", "831", "840"))
            assertSame(chip, AgvnDriverParts.TURNIP, AgvnDriverParts.forPhone("Adreno (TM) " + chip, 34));
        for (String other : Arrays.asList("Adreno (TM) 540", "Adreno (TM) 845", "Adreno (TM) 850", "Adreno (TM) 7400",
                "PowerVR B-Series BXM-8-256", ""))
            assertNull(other, AgvnDriverParts.forPhone(other, 34));
        assertNull(AgvnDriverParts.forPhone(null, 34));
    }

    @Test
    public void aDriverIsKnownByTheNameItsFolderGets() {
        for (AgvnDriverParts.Driver d : ALL) assertSame(d, AgvnDriverParts.byId(d.id));
        for (String own : Arrays.asList("System", DefaultVersion.WRAPPER_ADRENO, "", "v863"))
            assertNull(own, AgvnDriverParts.byId(own));
        assertNull(AgvnDriverParts.byId(null));
        assertEquals("a Turnip reads the game's textures itself", "none",
                AgvnBcn.effective("auto", AgvnDriverParts.TURNIP.id));
    }

    @Test
    public void theTwoValuesOfAPartAreWrittenTogether() {
        for (AgvnDriverParts.Driver d : ALL) {
            assertEquals(d.id, d.part.published(), d.part.sha256.matches("[0-9a-f]{64}"));
            assertTrue("its download is not swept away", Arrays.asList(AgvnParts.ALL).contains(d.part));
            assertTrue(d.part.file, d.part.file.endsWith(".zip"));
        }
    }

    @Test
    public void theWayBackComesFirstAndOnce() {
        List<AgvnFixes.Fix> fixes = new ArrayList<>();
        for (String id : Arrays.asList("turnip-nolrz", "driver-other", "send-logs"))
            fixes.add(new AgvnFixes.Fix(id, id, "x"));
        AgvnDriverFix.backFirst(fixes, new AgvnFixes.Fix("driver-other", "back", "System"));
        assertEquals("driver-other turnip-nolrz send-logs", ids(fixes));
        assertEquals("System", fixes.get(0).to);
        AgvnDriverFix.backFirst(fixes, null); // no other driver opens this GPU
        assertEquals(3, fixes.size());
        fixes.remove(0); // tried already: still there for a game on a downloaded driver
        AgvnDriverFix.backFirst(fixes, new AgvnFixes.Fix("driver-other", "back", "System"));
        assertEquals("driver-other turnip-nolrz send-logs", ids(fixes));
    }

    private static String ids(List<AgvnFixes.Fix> fixes) {
        StringBuilder all = new StringBuilder();
        for (AgvnFixes.Fix fix : fixes) all.append(all.length() > 0 ? " " : "").append(fix.id);
        return all.toString();
    }

    @Test
    public void theTrialIsOnOnlyWhenTheGameRanWithIt() {
        String id = AgvnDriverParts.TURNIP.id;
        assertTrue(on(id, "vulkanVersion=1.3;version=" + id));
        assertFalse("put back at the start", on(id, "vulkanVersion=1.3;version=turnip26.2.0"));
        assertFalse(AgvnFixes.fits(AgvnDriverFix.ID, AgvnHtmlGame.RUNNER_HTML));
        assertTrue(AgvnFixHelp.text(AgvnDriverFix.ID) != 0);
    }

    private static boolean on(String to, String ran) {
        Map<String, String> settings = Collections.singletonMap("graphicsDriverConfig", ran);
        return AgvnRepairCheck.on(AgvnDriverFix.ID, to, settings, "dxvk", "", "version=System");
    }

    @Test
    public void theStartsBringItOrTheDriverFromBefore() throws Exception {
        assertTrue(source("agvn/PreLaunchCheck.java").contains("AgvnDriverFix.prepare(activity, shortcut,"));
        String start = source("XServerDisplayActivity.java");
        int read = start.indexOf("graphicsDriverConfig = shortcut.getExtra(\"graphicsDriverConfig\"");
        int fitted = start.indexOf("AgvnDriverFix.atLaunch(this, shortcut, graphicsDriverConfig);");
        assertTrue(read > 0 && fitted > read);
        assertTrue(fitted < start.indexOf("GraphicsDriverConfigDialog.parseGraphicsDriverConfig(graphicsDriverConfig);"));
    }

    private static String source(String path) throws Exception {
        byte[] bytes = Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + path).toPath());
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
