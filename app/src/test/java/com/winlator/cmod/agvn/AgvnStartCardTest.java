/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnStartCard.State.GONE;
import static com.winlator.cmod.agvn.AgvnStartCard.State.NO_PROGRAM;
import static com.winlator.cmod.agvn.AgvnStartCard.State.READY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The home-screen icon of a removed game, and a card that had lost its Exec line, started Wine with nothing to run, and
 * the app died in FileUtils.getDirname (test phone, 29/12/2026).
 */
public class AgvnStartCardTest {
    private static final String GAME = " \"/storage/emulated/0/AGVN/Toeha/Toeha.exe\"";

    @Test
    public void theIconOfARemovedGameStartsNothing() {
        assertEquals(GONE, AgvnStartCard.of(false, null, null));
        assertEquals("nor from what the library had read before", GONE, AgvnStartCard.of(false, "", GAME));
        assertEquals("nor on Chạy nhẹ", GONE, AgvnStartCard.of(false, "html", GAME));
    }

    @Test
    public void aCardWithoutAProgramIsAskedAbout() {
        // the last one: an Exec line cut before the program
        for (String path : new String[]{null, "", " ", " \"", "wfm.exe", "env WINEPREFIX=\"/data/files/home/xuser/.wine\" wine"})
            assertEquals("path: " + path, NO_PROGRAM, AgvnStartCard.of(true, "", path));
        assertEquals("a game set to Windows", NO_PROGRAM, AgvnStartCard.of(true, "wine", ""));
        assertEquals("Chạy nhẹ needs the game's folder only", READY, AgvnStartCard.of(true, "renpy", ""));
    }

    @Test
    public void everyProgramOfACardStarts() {
        for (String path : new String[]{GAME, " \"/storage/1234-ABCD/Games/A B/Game.exe\" -window", " \"D:\\\\Games\\\\Game.exe\"",
                " C:\\Program Files\\Game\\game.exe", " C:\\users\\xuser\\Desktop\\Game.lnk"})
            assertEquals("path: " + path, READY, AgvnStartCard.of(true, "", path));
    }

    @Test
    public void everyStartLooksAtTheCardFirst() throws Exception {
        String start = read("XServerDisplayActivity.java");
        int light = start.indexOf("AgvnHtmlGame.redirect(this)"), look = start.indexOf("AgvnStartCard.stop(this)");
        assertTrue("once Chạy nhẹ has not taken the game", light > 0 && look > light);
        assertTrue("before the play is counted and the card is written", look < start.indexOf("AgvnPlayTime.started(this, shortcut);"));
        assertTrue(read("agvn/PreLaunchCheck.java").contains("AgvnStartCard.ready(activity, shortcut)"));
        assertTrue("a folder that suits Chạy nhẹ only now has no .exe to pick",
                read("agvn/AgvnStartCard.java").contains("of(s.file.isFile(), AgvnLightRecheck.runner(s), s.path)"));
    }

    @Test
    public void aCardThatIsGoneIsNotWrittenBack() throws Exception {
        String save = read("container/Shortcut.java").split("public void saveData\\(\\) \\{\\s+")[1];
        assertTrue("a list read before the game was removed saved an empty card of it", save.startsWith("if (!file.isFile()) return;"));
    }

    @Test
    public void theGamePageRemovesAsTheLibraryDoes() throws Exception {
        String page = read("GameDetailFragment.java");
        assertFalse("its .lnk and its icon stayed", page.contains("file.delete()"));
        assertTrue(page.contains("ShortcutsFragment.removeShortcut("));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
