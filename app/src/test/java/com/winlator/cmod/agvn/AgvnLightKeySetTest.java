/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A "Chạy nhẹ" game's own key set: keys changed, added and deleted, kept and read back, and what each game gets. */
public class AgvnLightKeySetTest {
    private static String icp(String kind) throws Exception {
        File f = new File("src/main/assets/" + AgvnLayouts.assetFor(kind));
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static AgvnLightLayout layout(String kind) throws Exception {
        return AgvnLightLayout.parse(kind, icp(kind));
    }

    @Test
    public void aGamesOwnKeysRoundTripAndResetToTheLayout() throws Exception {
        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        rpg.elements.get(1).x = 0.5f; // OK moved and enlarged
        rpg.elements.get(1).scale = 1.4f;
        rpg.elements.get(3).bindings = new String[]{"KEY_A"}; // "Chạy" (Shift) now sends A
        rpg.elements.get(3).text = "A";
        rpg.elements.remove(6); // Space deleted
        rpg.elements.add(AgvnLightLayout.Element.button("F5", "KEY_F5"));
        rpg.elements.add(AgvnLightLayout.Element.pad(AgvnLightKeyPicker.WASD));
        AgvnLightLayout again = layout(AgvnLayouts.RPG);
        assertTrue(again.load(rpg.toJson()));
        assertEquals(8, again.elements.size());
        assertEquals(0.5f, again.elements.get(1).x, 1e-4);
        assertEquals(1.4f, again.elements.get(1).scale, 1e-3);
        assertTrue(again.elements.get(1).round);
        assertArrayEquals(new String[]{"KEY_A"}, again.elements.get(3).bindings);
        assertEquals("A", again.elements.get(3).text);
        AgvnLightLayout.Element f5 = again.elements.get(6), wasd = again.elements.get(7);
        assertEquals("F5", f5.text);
        assertFalse(f5.pad || f5.round); // a pill, as the Windows editor's new button
        assertEquals(0.5f, f5.x, 1e-6);
        assertEquals(AgvnLightLayout.NEW_BUTTON_SCALE, f5.scale, 1e-6);
        assertTrue(wasd.pad);
        assertArrayEquals(new String[]{"KEY_W", "KEY_D", "KEY_S", "KEY_A"}, wasd.bindings);
        assertTrue(again.load("{\"elements\":[]}")); // every key deleted: kept so
        assertTrue(again.elements.isEmpty());
        assertFalse(again.load("not json"));
        assertFalse(again.load(null));
        again.reset();
        assertEquals(7, again.elements.size());
        assertEquals(0.865f, again.elements.get(1).x, 1e-6);
        assertEquals(0.9f, again.elements.get(1).scale, 1e-6);
        assertArrayEquals(new String[]{"KEY_SPACE", "NONE", "NONE", "NONE"}, again.elements.get(6).bindings);
    }

    /** "Mặc định" went back to the .icp's keys alone, and "Xong" kept those: the game had no "Tua nhanh" any more. */
    @Test
    public void theDefaultKeysHaveTheAppsOwnToo() throws Exception {
        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        rpg.extra = set -> {
            AgvnHtmlRightButton.add(set, "Chuột phải");
            AgvnFastForward.add(set, "Tua nhanh");
        };
        rpg.elements.clear();
        rpg.reset();
        rpg.reset();
        AgvnLightLayout kept = layout(AgvnLayouts.RPG);
        assertTrue(kept.load(rpg.toJson()));
        assertEquals("the .icp's seven, and each of the app's once", 9, kept.elements.size());
        assertEquals("Chuột phải", kept.elements.get(7).text);
        assertArrayEquals(new String[]{AgvnFastForward.BINDING}, kept.elements.get(8).bindings);
        rpg.use(icp(AgvnLayouts.VN)); // [🗂]: another set, whose next start has them as well
        assertArrayEquals(new String[]{AgvnFastForward.BINDING}, rpg.elements.get(rpg.elements.size() - 1).bindings);
        String tools = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnLightTools.java").toPath()), StandardCharsets.UTF_8);
        String extra = tools.substring(tools.indexOf("layout.extra = "), tools.indexOf("keys = new AgvnLightKeys("));
        assertTrue(extra.contains("host.addKeys(set);") && extra.contains("AgvnFastForward.add(set,"));
    }

    /** A set of a Windows game whose "Chạy" stays down with a tap, saved from a "Chạy nhẹ" one: it lost that. */
    @Test
    public void aKeyThatStaysDownIsKeptSo() throws Exception {
        AgvnLightLayout action = layout(AgvnLayouts.ACTION);
        AgvnLightLayout again = layout(AgvnLayouts.RPG);
        assertTrue(again.load(action.toJson()));
        int down = 0;
        for (int i = 0; i < again.elements.size(); i++) {
            assertEquals(action.elements.get(i).toggle, again.elements.get(i).toggle);
            if (!again.elements.get(i).toggle) continue;
            down++;
            assertArrayEquals(new String[]{"KEY_SHIFT_L", "NONE", "NONE", "NONE"}, again.elements.get(i).bindings);
        }
        assertEquals(1, down);
        String saved = AgvnKeySets.profileJson(again.toJson(), 12, "Của tôi");
        assertEquals("for the Windows controls, on every key", again.elements.size(), saved.split("\"toggleSwitch\":").length - 1);
        assertEquals(1, saved.split("\"toggleSwitch\":true").length - 1);
    }

    /** What a version up to 0.1.148 kept of these keys: it knew nothing of "Giữ". */
    private static String old(AgvnLightLayout keys) {
        return keys.toJson().replaceAll(",\"toggleSwitch\":(true|false)", "");
    }

    private static List<String> stay(AgvnLightLayout keys) {
        List<String> found = new ArrayList<>();
        for (AgvnLightLayout.Element e : keys.elements) if (e.toggle) found.add(e.text);
        return found;
    }

    /** "Tua" stayed down with AGVN's keys, and no more in a game whose player had moved one of them before. */
    @Test
    public void keysKeptByAnOlderVersionStayDownToo() throws Exception {
        AgvnLightLayout vn = layout(AgvnLayouts.VN), action = layout(AgvnLayouts.ACTION), now = layout(AgvnLayouts.VN);
        vn.elements.get(0).x = 0.4f;
        assertTrue(now.load(old(vn)));
        assertEquals(Arrays.asList("Tua"), stay(now));
        assertEquals("they say so from now on, also as a set of the player's", vn.toJson(), now.toJson());
        assertTrue(new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnLightTools.java").toPath()),
                StandardCharsets.UTF_8).contains("if (own && !layout.toJson().equals(prefs.layout(game))) prefs.setLayout("));
        now.use(icp(AgvnLayouts.ACTION)); // a set loaded with [🗂], then changed
        assertTrue(now.load(old(action)));
        assertEquals(Arrays.asList("Chạy"), stay(now));

        now = layout(AgvnLayouts.VN);
        vn.elements.get(4).bindings = new String[]{"KEY_A"}; // "Tua" was made another key
        assertTrue(now.load(old(vn)));
        assertEquals(Arrays.asList(), stay(now));
        vn = layout(AgvnLayouts.VN);
        vn.elements.get(4).toggle = false; // the player took "Giữ" away, in this version
        assertTrue(now.load(vn.toJson()));
        assertEquals(Arrays.asList(), stay(now));
    }

    /** The way back for a game that walks aslant badly: this pad keeps to four directions, here and in a saved set. */
    @Test
    public void aPadKeptToFourDirectionsIsKeptSo() throws Exception {
        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        assertFalse(rpg.elements.get(0).fourWay);
        rpg.elements.get(0).fourWay = true;
        AgvnLightLayout again = layout(AgvnLayouts.RPG);
        assertTrue(again.load(AgvnKeySets.profileJson(rpg.toJson(), 12, "Của tôi")));
        for (int i = 0; i < again.elements.size(); i++) assertEquals(i == 0, again.elements.get(i).fourWay);
        again.reset();
        assertFalse("\"Mặc định\"", again.elements.get(0).fourWay);
    }

    @Test
    public void placesOfEarlierVersionsStillApply() throws Exception {
        AgvnLightLayout vn = layout(AgvnLayouts.VN); // 0.1.6-0.1.8 kept places per game type, "x,y,scale;…"
        String places = "0.1,0.2,1.5;0.9,0.3,0.9;0.9,0.4,0.7;0.9,0.5,0.7;0.9,0.6,0.7;0.9,0.8,0.9";
        assertTrue(vn.apply(places));
        assertEquals(0.1f, vn.elements.get(0).x, 1e-6);
        assertEquals(1.5f, vn.elements.get(0).scale, 1e-6);
        assertFalse(vn.apply("0.1,0.1,1")); // places of another layout (other key count)
        assertFalse(vn.apply("a,b,c;" + places.substring(places.indexOf(';') + 1)));
    }

    @Test
    public void thePickerOffersWhatEachGameGets() throws Exception {
        AgvnLightLayout rgss = AgvnLightLayout.parse(AgvnLayouts.RPG, icp(AgvnLayouts.RPG), AgvnHtmlGame.RUNNER_RGSS);
        assertArrayEquals(new String[]{"KEY_ENTER", "NONE", "NONE", "NONE"}, rgss.elements.get(1).bindings); // OK
        rgss.elements.add(AgvnLightLayout.Element.button("Z", "KEY_Z")); // a Z the player picks stays Z
        AgvnLightLayout again = AgvnLightLayout.parse(AgvnLayouts.RPG, icp(AgvnLayouts.RPG), AgvnHtmlGame.RUNNER_RGSS);
        assertTrue(again.load(rgss.toJson()));
        assertArrayEquals(new String[]{"KEY_Z"}, again.elements.get(7).bindings);
        for (String[] row : AgvnKeyboardRows.ROWS) {
            for (String cell : row) {
                String name = cell.split("\\|", -1)[0];
                if (name.isEmpty()) continue;
                assertNotNull(name, AgvnKeyboardRows.binding(name));
                assertTrue(name, AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_RENPY, name)); // SDL gets every drawn key
                assertTrue(name, AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_RGSS, name));
            }
        }
        for (String cell : AgvnKeyboardRows.MOUSE) {
            String name = cell.split("\\|", -1)[0];
            assertTrue(name, AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_RENPY, name));
            assertTrue(name, AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_HTML, name));
            assertFalse(name, AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_RGSS, name)); // mkxp-z takes no mouse
        }
        assertTrue(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_HTML, "KEY_F5"));
        assertTrue(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_HTML, "KEY_SHIFT_L"));
        assertFalse(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_HTML, "KEY_COMMA")); // no DOM key for it yet
        assertFalse(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_RENPY, "GAMEPAD_BUTTON_A"));
    }
}
