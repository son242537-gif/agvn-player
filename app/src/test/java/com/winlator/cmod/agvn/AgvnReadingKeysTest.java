/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.inputcontrols.Binding;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** "Lưu", "Tải" and "Tự chạy" in the column of keys a visual novel is read with, and [⇄], its other side. */
public class AgvnReadingKeysTest {
    private static final String[] LABELS = {"Lưu", "Tải", "Tự chạy"};
    private static final int H = 1080;

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static AgvnLightLayout layout(String kind) throws IOException {
        File icp = new File("src/main/assets/" + AgvnLayouts.assetFor(kind));
        return AgvnLightLayout.parse(kind, new String(Files.readAllBytes(icp.toPath()), StandardCharsets.UTF_8));
    }

    private static List<String> added(AgvnLightLayout layout) {
        List<String> found = new ArrayList<>();
        for (AgvnLightLayout.Element e : layout.elements) if (AgvnReadingKeys.is(e.bindings[0])) found.add(e.text);
        return found;
    }

    /** {left, top, right, bottom} of a key on a screen {@code w} wide, in pixels. */
    private static float[] box(AgvnLightLayout.Element e, int w) {
        float unit = AgvnLightGeometry.unit(w), hw = AgvnLightGeometry.halfWidth(e, unit), hh = AgvnLightGeometry.halfHeight(e, unit);
        return new float[]{e.x * w - hw, e.y * H - hh, e.x * w + hw, e.y * H + hh};
    }

    @Test
    public void theyJoinTheColumnWithoutTouchingAKeyOnAnyScreen() throws IOException {
        AgvnLightLayout vn = layout(AgvnLayouts.VN);
        assertTrue(AgvnReadingKeys.add(vn, LABELS));
        assertEquals(Arrays.asList(LABELS), added(vn));
        for (int side = 0; side < 2; side++) {
            for (int w : new int[]{1920, 2160, 2280, 2340, 2400, 2520, 2760}) { // 16:9 to 23:9
                for (int i = 0; i < vn.elements.size(); i++) {
                    float[] a = box(vn.elements.get(i), w);
                    String key = vn.elements.get(i).text + " on " + w;
                    assertTrue(key, a[0] >= 0 && a[1] >= 0 && a[2] <= w && a[3] <= H);
                    for (int j = 0; j < i; j++) {
                        float[] b = box(vn.elements.get(j), w);
                        assertTrue(key + " and " + vn.elements.get(j).text, a[2] < b[0] || b[2] < a[0] || a[3] < b[1] || b[3] < a[1]);
                    }
                    // a 16:9 game leaves a black bar at each side of a 20:9 screen or a longer one: the column is in it
                    if (w >= 2400) assertTrue(key + " covers the game", a[0] >= (w + 1920) / 2f || a[2] <= (w - 1920) / 2f);
                }
            }
            AgvnReadingKeys.flip(vn);
        }
    }

    @Test
    public void oneTapPutsTheColumnAtTheOtherSideAndTheGameKeepsIt() throws IOException {
        AgvnLightLayout vn = layout(AgvnLayouts.VN);
        AgvnReadingKeys.add(vn, LABELS);
        AgvnReadingKeys.flip(vn);
        for (AgvnLightLayout.Element e : vn.elements) assertTrue(e.text, e.x < 0.1f);
        AgvnLightPrefs prefs = new AgvnLightPrefs(folder.getRoot());
        prefs.setLayout("A", vn.toJson(), 0);
        AgvnLightLayout next = layout(AgvnLayouts.VN); // as the game starts again
        assertTrue(next.load(new AgvnLightPrefs(folder.getRoot()).layout("A")));
        assertEquals(vn.toJson(), next.toJson());
        assertFalse("they are in it already", AgvnReadingKeys.add(next, LABELS));
        AgvnReadingKeys.flip(next);
        AgvnLightLayout first = layout(AgvnLayouts.VN);
        AgvnReadingKeys.add(first, LABELS);
        for (int i = 0; i < first.elements.size(); i++) assertEquals(first.elements.get(i).x, next.elements.get(i).x, 1e-6);
    }

    @Test
    public void setsToWalkWithStayAsTheyAre() throws IOException {
        for (String kind : new String[]{AgvnLayouts.PC, AgvnLayouts.RPG, AgvnLayouts.TWO_D}) {
            AgvnLightLayout set = layout(kind);
            String before = set.toJson();
            assertFalse(kind + " has no [⇄]", AgvnReadingKeys.column(set));
            assertFalse(kind, AgvnReadingKeys.add(set, LABELS));
            assertEquals(kind, before, set.toJson());
        }
        assertTrue(AgvnReadingKeys.column(layout(AgvnLayouts.VN)));
    }

    @Test
    public void aPlayersOwnKeysStayWhereTheyAre() throws IOException {
        AgvnLightLayout own = layout(AgvnLayouts.VN);
        own.elements.get(0).y = 0.07f; // Esc, moved up where "Lưu" and "Tải" go
        String before = own.toJson();
        assertTrue(AgvnReadingKeys.add(own, LABELS));
        assertEquals("only where nothing is", Arrays.asList("Tự chạy"), added(own));
        own.elements.remove(own.elements.size() - 1);
        assertEquals(before, own.toJson());

        own.elements.clear(); // a player who took every key away wants none
        assertFalse(AgvnReadingKeys.add(own, LABELS));
        assertFalse(AgvnReadingKeys.column(own));

        // once to keys the player arranged, as "Tua nhanh": one taken away stays away
        AgvnLightPrefs prefs = new AgvnLightPrefs(folder.getRoot());
        assertTrue(AgvnFastForward.adds(true, prefs.readingOffered("A")));
        prefs.setReadingOffered("A");
        assertFalse(AgvnFastForward.adds(true, new AgvnLightPrefs(folder.getRoot()).readingOffered("A")));
        assertFalse(prefs.readingOffered("B"));
        assertFalse("each its own", prefs.fastOffered("A"));
    }

    @Test
    public void theGameNeverGetsThemAsKeys() throws IOException {
        for (String key : AgvnReadingKeys.KEYS) {
            assertTrue(AgvnReadingKeys.is(key));
            assertEquals(AgvnLightActions.NONE, AgvnLightActions.of(key));
            assertEquals("a Windows game that loads the set", Binding.NONE, Binding.fromString(key));
        }
        assertFalse(AgvnReadingKeys.is(AgvnFastForward.BINDING));
        assertFalse(AgvnReadingKeys.is("KEY_ENTER"));
        // the engines' sides know them by the same names
        for (String side : new String[]{"src/main/renpy/agvn_reading.py", "src/main/assets/agvn/html-reading.js"}) {
            String code = new String(Files.readAllBytes(new File(side).toPath()), StandardCharsets.UTF_8);
            for (String key : new String[]{AgvnReadingKeys.SAVE, AgvnReadingKeys.AUTO}) assertTrue(side, code.contains(key));
        }
        assertTrue(Arrays.asList(AgvnHtmlNode.SCRIPTS).contains("agvn/html-reading.js"));
        assertTrue(new AgvnRenpyHost(null).canRead());
        assertFalse("no such keys in the engine", new AgvnGodotHost(null).canRead());
        assertFalse(new AgvnEasyRpgHost(null).canRead());
    }

    @Test
    public void aTapTheLastRunClosedOnIsForgotten() throws IOException {
        File reading = folder.newFile("agvn-renpy-reading8");
        for (String key : AgvnReadingKeys.KEYS) assertTrue(new File(reading.getPath() + "." + key).createNewFile());
        AgvnRenpyKeys.forget(reading);
        assertEquals(1, folder.getRoot().list().length);
        assertTrue(reading.isFile());
    }
}
