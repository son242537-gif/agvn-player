/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** PlayerPrefs of games with Japanese names, in a user.reg as Wine writes it (dump_strW of its server/unicode.c). */
public class AgvnSavePrefsTest {
    private static final String KEY = "Software\\スタジオ\\ゲームA";
    /** ム is U+30E0, and the A after it a hex digit: Wine writes four digits then, which these have anyway. */
    private static final String HEADER = "[Software\\\\\\x30b9\\x30bf\\x30b8\\x30aa\\\\\\x30b2\\x30fc\\x30e0A]";
    private static final String START = "WINE REGISTRY Version 2\n;; All keys relative to \\\\User\\\\S-1-5-21-0-0-0-1000\n\n"
            + "#arch=win64\n\n[Software\\\\Other] 1700000000\n#time=1da170000000000\n\"\\x30bb\\x30fc\\x30d6_h1\"=dword:00000001\n\n";
    private static final String VALUES = "\"\\x30bb\\x30fc\\x30d6_h1\"=dword:00000007\n\"Name_h2\"=hex:41,42,\\\n  43,00\n"
            + "\"\\x9032\\x5ea62_h3\"=hex(4):00,00,00,00,00,00,f0,3f\n";
    private static final String END = "\n[Software\\\\Wine\\\\Fonts] 1700000000\n#time=1da170000000000\n\"LogPixels\"=dword:00000060\n";
    private static final List<String> LINES = Arrays.asList("\"\\x30bb\\x30fc\\x30d6_h1\"=dword:00000007",
            "\"Name_h2\"=hex:41,42,43,00", "\"\\x9032\\x5ea62_h3\"=hex(4):00,00,00,00,00,00,f0,3f");

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File reg(String text) throws Exception {
        File f = tmp.newFile();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static String text(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static String played(String header) {
        return header + " 1700000000\n#time=1da180000000000\n" + VALUES;
    }

    @Test
    public void valuesUnderAJapaneseNameAreFound() throws Exception {
        File userReg = reg(START + played(HEADER) + END);
        assertEquals(LINES, AgvnSavePrefs.read(userReg, KEY));
        assertEquals(0x1da180000000000L, AgvnSavePrefs.time(userReg, KEY));
        assertEquals(Collections.emptyList(), AgvnSavePrefs.read(userReg, "Software\\スタジオ"));
        assertEquals(Collections.emptyList(), AgvnSavePrefs.read(userReg, null));
        assertEquals(Collections.emptyList(), AgvnSavePrefs.read(new File(tmp.getRoot(), "none.reg"), KEY));
    }

    @Test
    public void exportDeleteAndImportGiveThemBack() throws Exception {
        File game = tmp.newFolder("game"), profile = tmp.newFolder("xuser"), userReg = reg(START + played(HEADER) + END);
        File zip = new File(tmp.getRoot(), "save.zip"), kept = new File(tmp.getRoot(), "kept.zip");
        assertEquals(3, AgvnSaveTransfer.export(Collections.emptyList(), AgvnSavePrefs.read(userReg, KEY), "Game", zip));
        Files.write(userReg.toPath(), (START + END).getBytes(StandardCharsets.UTF_8));

        AgvnSaveOwners alone = new AgvnSaveOwners(new AgvnSaveOwners.Game("Game", new File(game, "Game.exe"), null, ""),
                Collections.emptyList());
        AgvnSavePutBack in = new AgvnSavePutBack("Game", Collections.emptyList(), alone, profile, userReg, KEY);
        List<AgvnSaveTransfer.Source> picked = Collections.singletonList(AgvnSaveTransfer.file(zip));
        assertEquals(3, in.run(picked, kept));
        assertEquals(LINES, AgvnSavePrefs.read(userReg, KEY));
        assertFalse(in.prefsLeft || kept.exists());
        // the key as Wine names it, or the game does not see it, and every other line as it was
        assertTrue(text(userReg).startsWith(START + END + "\n" + HEADER + " "));
        assertEquals(START + END, text(new File(userReg.getPath() + AgvnSavePrefs.BEFORE)));

        // a game whose names cannot be read: the player is told
        in = new AgvnSavePutBack("Game", Collections.emptyList(), alone, profile, userReg, null);
        assertEquals(0, in.run(picked, kept));
        assertTrue(in.prefsLeft);
    }

    @Test
    public void onlyTheValuesThatCameChange() throws Exception {
        String more = "\"\\x65b0_h9\"=dword:00000009\n#class=\"x\"\n";
        File userReg = reg(START + played(HEADER) + more + END);
        long before = AgvnSavePrefs.time(userReg, KEY);
        List<String> in = Arrays.asList("\"NAME_h2\"=hex:44,00", "\"\\x30bb\\x30fc\\x30d6_h1\"=dword:00000001", "\"new_h4\"=dword:00000004");
        assertEquals(3, AgvnSavePrefs.write(userReg, KEY.toLowerCase(java.util.Locale.ROOT), in));
        String now = text(userReg);
        assertTrue(now.startsWith(START + HEADER + " "));
        assertTrue(now.endsWith("\n" + in.get(1) + "\n" + in.get(0) + "\n\"\\x9032\\x5ea62_h3\"=hex(4):00,00,00,00,00,00,f0,3f\n"
                + more + in.get(2) + "\n" + END));
        assertTrue(AgvnSavePrefs.time(userReg, KEY) > before); // put in just now: newer than what another Wine has
        assertEquals(START + played(HEADER) + more + END, text(new File(userReg.getPath() + AgvnSavePrefs.BEFORE)));
        assertEquals(0, AgvnSavePrefs.write(userReg, KEY, Arrays.asList("#time=1", "\"cut", "\"x\"=")));
        assertEquals(now, text(userReg));
    }

    /** "Đồ họa Thấp" puts its value under a key of its own, in UTF-8, before or after the one Wine wrote. */
    @Test
    public void aKeyTheAppWroteForTheGameCountsToo() throws Exception {
        String quality = "\"UnityGraphicsQuality_h1669003810\"=dword:00000000";
        String own = "\n[Software\\\\スタジオ\\\\ゲームA] 1700000000\n#time=17a4c55bb00\n" + quality + "\n";
        for (String text : new String[]{START + played(HEADER) + own + END, START + own.substring(1) + "\n" + played(HEADER) + END}) {
            File userReg = reg(text);
            assertTrue(AgvnSavePrefs.read(userReg, KEY).containsAll(LINES) && AgvnSavePrefs.read(userReg, KEY).contains(quality));
            assertEquals(0x1da180000000000L, AgvnSavePrefs.time(userReg, KEY));
            AgvnSavePrefs.write(userReg, KEY, Collections.singletonList("\"Name_h2\"=hex:44,00"));
            assertTrue(AgvnSavePrefs.read(userReg, KEY).contains("\"Name_h2\"=hex:44,00"));
            assertEquals(4, AgvnSavePrefs.read(userReg, KEY).size());
        }
    }

    /** Wine reads up to four digits after \x: a character with fewer is written with all four before a digit. */
    @Test
    public void namesAreEscapedAsWineDoes() throws Exception {
        File userReg = reg("WINE REGISTRY Version 2\n");
        List<String> value = Collections.singletonList("\"é1é\"=\"C:\\\\セーブ\"");
        assertEquals(1, AgvnSavePrefs.write(userReg, "Software\\Café \"5\"\\é2 [x]", value));
        assertTrue(text(userReg).startsWith("WINE REGISTRY Version 2\n\n[Software\\\\Caf\\xe9 \"5\"\\\\\\x00e92 \\[x\\]] "));
        assertTrue(text(userReg).endsWith("\n\"\\x00e91\\xe9\"=\"C:\\\\\\x30bb\\x30fc\\x30d6\"\n"));
        assertEquals(1, AgvnSavePrefs.read(userReg, "software\\CAFÉ \"5\"\\é2 [X]").size());
        assertEquals(0, AgvnSavePrefs.write(reg(""), KEY, LINES)); // cut short: Wine would not read what is added
    }
}
