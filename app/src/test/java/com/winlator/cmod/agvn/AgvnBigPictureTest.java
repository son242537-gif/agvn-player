/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Big Picture made anew after a game: it stands at that game, and shows the driver's version, not all its settings. */
public class AgvnBigPictureTest {
    @Test
    public void itStandsAtTheGameChosenLast() {
        assertEquals(2, AgvnBigPicture.place("/c", "/a", "/b", "/c"));
        assertEquals("removed meanwhile", 0, AgvnBigPicture.place("/x", "/a", "/b"));
        assertEquals("the first time", 0, AgvnBigPicture.place(null, "/a", "/b"));
    }

    @Test
    public void onlyTheVersionOfTheDriver() {
        assertEquals("turnip26.2.0", AgvnBigPicture.driverVersion(
                "vulkanVersion=1.3;version=turnip26.2.0;blacklistedExtensions=;maxDeviceMemory=0"));
        assertEquals("", AgvnBigPicture.driverVersion("vulkanVersion=1.3"));
        assertEquals("", AgvnBigPicture.driverVersion(""));
    }
}
