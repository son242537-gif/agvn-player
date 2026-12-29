/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.cocos2dx.lib.GameControllerDelegate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/** The keys of the bar and of a keyboard in a KiriKiri game: the way the engine hears them, and its settings file. */
public class AgvnKrkr2KeysTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static String line(int button, int key) {
        return "<KeyMap key=\"" + button + "\" value=\"" + key + "\"/>";
    }

    /** Every key a visual novel is read with ("controls-vn.icp") does something, and no two are one button. */
    @Test
    public void theKeysOfANovelReachTheGame() throws Exception {
        String layout = new String(Files.readAllBytes(new File("src/main/assets/agvn/controls-vn.icp").toPath()), StandardCharsets.UTF_8);
        for (AgvnLightLayout.Element e : AgvnLightLayout.parse(AgvnLayouts.VN, layout, AgvnHtmlGame.RUNNER_KRKR2).elements) {
            assertTrue(e.bindings[0], AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_KRKR2, e.bindings[0]));
        }
        Set<Integer> buttons = new HashSet<>(), codes = new HashSet<>();
        for (int[] k : AgvnKrkr2Keys.KEYS) assertTrue(buttons.add(k[1]) && codes.add(k[2]));
        assertEquals(GameControllerDelegate.BUTTON_A, AgvnKrkr2Keys.button(KeyEvent.KEYCODE_ENTER));
        assertEquals(GameControllerDelegate.BUTTON_Z, AgvnKrkr2Keys.button(KeyEvent.KEYCODE_CTRL_LEFT));
        assertEquals(GameControllerDelegate.BUTTON_DPAD_DOWN, AgvnKrkr2Keys.button(KeyEvent.KEYCODE_DPAD_DOWN));
        assertEquals(KeyEvent.KEYCODE_BACK, AgvnKrkr2Keys.own(KeyEvent.KEYCODE_ESCAPE)); // the engine's name for Esc
        // the key picker offers no key that would do nothing
        assertFalse(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_KRKR2, "KEY_F5"));
        assertFalse(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_KRKR2, "MOUSE_MIDDLE_BUTTON"));
        assertTrue(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_KRKR2, "MOUSE_RIGHT_BUTTON"));
    }

    /**
     * The engine's own table of buttons, in the library the app has: as wide as its pairs of numbers, one after another
     * from BUTTON_A. A library built anew with another table fails here, not on a phone.
     */
    @Test
    public void theLibrarysTableHasTheseButtons() throws Exception {
        byte[] so = Files.readAllBytes(new File("src/main/jniLibs/arm64-v8a/libkrkr2yuri.so").toPath());
        ByteBuffer in = ByteBuffer.wrap(so).order(ByteOrder.LITTLE_ENDIAN);
        int[] table = {0x1C0, 0x1C1, 0x1C2, 0x1C3, 0x1C4, 0x1C5, 0x1B6, 0x1B8, 0x1B5, 0x1B7, 0, 0x1C6, 0x1C7};
        int at = -1;
        for (int i = 0; at < 0 && i + 4 * table.length <= so.length; i += 4) {
            int n = 0;
            while (n < table.length && in.getInt(i + 4 * n) == table[n]) n++;
            if (n == table.length) at = i;
        }
        assertNotEquals("no such table in the library", -1, at);
        for (int[] k : AgvnKrkr2Keys.KEYS) assertEquals(k[2], in.getInt(at + 4 * (k[1] - GameControllerDelegate.BUTTON_A)));
    }

    @Test
    public void aGameWithoutSettingsGetsThem() throws Exception {
        File dir = tmp.newFolder("Game");
        AgvnKrkr2Keys.prepare(dir);
        File file = new File(dir, AgvnKrkr2Keys.FILE);
        String xml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertTrue(xml, xml.startsWith("<?xml") && xml.contains(line(0x1C0, 13)) && xml.contains(line(0x1C5, 17)));
        javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        assertTrue(file.setLastModified(1_000_000_000_000L));
        AgvnKrkr2Keys.prepare(dir); // the next start: nothing to add, so nothing is written
        assertEquals(1_000_000_000_000L, file.lastModified());
    }

    /** Where a lock keeps others from reading (Windows; Linux reads on), and then with nothing to add. */
    @Test
    public void aFileThatCannotBeReadIsLeftAlone() throws Exception {
        File dir = tmp.newFolder("Game"), file = new File(dir, AgvnKrkr2Keys.FILE);
        String own = AgvnKrkr2Keys.with("").replace(line(0x1C0, 13), line(0x1C0, 32));
        Files.write(file.toPath(), own.getBytes(StandardCharsets.UTF_8));
        try (RandomAccessFile other = new RandomAccessFile(file, "rw"); FileLock lock = other.getChannel().lock(0, 1, false)) {
            AgvnKrkr2Keys.prepare(dir);
        }
        assertEquals(own, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void whatThePlayerSetStays() {
        String own = "<?xml version=\"1.0\"?>\n<GlobalPreference>\n    <Item key=\"fps_limit\" value=\"30\"/>\n"
                + "    <KeyMap key=\"448\" value=\"32\" />\n</GlobalPreference>\n";
        String with = AgvnKrkr2Keys.with(own);
        assertTrue(with.contains("fps_limit\" value=\"30\"") && with.contains("<KeyMap key=\"448\" value=\"32\" />"));
        assertFalse(with.contains(line(448, 13))); // the player's own key for that button
        assertTrue(with.contains(line(0x1C5, 17)) && with.endsWith("</GlobalPreference>\n"));
        assertEquals(with, AgvnKrkr2Keys.with(with));
        assertTrue(AgvnKrkr2Keys.with("<GlobalPreference />\n").endsWith("</GlobalPreference>\n"));
    }

    @Test
    public void aFileCutShortIsLeftAlone() {
        assertNull(AgvnKrkr2Keys.with("<GlobalPreference>\n    <Item key=\"a\" value=\"b\"/>\n"));
        assertNull(AgvnKrkr2Keys.with("not settings"));
    }
}
