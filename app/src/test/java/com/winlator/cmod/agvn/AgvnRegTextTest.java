/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.WineRegistryEditor;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Names and times the app puts into a Wine registry file, in the form Wine gives them. */
public class AgvnRegTextTest {
    private static final String KEY = "Software\\スタジオ\\ゲームA [EN]", QUALITY = AgvnUnityQuality.VALUE;
    /** As Wine writes that key once the game has run. */
    private static final String HEADER = "[Software\\\\\\x30b9\\x30bf\\x30b8\\x30aa\\\\\\x30b2\\x30fc\\x30e0A \\[EN\\]]";
    private static final String REG = "WINE REGISTRY Version 2\n;; All keys relative to \\\\User\\\\S-1-5-21-0-0-0-1000\n\n"
            + "#arch=win64\n\n[Software\\\\Other] 1700000000\n#time=1da170000000000\n\"a\"=dword:00000001\n\n"
            + HEADER + " 1700000000\n#time=1da170000000000\n\"" + QUALITY + "\"=dword:00000002\n\"\\x540d\\x524d\"=\"C:\\\\\\x30bb\\x30fc\\x30d6\"\n\n"
            + "[Software\\\\Wine] 1700000000\n#time=1da170000000000\n\"Version\"=\"win10\"\n";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File reg() throws Exception {
        File f = tmp.newFile("user.reg");
        Files.write(f.toPath(), REG.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void aTimeIsCountedFrom1601() {
        assertEquals("#time=19db1ded53e8000", AgvnRegText.time(0)); // 1970, as Windows counts it
        assertEquals("#time=1da1747c66d0000", AgvnRegText.time(1_700_000_000_000L));
    }

    @Test
    public void textGoesInAndOutAsWineWritesIt() {
        assertEquals("\\x30bb\\x30fc\\x30d6", AgvnRegText.ascii("セーブ"));
        assertEquals("four digits before one more", "\\x00e91\\xe9g", AgvnRegText.ascii("é1ég"));
        assertEquals("Software\\\\Caf\\xe9 \\[x\\]", AgvnRegText.key("Software\\Café [x]"));
        for (String text : new String[]{"\"C:\\\\\\x30bb\\x30fc\\x30d6\"", "\"\\x00e91\\xe9g\"", "\"a \\\"b\\\"\\\\\""})
            assertEquals(text, AgvnRegText.ascii(quoted(AgvnRegText.plain(text))));
        assertEquals("a backslash of its own before an x", "C:\\x30bb", AgvnRegText.plain("C:\\\\x30bb"));
        assertEquals("hex:41,\\\n  42", AgvnRegText.plain("hex:41,\\\n  42"));
    }

    /** What the editor does with {@code "text"} it is given. */
    private static String quoted(String text) {
        return "\"" + text.substring(1, text.length() - 1).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    @Test
    public void theEditorFindsTheKeyWineWrote() throws Exception {
        try (WineRegistryEditor editor = new WineRegistryEditor(reg())) {
            assertEquals(Integer.valueOf(2), editor.getDwordValue(KEY, QUALITY));
            assertEquals("C:\\セーブ", editor.getStringValue(KEY, "名前"));
            assertEquals("win10", editor.getStringValue("Software\\Wine", "Version"));
            assertNull(editor.getDwordValue("Software\\スタジオ\\ゲーム", QUALITY));
        }
    }

    /** One key of the game, not two: of two Wine keeps the values of the one that comes later, the game's own. */
    @Test
    public void theLowestQualityReplacesTheGamesOwn() throws Exception {
        // WineRegistryEditor renames over existing files, which java.io.File cannot do on Windows.
        Assume.assumeTrue("rename-over needs a POSIX file system", File.separatorChar == '/');
        File userReg = reg();
        AgvnUnityQuality.set(userReg, KEY, true);
        assertEquals(REG.replace("dword:00000002", "dword:00000000"), text(userReg));
        AgvnUnityQuality.set(userReg, KEY, false);
        assertEquals(REG.replace("\"" + QUALITY + "\"=dword:00000002\n", ""), text(userReg));

        long before = System.currentTimeMillis();
        AgvnUnityQuality.set(userReg, "Software\\社\\新作", true);
        assertEquals(1, AgvnSavePrefs.read(userReg, "Software\\社\\新作").size());
        assertTrue(text(userReg).contains("[Software\\\\\\x793e\\\\\\x65b0\\x4f5c] "));
        long written = AgvnSavePrefs.written(userReg, "Software\\社\\新作");
        assertTrue("not in 1970", written >= before && written <= System.currentTimeMillis());
    }

    @Test
    public void aGameTheOldAppCouldNotReachGetsItOnceMore() {
        assertEquals("as the old app wrote it", "1", AgvnUnityQuality.mark("Software\\Some Studio\\My Game"));
        assertEquals("2", AgvnUnityQuality.mark(KEY));
        assertEquals("2", AgvnUnityQuality.mark("Software\\Studio\\Game [EN]"));
    }

    private static String text(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
