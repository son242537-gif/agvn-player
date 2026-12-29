/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.Locale;

/** Where the player dragged the HUD of a "Chạy nhẹ" game. */
public class AgvnLightHudDragTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void thePlaceIsAShareOfTheRoomAndNeverOffTheScreen() {
        assertEquals(0.5f, AgvnLightHudDrag.share(500, 1000), 1e-6f);
        assertEquals(0f, AgvnLightHudDrag.share(-40, 1000), 0);
        assertEquals(1f, AgvnLightHudDrag.share(1300, 1000), 0);
        assertEquals("a line as wide as the screen", 0f, AgvnLightHudDrag.share(10, 0), 0);
    }

    @Test
    public void itIsKeptForEveryGameInAnyLanguage() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("vi-VN")); // writes 0,25
            new AgvnLightPrefs(tmp.getRoot()).setHudAt(AgvnLightHudDrag.write(new float[]{0.25f, 1f}));
        } finally {
            Locale.setDefault(before);
        }
        float[] at = AgvnLightHudDrag.read(new AgvnLightPrefs(tmp.getRoot()).hudAt());
        assertNotNull(at);
        assertArrayEquals(new float[]{0.25f, 1f}, at, 1e-4f);
    }

    @Test
    public void withoutAPlaceItIsWhereItAlwaysWas() {
        assertNull(AgvnLightHudDrag.read(new AgvnLightPrefs(tmp.getRoot()).hudAt()));
        assertNull(AgvnLightHudDrag.read("0.5"));
        assertNull(AgvnLightHudDrag.read("a,b"));
        assertNull(AgvnLightHudDrag.read("NaN,0"));
        assertNull(AgvnLightHudDrag.read("2,0"));
    }
}
