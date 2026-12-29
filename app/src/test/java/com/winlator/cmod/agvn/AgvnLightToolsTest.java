/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import com.winlator.cmod.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The "Chạy nhẹ" toolkit: the Windows layouts as keys, what each key sends, where keys sit, settings and the HUD. */
public class AgvnLightToolsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static AgvnLightLayout layout(String kind) throws Exception {
        File f = new File("src/main/assets/" + AgvnLayouts.assetFor(kind));
        return AgvnLightLayout.parse(kind, new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void readsTheWindowsLayouts() throws Exception {
        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        assertEquals(7, rpg.elements.size());
        AgvnLightLayout.Element pad = rpg.elements.get(0);
        assertTrue(pad.pad);
        assertArrayEquals(new String[]{"KEY_UP", "KEY_RIGHT", "KEY_DOWN", "KEY_LEFT"}, pad.bindings);
        assertEquals(0.13f, pad.x, 1e-6);
        assertEquals("OK", rpg.elements.get(1).text);
        assertTrue(rpg.elements.get(1).round);

        AgvnLightLayout vn = layout(AgvnLayouts.VN);
        assertEquals(6, vn.elements.size());
        assertEquals("Tiếp", vn.elements.get(5).text);
        assertFalse(vn.elements.get(5).round); // a pill
        assertEquals("MOUSE_SCROLL_UP", vn.elements.get(1).bindings[0]);
        assertTrue(AgvnLightLayout.parse("vn", "not json").elements.isEmpty());
    }

    @Test
    public void theMenuSaysWhetherTheGameWaitsBehindIt() {
        AgvnLightTools.Host easyRpg = new AgvnEasyRpgHost(null), renpy = new AgvnRenpyHost(null), godot = new AgvnGodotHost(null);
        assertEquals("EasyRPG Player has a pause of its own", R.string.agvn_nc_light_paused, AgvnLightMenu.subtitle(easyRpg));
        for (AgvnLightTools.Host host : new AgvnLightTools.Host[]{renpy, godot}) {
            assertEquals(host.runner(), R.string.agvn_light_subtitle, AgvnLightMenu.subtitle(host));
            host.pause(true); // nothing, and no error
        }
    }

    @Test
    public void keysSendTheWindowsBindings() {
        assertEquals(KeyEvent.KEYCODE_CTRL_LEFT, AgvnLightActions.of("KEY_CTRL_L")); // "Tua": skip while held
        assertEquals(KeyEvent.KEYCODE_ESCAPE, AgvnLightActions.of("KEY_ESC"));
        assertEquals(KeyEvent.KEYCODE_Z, AgvnLightActions.of("KEY_Z"));
        assertEquals("KEY_ENTER", AgvnLightActions.defaultBinding(AgvnHtmlGame.RUNNER_RGSS, "KEY_Z")); // OK confirms in every RGSS version
        assertEquals("KEY_Z", AgvnLightActions.defaultBinding(AgvnHtmlGame.RUNNER_HTML, "KEY_Z")); // MV: Z is OK itself
        assertEquals(KeyEvent.KEYCODE_F5, AgvnLightActions.of("KEY_F5"));
        assertEquals(KeyEvent.KEYCODE_PAGE_UP, AgvnLightActions.of("KEY_PG_UP"));
        assertEquals(AgvnLightActions.RIGHT_CLICK, AgvnLightActions.of("MOUSE_RIGHT_BUTTON"));
        assertEquals(AgvnLightActions.SCROLL_UP, AgvnLightActions.of("MOUSE_SCROLL_UP"));
        assertEquals(AgvnLightActions.NONE, AgvnLightActions.of("GAMEPAD_BUTTON_A"));
        assertEquals(AgvnLightActions.NONE, AgvnLightActions.of(null));
        assertArrayEquals(new String[]{"z", "KeyZ", "90"}, AgvnLightActions.dom(KeyEvent.KEYCODE_Z));
        assertArrayEquals(new String[]{"ArrowLeft", "ArrowLeft", "37"}, AgvnLightActions.dom(KeyEvent.KEYCODE_DPAD_LEFT));
        assertArrayEquals(new String[]{" ", "Space", "32"}, AgvnLightActions.dom(KeyEvent.KEYCODE_SPACE));
        assertNull(AgvnLightActions.dom(KeyEvent.KEYCODE_VOLUME_UP));
    }

    @Test
    public void keysSitAndAreHitAsOnWindows() throws Exception {
        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        int w = 2400, h = 1080; // unit 24 px: the OK circle (scale 0.9) is 64.8 px across the radius
        AgvnLightLayout.Element ok = rpg.elements.get(1);
        assertEquals(64.8f, AgvnLightGeometry.halfWidth(ok, AgvnLightGeometry.unit(w)), 1e-3);
        assertEquals(1, AgvnLightGeometry.hit(rpg.elements, 0.865f * w + 60, 0.86f * h, w, h));
        assertEquals(-1, AgvnLightGeometry.hit(rpg.elements, w / 2f, h / 2f, w, h));
        AgvnLightLayout.Element pad = rpg.elements.get(0);
        float cx = pad.x * w, cy = pad.y * h;
        assertEquals(1, AgvnLightGeometry.padPart(pad, cx + 90, cy + 10, w, h)); // right
        assertEquals(2, AgvnLightGeometry.padPart(pad, cx + 10, cy + 90, w, h)); // down: y grows downwards
        assertEquals(3, AgvnLightGeometry.padPart(pad, cx - 90, cy - 10, w, h)); // left
        assertEquals(0, AgvnLightGeometry.padPart(pad, cx - 10, cy - 90, w, h)); // up
        assertEquals(1, AgvnLightGeometry.padPart(pad, cx + 80, cy - 60, w, h)); // the stronger axis wins
        assertEquals(-1, AgvnLightGeometry.padPart(pad, cx + 5, cy + 5, w, h)); // dead zone
        assertEquals(1, AgvnLightGeometry.padPart(pad, cx + 600, cy, w, h)); // slid past the edge, still steering
        assertArrayEquals(new float[]{0.5f, 1f}, AgvnLightGeometry.moved(1300, 5000, 100, 0, w, h), 1e-6f);
    }

    /** Aslant with two arrows at once, where the game can walk so: Godot, and web games that are not RPG Maker's. */
    @Test
    public void aPadHasEightDirectionsWhereTheGameHas() throws Exception {
        AgvnLightLayout.Element pad = layout(AgvnLayouts.RPG).elements.get(0);
        int w = 2400, h = 1080;
        int[][] eight = {{0}, {0, 1}, {1}, {1, 2}, {2}, {2, 3}, {3}, {0, 3}}; // up, up and right, right, ...
        int[] seen = new int[8];
        for (int degree = 0; degree < 360; degree++) {
            double a = Math.toRadians(degree);
            float x = pad.x * w + (float) Math.sin(a) * 90, y = pad.y * h - (float) Math.cos(a) * 90;
            int[] parts = AgvnLightGeometry.padParts(pad, x, y, w, h, true);
            assertEquals("the stronger one is the same", AgvnLightGeometry.padPart(pad, x, y, w, h), parts[0]);
            int[] sorted = parts.clone();
            java.util.Arrays.sort(sorted);
            int turn = Math.round(degree / 45f) % 8;
            assertArrayEquals(degree + " degrees", eight[turn], sorted);
            seen[turn]++;
            assertArrayEquals("four directions as before", new int[]{parts[0]}, AgvnLightGeometry.padParts(pad, x, y, w, h, false));
        }
        for (int n : seen) assertTrue("an eighth of the circle each: " + n, n >= 44 && n <= 46);
        assertEquals("the dead zone", 0, AgvnLightGeometry.padParts(pad, pad.x * w + 5, pad.y * h + 5, w, h, true).length);

        assertTrue(new AgvnGodotHost(null).eightWay());
        assertFalse(new AgvnRenpyHost(null).eightWay());
        assertFalse(new AgvnEasyRpgHost(null).eightWay()); // RPG Maker 2000 and 2003; XP to Ace have the default too
        for (String core : new String[]{"rpg_core.js", "rmmz_core.js"}) { // a web game: all but these
            File game = tmp.newFolder();
            assertTrue(new File(game, "js").mkdirs());
            assertFalse(AgvnHtmlHost.rpgMaker(game));
            Files.write(new File(game, "js/" + core).toPath(), new byte[1]);
            assertTrue(core, AgvnHtmlHost.rpgMaker(game));
        }
    }

    /** One switch with the Windows games: a choice made here waits in the file until one of them starts. */
    @Test
    public void vibrationIsAsTheWindowsGamesHaveItUntilItIsSet() throws Exception {
        File dir = tmp.newFolder("vibrates");
        AgvnLightPrefs prefs = new AgvnLightPrefs(dir);
        assertNull(prefs.vibrates());
        prefs.setVibrates(true);
        assertEquals(true, new AgvnLightPrefs(dir).vibrates());
        prefs.setVibrates(false);
        assertEquals("turned off here, whatever the Windows games have", false, new AgvnLightPrefs(dir).vibrates());
        prefs.setVibrates(null);
        assertNull(new AgvnLightPrefs(dir).vibrates());
    }

    @Test
    public void settingsLiveInAFileEveryProcessReads() throws Exception {
        File dir = tmp.newFolder("files");
        AgvnLightPrefs prefs = new AgvnLightPrefs(dir);
        assertEquals(AgvnLightPrefs.DEFAULT_OPACITY, prefs.opacity(), 1e-6);
        assertFalse(prefs.hud());
        prefs.setKeysHidden("/sdcard/Games/A", true);
        prefs.setOpacity(0.05f); // too faint: kept at the minimum
        prefs.setHud(true);
        assertFalse(prefs.cool("/sdcard/Games/A")); // "30 FPS, mát máy": off until the player wants it
        prefs.setCool("/sdcard/Games/A", true);
        prefs.setLayout("/sdcard/Games/A", "{\"elements\":[]}", 0);
        AgvnLightPrefs other = new AgvnLightPrefs(dir); // another process, later
        assertTrue(other.keysHidden("/sdcard/Games/A"));
        assertFalse(other.keysHidden("/sdcard/Games/B"));
        assertTrue(other.cool("/sdcard/Games/A"));
        assertFalse(other.cool("/sdcard/Games/B"));
        other.setCool("/sdcard/Games/A", false);
        assertFalse(new AgvnLightPrefs(dir).cool("/sdcard/Games/A"));
        assertEquals(AgvnLightPrefs.MIN_OPACITY, other.opacity(), 1e-6);
        assertTrue(other.hud());
        assertEquals("{\"elements\":[]}", other.layout("/sdcard/Games/A"));
        assertNull(other.layout("/sdcard/Games/B")); // a game with no key set of its own: its type's keys
        assertNull(other.positions("rpg"));
        java.util.Properties old = AgvnPropsFile.load(new File(dir, AgvnLightPrefs.FILE_NAME));
        old.setProperty("keys.rpg", "0.1,0.2,1.0"); // as AGVN 0.1.6-0.1.8 wrote it
        assertTrue(AgvnPropsFile.store(old, new File(dir, AgvnLightPrefs.FILE_NAME), null));
        assertEquals("0.1,0.2,1.0", new AgvnLightPrefs(dir).positions("rpg"));
        other.setKeysHidden("/sdcard/Games/A", false);
        assertFalse(new AgvnLightPrefs(dir).keysHidden("/sdcard/Games/A"));
        other.clearLayout("/sdcard/Games/A"); // kept as a saved set (AgvnLightSets.keep): the game's pick shows
        AgvnLightPrefs after = new AgvnLightPrefs(dir);
        assertNull(after.layout("/sdcard/Games/A"));
        assertEquals(0, after.layoutBase("/sdcard/Games/A"));
    }

    /** The settings file is replaced whole, also over one that exists (File.renameTo refuses that on Windows). */
    @Test
    public void settingsFileIsReplacedWhole() throws Exception {
        File dir = tmp.newFolder("props");
        File file = new File(dir, "a.properties");
        java.util.Properties props = new java.util.Properties();
        for (int i = 1; i <= 3; i++) {
            props.setProperty("n", String.valueOf(i));
            assertTrue(AgvnPropsFile.store(props, file, null));
            assertEquals(String.valueOf(i), AgvnPropsFile.load(file).getProperty("n"));
        }
        assertArrayEquals(new String[]{"a.properties"}, dir.list()); // no .tmp left behind
        File busy = new File(dir, "busy.properties");
        assertTrue(new File(busy, "inside").mkdirs()); // a folder in the way: the move fails
        assertFalse(AgvnPropsFile.store(props, busy, null));
        assertTrue(new File(busy, "inside").isDirectory());
        assertFalse(new File(dir, "busy.properties.tmp").exists());
        assertTrue(AgvnPropsFile.load(new File(dir, "missing")).isEmpty());
    }

    @Test
    public void hudLeavesOutWhatItCannotMeasure() {
        assertEquals("FPS 60 · Game 412 MB · RAM trống 2,3 GB · Pin 78% · 38,5°C", AgvnLightHud.text(60, 412, 2355, 78, 38.5f));
        assertEquals("RAM trống 1,0 GB · Pin 5%", AgvnLightHud.text(-1, -1, 1024, 5, Float.NaN));
    }

    @Test
    public void htmlKeysForceTheKeyCode() {
        String js = AgvnHtmlKeys.press(AgvnLightActions.dom(KeyEvent.KEYCODE_ESCAPE), true);
        assertTrue(js.contains("'keydown'") && js.contains("key:'Escape'") && js.contains("n=27;"));
        assertEquals("'it\\'s \\u003c/script>'", AgvnHtmlKeys.js("it's </script>"));
        assertTrue(AgvnHtmlKeys.mouse(AgvnLightActions.RIGHT_CLICK).contains("m('mousedown',2,2)"));
        assertTrue(AgvnHtmlKeys.mouse(AgvnLightActions.SCROLL_UP).contains("deltaY:-120"));
        assertEquals("", AgvnHtmlKeys.mouse(KeyEvent.KEYCODE_A));
        String typed = AgvnHtmlKeys.typed('a');
        assertTrue(typed.contains("'keypress'") && typed.contains("n=97;") && typed.contains("n=65;"));
    }

    @Test
    public void aTypedMarkComesFromItsKeyOfAPcsKeyboard() {
        // every mark had keyCode 0: a game that tells keys by their number heard of none
        String[][] keys = {{".", "Period", "190"}, {"-", "Minus", "189"}, {"/", "Slash", "191"}, {"'", "Quote", "222"},
                {"\\", "Backslash", "220"}, {"7", "Digit7", "55"}, {"z", "KeyZ", "90"}, {" ", "Space", "32"}};
        for (String[] k : keys) assertTyped(k[0], k[1], k[2], false);
        String[][] shifted = {{"!", "Digit1", "49"}, {")", "Digit0", "48"}, {"@", "Digit2", "50"}, {"?", "Slash", "191"},
                {"_", "Minus", "189"}, {"\"", "Quote", "222"}, {"|", "Backslash", "220"}, {"Z", "KeyZ", "90"}};
        for (String[] k : shifted) assertTyped(k[0], k[1], k[2], true);
        assertTyped("\u1ebf", "", "0", false); // no key of its own
    }

    private static void assertTyped(String ch, String code, String keyCode, boolean shift) {
        String js = AgvnHtmlKeys.typed(ch.charAt(0));
        for (String event : new String[]{"keydown", "keypress", "keyup"})
            assertTrue(js, js.contains("('" + event + "',{key:" + AgvnHtmlKeys.js(ch) + ",code:'" + code + "'" + (shift ? ",shiftKey:true" : "") + ",bubbles"));
        assertEquals(js, 3, js.split("n=" + keyCode + ";", -1).length + js.split("n=" + (int) ch.charAt(0) + ";", -1).length - 2
                - (keyCode.equals(String.valueOf((int) ch.charAt(0))) ? 3 : 0));
    }
}
