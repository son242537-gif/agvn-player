/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The library with a gamepad: every way it is shown has a place to start and the two keys the guide speaks of. */
public class AgvnPadFocusTest {
    @Test
    public void listGridAndPagerAllTakeAGamepad() throws IOException {
        String cards = read("java/com/winlator/cmod/ui/library/BitmapComposeCompat.kt");
        assertEquals("list and grid", 2, count(cards, ".agvnPadKeys("));
        assertEquals("one of the cards of either", 1, count(cards, ".agvnFocusFirst("));
        String pager = read("java/com/winlator/cmod/ui/library/LandscapePagerCore.kt");
        assertEquals(1, count(pager, ".agvnPadKeys("));
        assertEquals(1, count(pager, ".agvnFocusFirst("));
        assertEquals("a card that comes into view later does not take the focus", 1, count(cards, "AgvnFocusFirstEnds("));
        assertEquals(1, count(pager, "AgvnFocusFirstEnds("));
        assertTrue("where one is, is seen on every screen", read("java/com/winlator/cmod/ui/theme/WinZTheme.kt").contains(".agvnFocusFrame()"));
    }

    @Test
    public void theGuideSpeaksOfTheKeysThatAreThere() throws IOException {
        String keys = read("java/com/winlator/cmod/agvn/AgvnPadFocus.kt");
        assertTrue(keys.contains("KEYCODE_BUTTON_START -> play") && keys.contains("KEYCODE_BUTTON_X -> menu"));
        for (String language : new String[]{"", "-en", "-in", "-th", "-tl", "-zh-rCN"}) {
            String guide = read("res/values" + language + "/agvn_guide_strings.xml");
            guide = guide.substring(guide.indexOf("\"agvn_guide_controls_steps\""));
            assertTrue(language, guide.substring(0, guide.indexOf("</string-array>")).contains("START"));
        }
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
