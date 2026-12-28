/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnGracefulExit.Step;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Every way out of a game lets it save first; a frozen one can still be ended at once. */
public class AgvnGracefulExitTest {
    @Test
    public void theExeOfAPathOrACommandLine() {
        // Wine names a process after its Windows path; the launch path may be Android's, quoted, with arguments
        assertEquals("thornsin.exe",
                AgvnGracefulExit.exeName("D:\\_.normedia\\THORNSIN-v0.7.5\\ThornSin\\ThornSin.exe"));
        assertEquals("game.exe", AgvnGracefulExit.exeName("\"/storage/emulated/0/Download/Rina/Game.exe\" -windowed"));
        assertEquals("avdirectorlife-win64-shipping.exe",
                AgvnGracefulExit.exeName("D:\\AV\\AVDirectorLife\\Binaries\\Win64\\AVDirectorLife-Win64-Shipping.exe"));
        assertEquals("", AgvnGracefulExit.exeName(null));
    }

    @Test
    public void aGameThatClosedOrAsksIsWaitedForNoLonger() {
        assertEquals(Step.END, AgvnGracefulExit.step(true, false, false, 100));
        assertEquals("its own \"quit?\" box", Step.END, AgvnGracefulExit.step(false, true, false, 100));
    }

    /** The player of a frozen game is not made to wait to the end, nor offered it over a game that is just saving. */
    @Test
    public void aSlowOneCanBeEndedByThePlayerAndIsEndedInTheEnd() {
        List<Long> offers = new ArrayList<>();
        boolean offered = false;
        long t = 0;
        for (Step step = Step.WAIT; step != Step.END; t += AgvnGracefulExit.STEP_MS) {
            step = AgvnGracefulExit.step(false, false, offered, t);
            if (step != Step.OFFER) continue;
            offers.add(t);
            offered = true;
        }
        assertEquals("once", Collections.singletonList(AgvnGracefulExit.SLOW_MS), offers);
        assertEquals(AgvnGracefulExit.WAIT_MS, t - AgvnGracefulExit.STEP_MS);
    }

    /** "Mở lại game ngay" and the bar's "✕ Thoát" ended Wine at once, and what the game had not written was lost. */
    @Test
    public void onlyACrashedGameIsEndedWithoutBeingAsked() throws IOException {
        List<String> now = new ArrayList<>();
        File[] files = new File("src/main/java/com/winlator/cmod/agvn").listFiles((dir, name) -> name.endsWith(".java"));
        for (File file : files) if (read(file).contains("agvnExitNow(")) now.add(file.getName());
        assertEquals(Collections.singletonList("AgvnUnityCrashWatch.java"), now);
        String screen = read(new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java"));
        assertEquals("Wine's own end, and the end of the wait", 2, screen.split("this::exit\\b", -1).length - 1);
    }

    @Test
    public void renpyAsksThePlayerItself() {
        assertTrue(new AgvnRenpyHost(null).asksToQuit());
        assertFalse("the menu asks", new AgvnGodotHost(null).asksToQuit());
    }

    /** While ⏸ is on, the screen takes no touch outside the menu: neither button of the question did anything. */
    @Test
    public void aPausedGameRunsAgainBeforeTheQuestion() throws IOException {
        String screen = read(new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java"));
        String menuExit = screen.substring(screen.indexOf("btItemExit.setOnClickListener("));
        int resumed = menuExit.indexOf("if (isPaused) btItemPause.callOnClick();");
        assertTrue(resumed > 0 && resumed < menuExit.indexOf("AgvnGracefulExit.ask("));
    }

    /** The player who left the app while the game was closing stopped it there: it was ended before it could save. */
    @Test
    public void aClosingGameIsNotStoppedWithTheApp() throws IOException {
        String screen = read(new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java"));
        String away = screen.substring(screen.indexOf("public void onPause() {"), screen.indexOf("private void enterPipMode() {"));
        assertTrue(away.contains("closing = agvnClosing && !ending;"));
        assertTrue(away.contains("if (!closing) environment.onPause();"));
        assertTrue(away.contains("if (ending || !closing && !"));
    }

    /** Yellow words on the light grey button of Android's oldest theme, which "Chạy nhẹ" has: nobody could read them. */
    @Test
    public void theQuestionsButtonsDoNotTakeTheGamesTheme() throws IOException {
        String bar = read(new File("src/main/java/com/winlator/cmod/agvn/AgvnWarningBar.java"));
        assertTrue(bar.contains("themed = new ContextThemeWrapper(activity, android.R.style.Theme_Material);"));
        assertTrue(bar.contains("new Button(themed, null, android.R.attr.borderlessButtonStyle)"));
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
