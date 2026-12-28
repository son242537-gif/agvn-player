/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AgvnSoftStretchTest {
    private static final String RENDERER = "src/main/cpp/winlator/renderer/vulkan/";

    @Test
    public void aTouchLandsOnWhatShowsUnderIt() {
        // window_stretch.frag shows at three quarters of the width what a plain full screen has at 80.6%: on a 2400 wide
        // view a tap on a button there went 134 pixels beside it
        assertEquals(1934.3f, AgvnSoftStretch.flat(1800, 2400), 0.1f);
        assertEquals("the same on the other side", 2400 - 1934.3f, AgvnSoftStretch.flat(600, 2400), 0.1f);
        assertEquals("the middle stays", 1200, AgvnSoftStretch.flat(1200, 2400), 0.001f);
    }

    @Test
    public void theEdgesStayAndNothingTurnsBack() {
        assertEquals(0, AgvnSoftStretch.flat(0, 2400), 0);
        assertEquals(2400, AgvnSoftStretch.flat(2400, 2400), 0);
        assertEquals("a finger dragged off the view", -30, AgvnSoftStretch.flat(-30, 2400), 0);
        assertEquals("a view not laid out yet", 5, AgvnSoftStretch.flat(5, 0), 0);
        float last = 0, farthest = 0;
        for (int x = 1; x <= 2400; x++) {
            float flat = AgvnSoftStretch.flat(x, 2400);
            assertTrue("a finger going right goes right in the game, at " + x, flat > last);
            farthest = Math.max(farthest, Math.abs(flat - x));
            last = flat;
        }
        assertEquals("an 18th of the width at most", 2400 / 18f, farthest, 2);
    }

    @Test
    public void theNumbersAreTheRenderers() throws IOException {
        String context = read("VulkanRendererContext.h"), shader = read("window_stretch.frag"), place = read("SoftStretch.h");
        assertEquals(AgvnSoftStretch.STRENGTH, number(context, "stretchStrength\\s*=\\s*([0-9.]+)f"), 0);
        assertEquals(AgvnSoftStretch.PROFILE, number(context, "stretchProfile\\s*=\\s*([0-9.]+)f"), 0);
        assertTrue("the picture's curve", shader.contains("sin(0.5 * PI * x)")
                && shader.contains("0.5 * x5 - 1.5 * x2 * x + 2.0 * x") && shader.contains("mix(x, curved, pc.strength)"));
        assertTrue("the windows' and the cursor's", place.contains("0.5f * x2 * x2 * x - 1.5f * x2 * x + 2.0f * x")
                && place.contains("x + (curved - x) * strength"));
    }

    private static float number(String text, String pattern) {
        Matcher m = Pattern.compile(pattern).matcher(text);
        assertTrue(pattern, m.find());
        return Float.parseFloat(m.group(1));
    }

    private static String read(String name) throws IOException {
        return new String(Files.readAllBytes(new File(RENDERER + name).toPath()), StandardCharsets.UTF_8);
    }
}
