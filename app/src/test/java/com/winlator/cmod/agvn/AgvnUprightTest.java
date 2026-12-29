/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Xoay dọc": the keys of a wide screen on the same phone held upright, below the game's picture. */
public class AgvnUprightTest {
    /** Upright screens without the strip of the camera hole: 20:9, 16:9, 22:9, tablets of 16:10 and 4:3, a foldable. */
    private static final int[][] SCREENS = {{1080, 2300}, {1080, 1920}, {1080, 2540}, {1200, 1920}, {1536, 2048}, {1840, 2208}};

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** A game's keys as it starts, those the app adds to them included. */
    private static AgvnLightLayout keys(String kind) throws IOException {
        File icp = new File("src/main/assets/" + AgvnLayouts.assetFor(kind));
        AgvnLightLayout keys = AgvnLightLayout.parse(kind, new String(Files.readAllBytes(icp.toPath()), StandardCharsets.UTF_8));
        AgvnReadingKeys.add(keys, new String[]{"Lưu", "Tải", "Tự chạy"});
        if (kind.equals(AgvnLayouts.RPG)) AgvnFastForward.add(keys, "Tua nhanh");
        return keys;
    }

    /** {left, top, right, bottom} of a key, in pixels. */
    private static float[] box(AgvnLightLayout.Element e, int w, int h) {
        float unit = AgvnLightGeometry.unit(w), hw = AgvnLightGeometry.halfWidth(e, unit), hh = AgvnLightGeometry.halfHeight(e, unit);
        return new float[]{e.x * w - hw, e.y * h - hh, e.x * w + hw, e.y * h + hh};
    }

    @Test
    public void everyKeyIsBelowThePictureAndTouchesNoOther() throws IOException {
        everyKeyIsBelow(816 / 624f, AgvnLayouts.VN, AgvnLayouts.RPG); // RPG Maker's own, the highest of the usual ones
    }

    @Test
    public void soIsEveryKeyOfAGodotGameWhateverItsKind() throws IOException {
        everyKeyIsBelow(0, AgvnLayouts.PC, AgvnLayouts.VN, AgvnLayouts.RPG, AgvnLayouts.TWO_D, AgvnLayouts.ACTION, AgvnLayouts.MOUSE);
    }

    private static void everyKeyIsBelow(float shape, String... kinds) throws IOException {
        for (String kind : kinds) {
            for (int[] screen : SCREENS) {
                int w = screen[0], h = screen[1];
                AgvnLightLayout keys = keys(kind);
                for (AgvnLightLayout.Element key : keys.elements) AgvnUpright.turn(key, (float) w / h);
                int[] picture = AgvnUpright.place(w, h, shape);
                for (int i = 0; i < keys.elements.size(); i++) {
                    float[] a = box(keys.elements.get(i), w, h);
                    String name = kind + " " + keys.elements.get(i).text + " on " + w + "x" + h;
                    assertTrue(name, a[0] >= 0 && a[2] <= w && a[3] <= h);
                    assertTrue(name + " covers the picture", a[1] >= picture[0] + picture[1]);
                    for (int j = 0; j < i; j++) {
                        float[] b = box(keys.elements.get(j), w, h);
                        assertTrue(name + " and " + keys.elements.get(j).text,
                                a[2] < b[0] || b[2] < a[0] || a[3] < b[1] || b[3] < a[1]);
                    }
                }
            }
        }
    }

    @Test
    public void aThumbFindsTheKeysAsOnTheWideScreen() throws IOException {
        AgvnLightLayout wide = keys(AgvnLayouts.RPG), upright = keys(AgvnLayouts.RPG);
        for (AgvnLightLayout.Element key : upright.elements) AgvnUpright.turn(key, 1080 / 2340f);
        for (int i = 0; i < wide.elements.size(); i++) {
            float[] a = box(wide.elements.get(i), 2340, 1080), b = box(upright.elements.get(i), 1080, 2340);
            String name = wide.elements.get(i).text;
            assertEquals(name + " is as large", a[2] - a[0], b[2] - b[0], 1);
            assertEquals(a[3] - a[1], b[3] - b[1], 1);
            assertEquals(name + " is as far from the lower edge", 1080 - a[3], 2340 - b[3], 1);
            boolean left = wide.elements.get(i).x < 0.5f;
            assertEquals(name + " is as far from its side", left ? a[0] : 2340 - a[2], left ? b[0] : 1080 - b[2], 1);
        }
    }

    @Test
    public void keysOfTheMiddleAndLargeOnesStayInReach() {
        for (int[] screen : SCREENS) {
            for (float x : new float[]{0, 0.3f, 0.45f, 0.5f, 0.55f, 0.7f, 1}) {
                AgvnLightLayout.Element key = AgvnLightLayout.Element.pad(AgvnLightKeyPicker.ARROWS);
                key.x = x;
                key.y = 0;
                key.scale = AgvnLightLayout.MAX_SCALE;
                AgvnUpright.turn(key, (float) screen[0] / screen[1]);
                assertTrue("on the screen, at its own side", x < 0.5f ? key.x >= 0 && key.x <= 0.5f : key.x >= 0.5f && key.x <= 1);
                assertTrue(key.y >= 0 && key.y <= 1);
                assertEquals("as large as a key can be", AgvnLightLayout.MAX_SCALE, key.scale, 0);
            }
        }
        AgvnLightLayout.Element added = AgvnLightLayout.Element.button("F1", "KEY_F1");
        AgvnUpright.size(added, 1080 / 2160f);
        assertEquals("a new key is twice as much of a screen half as wide", 2 * AgvnLightLayout.NEW_BUTTON_SCALE, added.scale, 0.001f);
    }

    @Test
    public void thePictureIsAsWideAsTheScreenInTheMiddleOfWhatIsFree() {
        int[] story = AgvnUpright.place(1080, 2300, 1280 / 720f);
        assertEquals("all of it shows", 608, story[1], 1);
        assertEquals("the keys have a square", (2300 - 1080 - 608) / 2f, story[0], 1);
        assertArrayEquals("a page that says nothing gets a PC's shape", story, AgvnUpright.place(1080, 2300, 0));
        assertEquals(826, AgvnUpright.place(1080, 2300, 816 / 624f)[1], 1);
        assertArrayEquals("a picture made for upright phones gets all that is free", new int[]{0, 1220},
                AgvnUpright.place(1080, 2300, 9 / 16f));
        for (int[] screen : SCREENS) {
            int[] place = AgvnUpright.place(screen[0], screen[1], 4 / 3f);
            assertTrue("a 4:3 picture is never cut or made smaller", place[0] >= 0 && place[1] >= screen[0] * 3 / 4 - 1);
        }
    }

    /** What SDL asks of the screen as a window opens (setOrientation() in the log): SDL's own answer needs a running screen. */
    @Test
    public void sdlTurnsNoGameByItself() {
        new AgvnRgssActivity().setOrientationBis(640, 480, true, "");
        new AgvnEasyRpgActivity().setOrientationBis(640, 480, true, "");
        new AgvnRenpyActivity().setOrientationBis(1280, 720, true, "");
    }

    @Test
    public void itIsOffUntilPickedForThatGameAndItsKeysLeaveTheOthersAlone() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(folder.getRoot());
        assertFalse(prefs.upright("/sdcard/Games/A"));
        prefs.setUpright("/sdcard/Games/A", true);
        prefs.setLayout("/sdcard/Games/A", "{\"elements\":[]}", 0);
        prefs.setLayout(AgvnUpright.KEYS + "/sdcard/Games/A", "{\"elements\":[{}]}", 0);
        AgvnLightPrefs next = new AgvnLightPrefs(folder.getRoot()); // the game's next start
        assertTrue(next.upright("/sdcard/Games/A"));
        assertFalse("each game by itself", next.upright("/sdcard/Games/B"));
        assertEquals("{\"elements\":[]}", next.layout("/sdcard/Games/A"));
        assertEquals("{\"elements\":[{}]}", next.layout(AgvnUpright.KEYS + "/sdcard/Games/A"));
        assertNull(next.layout(AgvnUpright.KEYS + "/sdcard/Games/B"));
        next.setUpright("/sdcard/Games/A", false);
        assertFalse(new AgvnLightPrefs(folder.getRoot()).upright("/sdcard/Games/A"));
    }

    /** Each engine has a process of its own, which knows the settings as they were when it started. */
    @Test
    public void aGameLeftOnceMoreKeepsWhatAnotherGameWroteMeanwhile() {
        AgvnLightPrefs prefs = new AgvnLightPrefs(folder.getRoot());
        prefs.setUpright("/sdcard/Games/A", true);
        new AgvnLightPrefs(folder.getRoot()).setLayout("/sdcard/Games/B", "{\"elements\":[{}]}", 0);
        prefs.setUpright("/sdcard/Games/A", true);
        assertEquals("{\"elements\":[{}]}", new AgvnLightPrefs(folder.getRoot()).layout("/sdcard/Games/B"));
    }

    @Test
    public void aPageThatAnswersNothingUsefulHasNoPicture() {
        assertEquals(1.3077f, AgvnHtmlKeys.number("1.3076923076923077"), 0.0001f);
        for (String answer : new String[]{null, "null", "", "\"\"", "0"}) assertEquals(0, AgvnHtmlKeys.number(answer), 0);
    }
}
