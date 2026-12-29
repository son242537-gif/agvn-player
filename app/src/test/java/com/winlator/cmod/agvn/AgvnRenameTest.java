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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** "Đổi tên": the new name, whether another game has it, and what is kept under a game's name. */
public class AgvnRenameTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File put(String path, String text, long date) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(date));
        return f;
    }

    private String read(String path) throws Exception {
        File f = new File(tmp.getRoot(), path);
        return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null;
    }

    private void folder(String from, String to, boolean both) {
        AgvnNamedFiles.folder(new File(tmp.getRoot(), from), new File(tmp.getRoot(), to), both);
    }

    @Test
    public void aNameTypedIsOneAFileCanHave() {
        assertEquals("Truyện của tôi - Phần 2", AgvnRename.name("Toeha", "  Truyện của tôi: Phần 2 "));
        assertEquals("a b c", AgvnRename.name("Toeha", "a/b\\c?"));
        assertEquals("Enter typed in the name", "a b", AgvnRename.name("Toeha", "a\nb\n"));
        assertEquals("no longer than a profile's", 80, AgvnRename.name("Toeha", String.join("", Collections.nCopies(99, "名"))).length());
        for (String none : new String[]{null, "", " / ", "..", "Toeha", " Toeha "}) assertNull(none, AgvnRename.name("Toeha", none));
        assertNull("the settings were opened and closed", AgvnRename.name("Tên: cũ", "Tên: cũ"));
        assertEquals("Tên - cũ", AgvnRename.name("Tên: cũ", "Tên - cũ"));
    }

    @Test
    public void theNameOfAnotherGameIsRefused() {
        Set<String> cards = new HashSet<>(Arrays.asList("toeha", "kana"));
        assertTrue("in any environment, in small or capital letters", AgvnRename.taken("Toeha", "KANA", cards));
        assertFalse(AgvnRename.taken("Toeha", "Toeha 2", cards));
        assertFalse("its own, written otherwise", AgvnRename.taken("Toeha", "TOEHA", cards));
    }

    @Test
    public void thePicturesAndTheProfileGoAlong() throws Exception {
        put("icons/Toeha.user.png", "picked", 1000000);
        put("icons/Toeha.png", "icon", 1000000);
        put("icons/Toeha.png.agvn", "1", 1000000);
        put("banners/Toeha.png", "the player's own", 1000000);
        put("profiles/Toeha/agvn-profile.json", "{}", 3000000);
        put("icons/Kana.user.png", "of an earlier game", 1000000);
        AgvnNamedFiles.carry(tmp.getRoot(), "Toeha", "Kana", false);
        assertEquals("picked", read("icons/Kana.user.png"));
        assertEquals("icon", read("icons/Kana.png"));
        assertEquals("the icon is not made again", "1", read("icons/Kana.png.agvn"));
        assertEquals("the player's own", read("banners/Kana.png"));
        assertEquals("{}", read("profiles/Kana/agvn-profile.json"));
        assertEquals(3000000, AgvnNamedFiles.profile(tmp.getRoot(), "Kana").lastModified());
        for (String old : new String[]{"icons/Toeha.user.png", "icons/Toeha.png", "banners/Toeha.png", "profiles/Toeha/agvn-profile.json"})
            assertNull("no game called so later gets it: " + old, read(old));
    }

    @Test
    public void aCoverTheAppMadeIsMadeAgainWithTheNewName() throws Exception {
        put("covers/Toeha.png", "Toeha", 1000000);
        put("covers/Toeha.png.agvn", "3", 1000000);
        put("covers/Kana.png", "of an earlier game", 1000000);
        AgvnNamedFiles.carry(tmp.getRoot(), "Toeha", "Kana", false);
        assertArrayEquals("the library makes one when there is none", new String[0], new File(tmp.getRoot(), "covers").list());
    }

    @Test
    public void whatAnEarlierGameLeftIsNotTakenOver() throws Exception {
        put("icons/Kana.user.png", "of an earlier game", 1000000);
        AgvnNamedFiles.carry(tmp.getRoot(), "Toeha", "Kana", false);
        assertNull(read("icons/Kana.user.png"));
    }

    @Test
    public void theSaveCopiesGoAlongAndAreNeverMixedOrLost() throws Exception {
        put("Saves/Toeha/auto-latest.zip", "newest", 5000000);
        put("Saves/Toeha/Toeha_1700000000000.zip", "older", 4000000);
        put("Saves/Kana/Kana_1700000000000.zip", "of an earlier game", 6000000);
        folder("Saves/Toeha", "Saves/Kana", false);
        assertEquals("newest", read("Saves/Kana/auto-latest.zip"));
        assertEquals("older", read("Saves/Kana/Toeha_1700000000000.zip"));
        assertNull("\"Khôi phục\" would take the newest of both", read("Saves/Kana/Kana_1700000000000.zip"));
        assertFalse(new File(tmp.getRoot(), "Saves/Toeha").exists());
        String[] aside = new File(tmp.getRoot(), "Saves").list((dir, name) -> name.startsWith("Kana_cu_"));
        assertEquals("what the earlier game had is still there", 1, aside.length);
        assertEquals("of an earlier game", read("Saves/" + aside[0] + "/Kana_1700000000000.zip"));
        folder("Saves/Nobody", "Saves/New", false);
        assertFalse("no copies yet", new File(tmp.getRoot(), "Saves/New").exists());
    }

    @Test
    public void aCardOfTheOldNameInAnotherEnvironmentKeepsItsOwn() throws Exception {
        put("icons/Toeha.user.png", "picked", 1000000);
        put("logs/Toeha/20261229-101500/tom-tat.txt", "summary", 2000000);
        put("logs/Toeha/20261229-101500/ram.txt", "ram", 3000000);
        AgvnNamedFiles.carry(tmp.getRoot(), "Toeha", "Kana", true);
        folder("logs/Toeha", "logs/Kana", true);
        assertEquals("picked", read("icons/Toeha.user.png"));
        assertEquals("picked", read("icons/Kana.user.png"));
        assertEquals("summary", read("logs/Toeha/20261229-101500/tom-tat.txt"));
        assertEquals("summary", read("logs/Kana/20261229-101500/tom-tat.txt"));
        assertEquals("the newest one counts", 3000000, new File(tmp.getRoot(), "logs/Kana/20261229-101500/ram.txt").lastModified());
    }

    /** The shared storage of a phone, like this PC's, has one file for both names: nothing may be deleted or written over. */
    @Test
    public void capitalLettersAloneLoseNothing() throws Exception {
        put("icons/toeha.user.png", "picked", 1000000);
        put("Saves/toeha/auto-latest.zip", "save", 1000000);
        for (boolean both : new boolean[]{false, true}) {
            AgvnNamedFiles.carry(tmp.getRoot(), "toeha", "Toeha", both);
            folder("Saves/toeha", "Saves/Toeha", both);
            assertEquals("picked", read("icons/toeha.user.png"));
            assertEquals("save", read("Saves/toeha/auto-latest.zip"));
        }
    }

    @Test
    public void theSettingsAndTheMenuRenameInTheSameWay() throws Exception {
        String editor = source("ui/shortcut/ShortcutEditorV2.kt");
        assertFalse("renamed the card's file alone, and said nothing of a name that was taken", editor.contains("renameTo("));
        assertTrue("Back closes the settings too, and the name typed was lost", editor.replaceAll("\\s+", " ")
                .matches(".*onDispose \\{[^{}]*com\\.winlator\\.cmod\\.agvn\\.AgvnRename\\.start\\(.*"));
        assertTrue(source("ui/library/BitmapComposeCompat.kt").contains("LibraryComposeHost.ACTION_RENAME"));
        assertTrue(source("ShortcutsFragment.java").contains("AgvnRename.ask("));
    }

    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
