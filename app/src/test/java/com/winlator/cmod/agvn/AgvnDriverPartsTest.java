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
import java.util.Properties;

/** The graphics drivers a phone may download: which phone gets which, the way back, and what a start does without one. */
public class AgvnDriverPartsTest {
    private static final AgvnDriverParts.Driver[] ALL = {AgvnDriverParts.TURNIP, AgvnDriverParts.PANVK,
            AgvnDriverParts.RADV};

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
    public void aMaliGetsPanvkWhenItsKernelIsNewEnough() {
        for (String chip : Arrays.asList("G52 MC2", "G57", "G68 MC4", "G78 MP20", "G610 MC6", "G615-Immortalis MC11",
                "G715", "G720-Immortalis MC12", "G925-Immortalis MC12", "G1-Ultra MC12"))
            assertSame(chip, AgvnDriverParts.PANVK, AgvnDriverParts.forPhone("Mali-" + chip, 31));
        for (String other : Arrays.asList("Mali-T860", "Mali-G310", "Mali-G1-Pro"))
            assertNull(other, AgvnDriverParts.forPhone(other, 34));
        assertNull("Android 11", AgvnDriverParts.forPhone("Mali-G57", 30));

        int old = 1 << 16 | 33, fresh = 1 << 16 | 34, before = 11 << 16 | 38; // G57's kernel driver counts from 11.x
        for (String chip : Arrays.asList("Mali-G615", "Mali-G715-Immortalis MC11", "Mali-G720", "Mali-G925", "Mali-G1-Ultra")) {
            assertFalse(chip, AgvnKbase.fits(chip, old));
            assertTrue(chip, AgvnKbase.fits(chip, fresh));
        }
        assertTrue(AgvnKbase.fits("Mali-G610", old));
        assertTrue(AgvnKbase.fits("Mali-G57", before));
        assertFalse("an app may not open it, or it did not answer", AgvnKbase.fits("Mali-G57", 0));
        assertEquals("1.34", AgvnKbase.name(fresh));
    }

    @Test
    public void anXclipseGetsRadvWithoutRayTracingWhereThatHangs() {
        String radv = AgvnDriverParts.RADV.id, rays = "VK_KHR_ray_tracing_pipeline,VK_KHR_ray_query,VK_KHR_acceleration_structure";
        for (String chip : Arrays.asList("530", "540", "550", "920", "940", "950", "960")) {
            String gpu = "Samsung Xclipse " + chip;
            assertSame(chip, AgvnDriverParts.RADV, AgvnDriverParts.forPhone(gpu, 34));
            assertNull("Android 13", AgvnDriverParts.forPhone(gpu, 33));
            boolean hangs = chip.equals("950") || chip.equals("960");
            assertEquals(chip, hangs ? rays : "", AgvnDriverParts.hidden(radv, gpu, ""));
            assertEquals("the phone's own driver", "", AgvnDriverParts.hidden("System", gpu, ""));
        }
        assertEquals("the game's own stay, none twice", "VK_KHR_ray_query,VK_KHR_ray_tracing_pipeline,VK_KHR_acceleration_structure",
                AgvnDriverParts.hidden(radv, "Xclipse 960", "VK_KHR_ray_query"));
        assertNull(AgvnDriverParts.forPhone("Xclipse 970", 34));
        assertEquals("System", AgvnDriverParts.forDisplay(radv));
        assertEquals("it reads textures as they are", "none", AgvnBcn.effective("full", radv));
    }

    @Test
    public void theAppItselfStaysOnTheMaliPhonesOwnDriver() {
        assertEquals("System", AgvnDriverParts.forDisplay(AgvnDriverParts.PANVK.id));
        for (String same : Arrays.asList("System", DefaultVersion.WRAPPER_ADRENO, AgvnDriverParts.TURNIP.id, "v863"))
            assertEquals(same, AgvnDriverParts.forDisplay(same));
        assertNull(AgvnDriverParts.forDisplay(null));
        assertEquals("it unpacks textures itself", "none", AgvnBcn.effective("auto", AgvnDriverParts.PANVK.id));
        assertEquals("auto", AgvnBcn.effective("auto", "System"));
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
        AgvnDriverFix.backFirst(fixes, new AgvnFixes.Fix("driver-other", "back", "System"), Collections.emptySet());
        assertEquals("driver-other turnip-nolrz send-logs", ids(fixes));
        assertEquals("System", fixes.get(0).to);
        AgvnDriverFix.backFirst(fixes, null, Collections.emptySet()); // no other driver opens this GPU
        assertEquals(3, fixes.size());
    }

    /** "Vẫn còn lỗi" puts the game back on its downloaded driver each time: the way back was then tried for ever. */
    @Test
    public void everyFixGetsItsTurnOnADownloadedDriver() {
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-flicker", Collections.emptyMap());
        StringBuilder order = new StringBuilder();
        for (int answers = 0; answers < 5; answers++) {
            List<AgvnFixes.Fix> left = new ArrayList<>(); // as AgvnFixes.applicable makes it for AgvnRepair.left
            for (String id : Arrays.asList("turnip-nolrz", "driver-other", "present-sync"))
                if (!AgvnRepair.tried(state).contains(id)) left.add(new AgvnFixes.Fix(id, id, "x"));
            AgvnDriverFix.backFirst(left, new AgvnFixes.Fix("driver-other", "back", "System"), AgvnRepair.tried(state));
            if (left.isEmpty()) break; // "đã thử hết cách"
            AgvnRepair.trying(state, left.get(0));
            order.append(left.get(0).id).append(' ');
        }
        assertEquals("driver-other turnip-nolrz present-sync ", order.toString());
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
