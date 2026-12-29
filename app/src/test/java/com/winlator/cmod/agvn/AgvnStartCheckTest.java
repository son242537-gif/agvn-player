/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A game opened by its home-screen icon or from Big Picture was not checked at all before it started. */
public class AgvnStartCheckTest {
    @Test
    public void aStartIsCheckedOnce() {
        assertTrue("an icon pinned long ago", AgvnStartCheckActivity.wanted("/data/x/Desktop/Game.desktop", false));
        assertFalse("the library asked already", AgvnStartCheckActivity.wanted("/data/x/Desktop/Game.desktop", true));
        assertFalse("an environment's desktop", AgvnStartCheckActivity.wanted(null, false));
        assertFalse("nor so", AgvnStartCheckActivity.wanted("", false));
    }

    @Test
    public void theGameScreenAsksBeforeItOpensAnything() throws IOException {
        String screen = read("XServerDisplayActivity.java");
        int check = screen.indexOf("AgvnStartCheckActivity.stop(this)");
        assertTrue("no question over a locked app", check > screen.indexOf("AgvnAppLock.stop(this)"));
        assertTrue("another app's start first becomes the library's", check > screen.indexOf("AgvnOutsideStart.stop(this)"));
        assertTrue("Chạy nhẹ is checked too", check < screen.indexOf("AgvnHtmlGame.redirect(this)"));
    }

    @Test
    public void theLibraryIsNotAskedTwice() throws IOException {
        for (String file : new String[]{"ShortcutsFragment.java", "GameDetailFragment.java", "agvn/AgvnRelaunch.java"})
            assertTrue(file, read(file).contains("PreLaunchCheck.start("));
        assertTrue(read("agvn/PreLaunchCheck.java").contains("startActivity(AgvnStartCheckActivity.passed(game))"));
        assertTrue("checked for Chạy nhẹ, not for Windows",
                read("agvn/AgvnHtmlGame.java").contains("intent.removeExtra(AgvnStartCheckActivity.EXTRA_DONE)"));
    }

    /** "Tự sửa lỗi" changed the way a page game runs and the player chose "later": "Chơi" and an icon ask about its saves too. */
    @Test
    public void everyStartSeesToTheSavesOfAGameWhoseWayChanged() throws IOException {
        String check = read("agvn/PreLaunchCheck.java");
        int saves = check.indexOf("AgvnPageSaveMove.before(activity, shortcut, parts);");
        assertTrue("goes on by itself: run again, a start whose mark stays would ask for ever", saves > check.indexOf("AgvnStartCard.ready(activity, shortcut)"));
        assertTrue("a headset's start too", read("agvn/AgvnRelaunch.java").contains("AgvnPageSaveMove.before(a, s, () -> XrActivity.openIntent("));
        for (String file : new String[]{"ShortcutsFragment.java", "GameDetailFragment.java"})
            assertFalse(file, read(file).contains("XrActivity.openIntent(activity, shortcut.container.id, shortcut.file.getPath())"));
        assertTrue("from the game's menu", read("agvn/AgvnHtmlGame.java").contains("shortcut.putExtra(AgvnPageSaveMove.EXTRA, \"1\");"));
    }

    /** A full phone, or a page that did not hand over its saves: the mark went, and the game started without a word. */
    @Test
    public void savesThatCouldNotBeMovedAreAskedAboutAgain() throws IOException {
        String saves = read("agvn/AgvnPageSaveSwitch.java");
        assertEquals("only with an answer, or once they are moved", 1, count(saves, "AgvnPageSaveMove.mark(s, null)"));
        String failed = saves.substring(saves.indexOf("private void failed()"), saves.indexOf("private void box("));
        assertTrue(failed.contains("this::start") && !failed.contains("over("));
        assertTrue("the player can go on without", saves.contains(".setNegativeButton(R.string.agvn_nc_move_no, (d, w) -> over(0))"));
        assertTrue("before the file is compared", saves.indexOf("if (!bring.call()) throw") < saves.indexOf("move.step(light)"));
        assertTrue("a screen that is gone", saves.contains("if (!AgvnPageSaveWait.gone(activity)) last.run();"));
    }

    /** A question closed without an answer that left the invisible screen open would leave the phone seeming dead. */
    @Test
    public void everyNoEndsTheCheck() throws IOException {
        int[] questions = {2, 2, 1};
        String[] files = {"PreLaunchCheck", "AgvnGameFilesCheck", "AgvnPowerSave"};
        for (int i = 0; i < files.length; i++) {
            String code = read("agvn/" + files[i] + ".java");
            assertEquals(files[i], questions[i], count(code, "new AlertDialog.Builder("));
            assertEquals(files[i] + ": Back", questions[i],
                    count(code, ".setOnCancelListener(d -> AgvnStartCheckActivity.over(activity))"));
            assertFalse(files[i] + ": a button that does nothing", code.contains(", null)\n"));
        }
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
    }
}
