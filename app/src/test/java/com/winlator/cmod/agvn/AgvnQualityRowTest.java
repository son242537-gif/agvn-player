/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnQuality.Level.HIGH;
import static com.winlator.cmod.agvn.AgvnQuality.Level.MEDIUM;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.winlator.cmod.ui.FpsLimiterControl;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** "Đồ họa" in a running game's menu: when what the player saved there takes a new start of the game. */
public class AgvnQualityRowTest {
    private final Map<String, String> game = new HashMap<>();

    public AgvnQualityRowTest() {
        game.put("screenSize", "1280x720");
        game.put(AgvnQuality.EXTRA_QUALITY, HIGH.name());
        game.put(AgvnGameImporter.EXTRA_TEXTURE_POOL, "1024");
        game.put(AgvnMemorySaver.EXTRA_RAM_SHORT, "1");
        game.put(FpsLimiterControl.EXTRA_LIMIT, "45");
    }

    private List<String> startsWith(AgvnQuality.Level step) {
        return AgvnQualityRow.startsWith(step, key -> game.getOrDefault(key, ""));
    }

    @Test
    public void theLevelItRunsWithAsksForNothing() {
        List<String> runsWith = startsWith(HIGH);
        game.put(AgvnQuality.EXTRA_QUALITY, AgvnQuality.Level.AUTO.name()); // "Về mức gợi ý", the same one on this phone
        game.put(FpsLimiterControl.EXTRA_LIMIT, "30"); // a level saved sets it back: changed at once in the menu
        assertEquals(runsWith, startsWith(HIGH));
    }

    @Test
    public void whatOnlyANewStartBringsIsToldOf() {
        List<String> runsWith = startsWith(HIGH);
        assertNotEquals("a KiriKiri game keeps its screen, but not the RAM of its step", runsWith, startsWith(MEDIUM));
        String[][] saved = {{"screenSize", "960x544"}, {AgvnGameImporter.EXTRA_TEXTURE_POOL, "768"},
                {AgvnSharpScreen.EXTRA_CHOICE, "0"}, {AgvnMemorySaver.EXTRA_RAM_SHORT, ""}};
        for (String[] s : saved) {
            String was = game.put(s[0], s[1]);
            assertNotEquals(s[0], runsWith, startsWith(HIGH));
            game.put(s[0], was == null ? "" : was);
        }
        assertEquals("changed back before the game started again", runsWith, startsWith(HIGH));
    }
}
