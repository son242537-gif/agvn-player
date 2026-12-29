/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The other ways the Vulkan wrapper can get a 32-bit game's graphics memory, and when each is worth a try. */
public class AgvnMemoryTypeTest {
    private static final String OPAQUE = AgvnMemoryType.OPAQUE, AHB = AgvnMemoryType.AHB;

    private static String config(String type) {
        return "vulkanVersion=1.3;version=System;blacklistedExtensions=;resourceType=" + type + ";bcnEmulation=auto";
    }

    /** "Mapping memory failed": the memory was given and could not be mapped. */
    @Test
    public void memoryThatCouldNotBeMappedIsAskedForInTheOtherWays() {
        for (String auto : new String[]{"auto", "", "buffer"}) { // "buffer" of an old screen is "auto" to the wrapper
            assertTrue(auto, AgvnMemoryType.helps(config(auto), OPAQUE, false));
            assertTrue(auto, AgvnMemoryType.helps(config(auto), AHB, false));
        }
        assertTrue("settings from before the key", AgvnMemoryType.helps("version=System", OPAQUE, false));
        String next = AgvnFixEdits.withConfigValue(config("auto"), AgvnMemoryType.KEY, OPAQUE, ';');
        assertEquals("the one word changes", config("opaque"), next);
        assertFalse("not the one it has", AgvnMemoryType.helps(next, OPAQUE, false));
        assertTrue(AgvnMemoryType.helps(next, AHB, false));
    }

    /** "Memory allocation failed" with room left: no memory was given at all. */
    @Test
    public void refusedMemoryIsAskedForAgainOnlyWhenOneWayWasTried() {
        assertFalse("auto asked in all three", AgvnMemoryType.helps(config("auto"), OPAQUE, true));
        assertFalse(AgvnMemoryType.helps(config("auto"), AHB, true));
        assertTrue("the first fix was refused: the second is left", AgvnMemoryType.helps(config("opaque"), AHB, true));
        assertTrue(AgvnMemoryType.helps(config("dmabuf"), OPAQUE, true));
    }

    /**
     * The wrapper calls vkGetMemoryFdKHR and vkGetMemoryFdPropertiesKHR without looking whether the driver has them:
     * with their extension hidden from it, a 32-bit game's memory may only come as an AHardwareBuffer.
     */
    @Test
    public void sharedMemoryTurnedOffLeavesOneWay() {
        String hidden = AgvnGpuAlloc.withHidden(config("opaque"));
        assertEquals(AHB, AgvnFixEdits.configValue(hidden, AgvnMemoryType.KEY, ';'));
        assertFalse(AgvnMemoryType.helps(hidden, OPAQUE, false));
        assertFalse(AgvnMemoryType.helps(hidden, OPAQUE, true));
        assertTrue("hidden by hand, the type still auto",
                AgvnMemoryType.helps("blacklistedExtensions=" + AgvnGpuAlloc.EXTENSION + ";resourceType=auto", AHB, false));
    }
}
