/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.KeyValueSet;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** DXVK 3 and VKD3D 3: only on Proton 11 with a new driver, and never without their files. */
public class AgvnDxvk3Test {
    private static final String NEW = "2.3.1";

    @Test
    public void itNeedsProton11AndADriverWithVulkan14() {
        List<String> all = new ArrayList<>(AgvnDxvk3.NEEDS);
        all.add("VK_KHR_swapchain");
        assertTrue(AgvnDxvk3.fits(true, "1.4.335", all));
        assertTrue(AgvnDxvk3.fits(true, "1.10.2", all));
        assertFalse("Proton 9 or 10", AgvnDxvk3.fits(false, "1.4.335", all));
        for (String old : new String[]{"1.3.289", "1.1.0", "Unknown", "", null})
            assertFalse(old, AgvnDxvk3.fits(true, old, all));
        for (String missing : AgvnDxvk3.NEEDS) {
            List<String> less = new ArrayList<>(all);
            less.remove(missing);
            assertFalse(missing, AgvnDxvk3.fits(true, "1.4.335", less));
        }
        assertFalse("the driver did not answer", AgvnDxvk3.fits(true, "1.4.335", Collections.emptyList()));
    }

    /** "DXVK, VKD3D, Vulkan the wrapper shows" a start gets. */
    private static String start(String dxvk, String vkd3d, boolean dxvk3, boolean vkd3d3) {
        KeyValueSet config = new KeyValueSet("version=" + dxvk + ",vkd3dVersion=" + vkd3d + ",async=0");
        Map<String, String> driver = new HashMap<>(Collections.singletonMap("vulkanVersion", "1.3"));
        AgvnDxvk3.fit(config, driver, dxvk3, vkd3d3);
        return config.get("version") + ", " + config.get("vkd3dVersion") + ", " + driver.get("vulkanVersion");
    }

    @Test
    public void aStartGetsThePairOrTheAppsOwn() {
        assertEquals(AgvnDxvk3.DXVK + ", None, 1.4", start(AgvnDxvk3.DXVK, "None", true, false));
        assertEquals("a DirectX 12 game", AgvnDxvk3.DXVK + ", " + AgvnDxvk3.VKD3D + ", 1.4",
                start(AgvnDxvk3.DXVK, AgvnVkd3d.VERSION, true, true));
        assertEquals("VKD3D 3 is not there", AgvnDxvk3.DXVK + ", " + AgvnVkd3d.VERSION + ", 1.4",
                start(AgvnDxvk3.DXVK, AgvnVkd3d.VERSION, true, false));
        assertEquals("moved to another Wine", NEW + ", " + AgvnVkd3d.VERSION + ", 1.3",
                start(AgvnDxvk3.DXVK, AgvnDxvk3.VKD3D, false, false));
        assertEquals("VKD3D 3 alone, as the player chose", NEW + ", " + AgvnDxvk3.VKD3D + ", 1.3",
                start(NEW, AgvnDxvk3.VKD3D, true, true));
        for (String other : Arrays.asList(NEW, "1.10.3", "3.2.1", "3.2.1-arm64ec"))
            assertEquals("not ours", other + ", 2.8, 1.3", start(other, "2.8", false, false));
    }

    @Test
    public void bothPartsAreInTheListAndNotOfferedWithoutTheirValues() {
        for (AgvnParts.Part part : new AgvnParts.Part[]{AgvnParts.DXVK3, AgvnParts.VKD3D3}) {
            assertTrue(Arrays.asList(AgvnParts.ALL).contains(part));
            assertEquals(part.published(), part.sha256.matches("[0-9a-f]{64}"));
        }
        // the app's own names: the start would not find them in the APK
        for (String own : new String[]{"dxvk-" + AgvnDxvk3.DXVK, "vkd3d-" + AgvnDxvk3.VKD3D})
            assertFalse(new File("src/main/assets/dxwrapper/" + own + ".tzst").exists());
        assertNull(AgvnFixEdits.arm64ecDxvk("3.2.1-arm64ec"));
    }

    @Test
    public void theTrialIsOnOnlyWhenTheGameRanWithIt() {
        assertTrue(on(AgvnDxvk3.DXVK));
        assertFalse("put back at the start", on(NEW));
    }

    private static boolean on(String version) {
        Map<String, String> ran = Collections.singletonMap("dxwrapperConfig", "version=" + version);
        return AgvnRepairCheck.on(AgvnDxvk3.ID, AgvnDxvk3.DXVK, ran, "dxvk", "version=1.10.3", "");
    }

    @Test
    public void theLibraryBringsItAndEveryStartLocksIt() throws Exception {
        assertTrue(source("agvn/PreLaunchCheck.java").contains("AgvnDxvk3.prepare(activity, shortcut,"));
        String activity = source("XServerDisplayActivity.java");
        int twelve = activity.indexOf("AgvnVkd3d.atLaunch("), lock = activity.indexOf("AgvnDxvk3.atLaunch(");
        assertTrue("after a DirectX 12-only game got its VKD3D", twelve > 0 && lock > twelve);
        assertTrue("before the DLLs are put in place", lock < activity.indexOf("AgvnDxvkPick.fitLaunch("));
    }

    private static String source(String path) throws Exception {
        byte[] bytes = Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + path).toPath());
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
