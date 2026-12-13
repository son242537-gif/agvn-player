/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Properties;

/** Mô Phỏng Xuất Trong Tha Ga (NW.js, "Chạy nhẹ"): reported black, its copy lacking pictures (13/12/2026). */
public class AgvnLightMissingTest {
    private static Properties session(String name) {
        Properties p = new Properties();
        p.setProperty(AgvnLightSession.NAME, name);
        p.setProperty(AgvnLightSession.STAND_IN, "/assets/p1/faces/fuune.png (not-found in assets/p1) | "
                + "/assets/p1/stand/men_dou_normal.png (not-found in assets/p1) | /img/system/Window.png (short: 0 bytes)");
        p.setProperty(AgvnLightSession.MISSING, "/assets/title/key.webp (not-found in assets/title) | "
                + "/assets/p1/faces/fuune.png (not-found in assets/p1) | /fonts/a.woff (no-access to fonts)");
        return p;
    }

    @Test
    public void theFilesTheCopyLacksAreNamedOnce() {
        assertEquals(Arrays.asList("assets/p1/faces/fuune.png", "assets/p1/stand/men_dou_normal.png", "assets/title/key.webp"),
                AgvnLightMissing.files(session("Mo Phong"), "Mo Phong"));
    }

    @Test
    public void anotherGamesSessionSaysNothing() {
        assertTrue(AgvnLightMissing.files(session("Other"), "Mo Phong").isEmpty());
        assertTrue(AgvnLightMissing.files(null, "Mo Phong").isEmpty());
        assertTrue(AgvnLightMissing.files(new Properties(), "Mo Phong").isEmpty());
    }
}
