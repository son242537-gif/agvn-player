/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.agvn.AgvnKeyZone.Kind;
import com.winlator.cmod.inputcontrols.Binding;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Where the on-screen keys of a Windows game take a finger, and to which key a finger slides. */
public class AgvnKeyZoneTest {
    /** Phones from 16:9 to 22:9, a 4:3 tablet, a phone that unfolds to a near square. */
    private static final int[][] SCREENS = {{1920, 1080}, {2400, 1080}, {2640, 1080}, {2048, 1536}, {2208, 1840}};
    private static final String AGVN = "agvn/controls-", OLD = "inputcontrols/profiles/controls-";
    private static final String[] LAYOUTS = {AGVN + "2d", AGVN + "action", AGVN + "mouse", AGVN + "pc", AGVN + "rpg",
            AGVN + "vn", OLD + "1", OLD + "2", OLD + "3", OLD + "4"};

    @Test
    public void aFingerJustBesideAKeyPressesIt() {
        AgvnKeyZone pill = pill(1000, 500, Binding.KEY_ENTER), round = round(1000, 500, 100, Binding.KEY_Z);
        assertEquals("Enter", 1, count(pill, 1000 + 114, 500)); // 100 x 50 px each way
        assertEquals(1, count(pill, 1000, 500 - 57));
        assertEquals("the game's", 0, count(pill, 1000 + 116, 500));
        assertEquals(0, count(pill, 1000, 500 - 58));
        assertEquals(1, count(round, 1000 - 114, 500));
        assertEquals(0, count(round, 1000 - 116, 500));
        assertEquals("the corners of its box were its own before", 1, count(round, 1000 + 95, 500 + 95));
        assertEquals("a stick", 1, count(new AgvnKeyZone(1000, 500, 100, 100, true, Kind.PAD, false), 1000 + 110, 500));
        assertEquals("a cross", 1, count(new AgvnKeyZone(1000, 500, 100, 100, false, Kind.PAD, false), 890, 500));
        AgvnKeyZone camera = new AgvnKeyZone(1000, 500, 100, 100, false, Kind.AREA, false);
        assertEquals("a zone or a strip of letters has no edge to miss", 0, count(camera, 1000 + 101, 500));
    }

    @Test
    public void ofTwoKeysTheNearerOne() {
        // 20 px between two pills, whose margins reach 15 px each
        AgvnKeyZone[] pills = {pill(1000, 500, Binding.KEY_Z), pill(1220, 500, Binding.KEY_X)};
        assertArrayEquals(new boolean[]{true, false}, AgvnKeyZone.under(pills, 1108, 500));
        assertArrayEquals(new boolean[]{false, true}, AgvnKeyZone.under(pills, 1112, 500));
        // on the drawing of one, in the margin of the other
        pills[1] = pill(1205, 500, Binding.KEY_X);
        assertArrayEquals(new boolean[]{true, false}, AgvnKeyZone.under(pills, 1097, 500));
        // two letters of a gamepad: the corners of their boxes overlap, and both went down there
        AgvnKeyZone[] letters = {round(1000, 500, 100, Binding.KEY_Z), round(1180, 320, 100, Binding.KEY_X)};
        assertArrayEquals(new boolean[]{true, false}, AgvnKeyZone.under(letters, 1085, 415));
        assertArrayEquals(new boolean[]{false, true}, AgvnKeyZone.under(letters, 1095, 405));
        // edge to edge: one key, not two, on the line between them
        AgvnKeyZone[] edges = {pill(1000, 500, Binding.KEY_Z), pill(1200, 500, Binding.KEY_X)};
        for (float x = 1098; x <= 1102; x += 0.25f) assertEquals("" + x, 1, count(AgvnKeyZone.under(edges, x, 500)));
        // another finger holds the nearer one
        pills[0] = null;
        assertArrayEquals(new boolean[]{false, true}, AgvnKeyZone.under(pills, 1097, 500));
    }

    @Test
    public void controlsDrawnOverEachOtherGoDownTogether() {
        AgvnKeyZone camera = new AgvnKeyZone(1000, 500, 400, 400, false, Kind.AREA, false);
        AgvnKeyZone[] keys = {camera, round(1000, 500, 100, Binding.KEY_Z), round(1100, 500, 100, Binding.KEY_X)};
        assertArrayEquals(new boolean[]{true, true, true}, AgvnKeyZone.under(keys, 1050, 500));
        assertArrayEquals("fires and turns", new boolean[]{true, true, false}, AgvnKeyZone.under(keys, 950, 500));
        assertArrayEquals("beside it, turns", new boolean[]{true, false, false}, AgvnKeyZone.under(keys, 890, 500));
    }

    @Test
    public void theLayoutsPressWhatTheyDraw() throws Exception {
        for (String layout : LAYOUTS) for (int[] screen : SCREENS) {
            AgvnKeyZone[] keys = zones(layout, screen, new ArrayList<>());
            for (int x = 1; x < screen[0]; x += 7) for (int y = 1; y < screen[1]; y += 7) {
                String at = layout + " " + screen[0] + "x" + screen[1] + " at " + x + "," + y;
                boolean[] now = AgvnKeyZone.under(keys, x, y);
                int before = 0;
                for (int i = 0; i < keys.length; i++) {
                    AgvnKeyZone k = keys[i];
                    int dx = Math.abs(x - k.x), dy = Math.abs(y - k.y);
                    boolean box = x >= k.x - k.halfWidth && x < k.x + k.halfWidth
                            && y >= k.y - k.halfHeight && y < k.y + k.halfHeight;
                    if (box) before++;
                    if (box && (!k.round || Math.hypot(dx, dy) <= k.halfWidth)) assertTrue(at + ": on " + i, now[i]);
                    if (now[i]) assertTrue(at + ": off " + i, dx <= k.halfWidth * 1.15f && dy <= k.halfHeight * 1.15f);
                }
                if (before > 0) assertTrue(at + ": was a control's", count(now) > 0);
                assertTrue(at + ": one finger, one key", count(now) <= Math.max(1, before));
            }
        }
    }

    @Test
    public void aFingerSlidesWithinACrossOrAGroup() throws Exception {
        for (int[] screen : SCREENS) {
            // the four letters go to each other, straight through the middle too, and to nothing else
            assertEquals(all("KEY_C", "KEY_SHIFT_L", "KEY_X", "KEY_Z"), slides(AGVN + "2d", screen));
            assertEquals(all("KEY_ESC", "KEY_SHIFT_L", "KEY_X", "KEY_Z"), slides(AGVN + "rpg", screen));
            assertEquals(all("KEY_CTRL_L", "KEY_F", "KEY_SPACE", "KEY_X"), slides(OLD + "4", screen));
            // columns of Esc, Tab, Alt..., fire and aim that turn the camera, a run key that stays down
            for (String s : new String[]{"action", "mouse", "pc", "vn"}) assertEquals(all(), slides(AGVN + s, screen));
            // arrows made of four buttons, with Tab, Del, Shift and Alt right beside them
            Set<String> arrows = slides(OLD + "1", screen);
            arrows.removeIf(pair -> !pair.matches(".*KEY_(UP|RIGHT|DOWN|LEFT)\\b.*"));
            assertEquals(all("KEY_DOWN", "KEY_LEFT", "KEY_RIGHT", "KEY_UP"), arrows);
        }
    }

    @Test
    public void aFingerSlidesOnlyWellIntoTheNextKey() {
        AgvnKeyZone[] keys = {round(1000, 500, 100, Binding.KEY_Z), round(1200, 500, 100, Binding.KEY_X)};
        assertFalse("still on its key", AgvnKeyZone.slid(keys, 0, 1, 1090, 500));
        assertFalse("a thumb that rolls over the edge", AgvnKeyZone.slid(keys, 0, 1, 1115, 500));
        assertTrue(AgvnKeyZone.slid(keys, 0, 1, 1135, 500));
        assertFalse("and does not flicker back", AgvnKeyZone.slid(keys, 1, 0, 1135, 500));
        keys[1] = round(1060, 500, 100, Binding.KEY_X);
        assertFalse("drawn over each other: it would go to and fro", AgvnKeyZone.slid(keys, 0, 1, 1030, 500));
        keys[1] = round(1200, 500, 80, Binding.KEY_X);
        assertFalse("another size: another group", AgvnKeyZone.slid(keys, 0, 1, 1200, 500));
        keys[1] = round(1600, 500, 100, Binding.KEY_X);
        assertFalse("too far away", AgvnKeyZone.slid(keys, 0, 1, 1600, 500));
        keys[0] = round(1000, 500, 100, Binding.KEY_LEFT);
        keys[1] = round(1600, 500, 80, Binding.KEY_RIGHT);
        assertTrue("left to right, however drawn", AgvnKeyZone.slid(keys, 0, 1, 1600, 500));
        keys[1] = round(1200, 500, 100, Binding.KEY_UP, Binding.KEY_RIGHT);
        assertTrue("a slanting arrow", AgvnKeyZone.slid(keys, 0, 1, 1200, 500));
        keys[1] = new AgvnKeyZone(1200, 500, 100, 100, true, Kind.KEY, false, Binding.KEY_RIGHT);
        assertFalse("a key that stays down is not slid onto", AgvnKeyZone.slid(keys, 0, 1, 1200, 500));
        assertFalse(AgvnKeyZone.slid(keys, 1, 0, 1000, 500));
    }

    private static AgvnKeyZone round(int x, int y, int radius, Binding... bindings) {
        return new AgvnKeyZone(x, y, radius, radius, true, Kind.KEY, true, bindings);
    }

    private static AgvnKeyZone pill(int x, int y, Binding... bindings) {
        return new AgvnKeyZone(x, y, 100, 50, false, Kind.KEY, true, bindings);
    }

    private static int count(AgvnKeyZone key, float x, float y) {
        return count(AgvnKeyZone.under(new AgvnKeyZone[]{key}, x, y));
    }

    private static int count(boolean[] takes) {
        int n = 0;
        for (boolean b : takes) if (b) n++;
        return n;
    }

    /** Every pair of two different names, both ways. */
    private static Set<String> all(String... names) {
        Set<String> pairs = new TreeSet<>();
        for (String a : names) for (String b : names) if (!a.equals(b)) pairs.add(a + " > " + b);
        return pairs;
    }

    /** Which keys of a layout a finger goes between, when it ends on the middle of the other. */
    private static Set<String> slides(String layout, int[] screen) throws Exception {
        List<String> names = new ArrayList<>();
        AgvnKeyZone[] keys = zones(layout, screen, names);
        Set<String> pairs = new TreeSet<>();
        for (int a = 0; a < keys.length; a++) for (int b = 0; b < keys.length; b++)
            if (AgvnKeyZone.slid(keys, a, b, keys[b].x, keys[b].y)) pairs.add(names.get(a) + " > " + names.get(b));
        return pairs;
    }

    /** A layout on a screen, as ControlsProfile places its controls and ControlElement sizes them; its keys' names. */
    private static AgvnKeyZone[] zones(String layout, int[] screen, List<String> names) throws Exception {
        byte[] icp = Files.readAllBytes(Paths.get("src/main/assets/" + layout + ".icp"));
        JsonArray all = JsonParser.parseString(new String(icp, UTF_8)).getAsJsonObject().getAsJsonArray("elements");
        int unit = screen[0] / 100, width = screen[0] / unit * unit, height = screen[1] / unit * unit;
        AgvnKeyZone[] keys = new AgvnKeyZone[all.size()];
        for (int i = 0; i < keys.length; i++) {
            JsonObject e = all.get(i).getAsJsonObject();
            String type = e.get("type").getAsString(), shape = e.get("shape").getAsString();
            JsonArray keysOf = e.getAsJsonArray("bindings");
            Binding[] bindings = new Binding[keysOf.size()];
            for (int j = 0; j < bindings.length; j++) bindings[j] = Binding.valueOf(keysOf.get(j).getAsString());
            boolean key = type.equals("BUTTON"), cross = type.equals("D_PAD"), stick = type.equals("STICK");
            boolean strip = type.equals("RANGE_BUTTON"), round = key ? shape.equals("CIRCLE") : stick;
            float w = key ? round ? 3 : shape.equals("SQUARE") ? 2.5f : 4 : cross ? 8 : strip ? keysOf.size() * 2 : 6;
            float h = key && shape.endsWith("RECT") || strip ? 2 : w, scale = e.get("scale").getAsFloat();
            keys[i] = new AgvnKeyZone((int) (e.get("x").getAsDouble() * width), (int) (e.get("y").getAsDouble() * height),
                    (int) ((int) (unit * w) * scale), (int) ((int) (unit * h) * scale), round,
                    key ? Kind.KEY : cross || stick ? Kind.PAD : Kind.AREA,
                    key && !e.get("toggleSwitch").getAsBoolean() && !e.has("agvnLook"), bindings);
            names.add(bindings[0].name());
        }
        return keys;
    }
}
