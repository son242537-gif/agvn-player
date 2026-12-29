/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * "The game started" speaks of the game, not of Wine's desktop: a sample that only returns 3 ended four times on a POCO
 * (29/12/2026) without a question, the desktop having drawn 30 times, while one whose desktop drew 15 times was asked
 * about.
 */
public class AgvnOwnWindowTest {
    private static final long START = 50_000_000;

    @Before
    public void aNewGame() throws Exception {
        AgvnDoctorTest.load();
        AgvnSessionTrack.start(START);
    }

    /** Wine's desktop, as it draws while Wine starts. */
    private static void desktop(int times) {
        for (int i = 0; i < times; i++) AgvnOwnWindow.drew(false, true, 1280, 720, 1280, 720, null);
    }

    private static void game(int width, int height, int times) {
        for (int i = 0; i < times; i++) AgvnOwnWindow.drew(true, true, width, height, 1280, 720, null);
    }

    /** The session as the doctor reads it (AgvnDoctor.evidence) when Wine ends by itself after {@code seconds}. */
    private static AgvnEvidence ended(int seconds) {
        AgvnSessionTrack.wineEnded();
        AgvnSessionTrack.exitStarted();
        return evidence(seconds);
    }

    private static AgvnEvidence evidence(int seconds) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = AgvnSessionTrack.endedByGame();
        ev.playerQuit = AgvnSessionTrack.playerQuit();
        ev.started = AgvnSessionTrack.started();
        ev.bigWindowSeen = AgvnSessionTrack.bigWindowSeen();
        ev.windowSeen = AgvnOwnWindow.seen();
        ev.exitKnown = AgvnGameEnd.known();
        ev.exitClean = AgvnGameEnd.clean();
        ev.seconds = seconds;
        return ev;
    }

    private static String found(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        return f == null ? null : f.id();
    }

    @Test
    public void onlyWinesDesktopDrew() {
        desktop(31);
        assertFalse(AgvnSessionTrack.started());
        assertFalse(AgvnSessionTrack.bigWindowSeen());
        assertEquals("no frame of the game's", 0, AgvnSessionTrack.firstFrameMs());
        AgvnGameEnd.ended(3);
        AgvnEvidence ev = ended(4);
        assertEquals("no-start", found(ev));
        assertFalse(ev.good());
        assertEquals("Game tự tắt sau 4 giây mà app không nhận ra lỗi nào: không thấy cửa sổ nào của game, 0 khung hình"
                + " đưa ra (Vulkan, OpenGL), mã thoát 3, người chơi bấm 0 lần", AgvnOwnWindow.closedSoon(4, AgvnGameEnd.told()));
    }

    @Test
    public void aGameThatPresentsItsFramesStarted() {
        desktop(31); // DXVK, Vulkan and OpenGL frames never reach a window
        for (int i = 0; i < AgvnSessionTrack.STARTED_UPDATES; i++) AgvnSessionTrack.onPresent();
        assertTrue(AgvnSessionTrack.started());
        assertTrue(AgvnSessionTrack.bigWindowSeen());
        assertTrue(AgvnSessionTrack.firstFrameMs() != 0);
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = evidence(600);
        assertNull(found(ev));
        assertTrue("its settings are kept", ev.good());
    }

    @Test
    public void anOldGameThatSeldomDrawsLeftFromItsOwnMenu() {
        desktop(31);
        game(640, 480, 5);
        AgvnSessionTrack.onPress();
        assertFalse(AgvnSessionTrack.started());
        AgvnGameEnd.ended(0);
        AgvnEvidence ev = ended(20);
        assertNull(found(ev));
        assertTrue("nor is a fix on trial put back for it", AgvnRepairEnd.cleanExit(ev));
        assertEquals("Game tự tắt sau 20 giây mà app không nhận ra lỗi nào: cửa sổ game 640×480 vẽ 5 lần, 0 khung hình"
                + " đưa ra (Vulkan, OpenGL), mã thoát 0, người chơi bấm 1 lần", AgvnOwnWindow.closedSoon(20, AgvnGameEnd.told()));
    }

    @Test
    public void theSameWithAnErrorCode() {
        desktop(31);
        game(640, 480, 5);
        AgvnGameEnd.ended(3);
        AgvnEvidence ev = ended(20);
        assertEquals("no-start", found(ev));
        ev.seconds = 300; // it was played, whatever code it leaves with
        assertNull(found(ev));
        assertTrue("a game that seldom draws keeps its good settings too", ev.good());
    }

    @Test
    public void aSmallStartWindowThePlayerClosedIsNoFailedStart() {
        // an old Unity game's resolution window, a visual novel's launcher: "Quit" pressed in it
        desktop(31);
        game(400, 480, 6);
        AgvnSessionTrack.onPress();
        AgvnGameEnd.ended(0);
        AgvnEvidence ev = ended(12);
        ev.calmMs = 6_000;
        assertFalse(ev.bigWindowSeen);
        assertNull(found(ev));
        assertFalse("nor is a fix on trial put back for it", AgvnRepairEnd.endedTooSoon(ev, false));
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"Something new\"");
        assertEquals("a message box says why the game does not open", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
        ev.lines.clear();
        ev.calmMs = Long.MAX_VALUE;
        assertEquals("nobody pressed anything", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
        ev.calmMs = 6_000;
        ev.exitClean = false; // "Play!" pressed, and the game did not come up
        assertEquals("no-start", found(ev));
        ev.exitClean = true;
        ev.windowSeen = false;
        assertEquals("it had nothing to press", "no-start", found(ev));
        assertTrue(AgvnRepairEnd.endedTooSoon(ev, true));
    }

    @Test
    public void aGameMayBeCalledStartExe() {
        assertTrue("told as never opened after hours of play", AgvnOwnWindow.game("Start.exe"));
        assertTrue(AgvnOwnWindow.game("start.exe\0start.exe\0"));
        assertTrue(AgvnOwnWindow.game("GameStart.exe"));
        assertTrue(AgvnOwnWindow.game("Game.exe"));
        assertFalse(AgvnOwnWindow.game("explorer.exe\0explorer.exe\0"));
        assertFalse(AgvnOwnWindow.game("winhandler.exe"));
        assertFalse(AgvnOwnWindow.game(AgvnRawMouse.EXE));
    }

    @Test
    public void withDisplayXEveryApplicationWindowCountsAsBefore() throws IOException {
        for (int i = 0; i < 31; i++) AgvnOwnWindow.drew(true, true, 1280, 720, 1280, 720, null);
        assertTrue("its frames do not pass through the app", AgvnSessionTrack.started());
        String source = read("src/main/java/com/winlator/cmod/agvn/AgvnOwnWindow.java");
        assertTrue(source.contains("drew(x.isDisplayX() ? application : own(w), application,"));
        String screen = read("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        assertTrue(screen.contains("AgvnOwnWindow.drew(window, xServer, agvnStartup);"));
        assertFalse(screen.contains("AgvnSessionTrack.onWindowUpdate("));
        assertTrue(read("src/main/java/com/winlator/cmod/agvn/AgvnDoctor.java").contains("ev.windowSeen = AgvnOwnWindow.seen();"));
    }

    @Test
    public void aSmallWindowIsTheGameOnceItKeepsDrawing() {
        desktop(31);
        game(320, 240, 50); // an error box, a launcher, or a small game that has not drawn much yet
        assertFalse(AgvnSessionTrack.bigWindowSeen());
        AgvnSessionTrack.noteEnd(START + 20_000);
        assertEquals("its few updates are no frames", -1, AgvnSessionTrack.frozenSecondsAtEnd());
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = evidence(20);
        assertNull("a launcher the player left", found(ev));
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"Something new\"");
        assertEquals("only an error box for 20 s", "no-start", found(ev));
        ev.frozenCpu = 0.9;
        assertNull("a thread of it still worked", found(ev));
        game(320, 240, 100);
        assertTrue(AgvnSessionTrack.started());
    }

    @Test
    public void aGameThatShowedNothingIsJudgedFromWinesStart() {
        desktop(31);
        AgvnSessionTrack.noteEnd(START + 40_000);
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = evidence(40);
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.shownS = AgvnSessionTrack.shownSecondsAtEnd();
        ev.frozenCpu = 0.02;
        assertEquals(40, ev.frozenS);
        assertEquals(0, ev.shownS);
        assertEquals("its threads wait, and nothing it drew waits for the player", "froze-waiting", found(ev));
        ev.filesOpened = 2_000;
        assertEquals("it needed more time", "froze-loading", found(ev));
        ev.filesOpened = -1;
        ev.lines.add("0024:trace:msgbox:MSGBOX_OnInit L\"File not found.\"");
        assertEquals("the program that opens the game says why", "file-not-found", found(ev));
        ev.lines.clear();
        ev.playerQuit = false;
        ev.endedByGame = ev.exitKnown = true;
        assertEquals("it closed by itself: it did not freeze", "no-start", found(ev));
    }

    @Test
    public void theGapBeforeTheFirstFrameCountsFromWinesStart() {
        // The Agnietta without the loading window: 57 s of nothing but Wine's desktop, its first frames, and the end
        desktop(31);
        AgvnSessionTrack.onPress();
        for (int i = 0; i < 19; i++) AgvnSessionTrack.onFrame(START + 57_000 + i * 50);
        AgvnSessionTrack.noteEnd(START + 59_000);
        AgvnEvidence ev = ended(59);
        ev.stretchS = AgvnSessionTrack.lastStretchSecondsAtEnd();
        ev.stretchPresses = AgvnSessionTrack.pressesInLastStretch();
        assertEquals(2, ev.stretchS);
        assertTrue(ev.closedOnStart());
        AgvnSessionTrack.start(START); // up within 10 s: nothing says it failed as it came up
        desktop(31);
        for (int i = 0; i < 30; i++) AgvnSessionTrack.onFrame(START + 4_000 + i * 100);
        AgvnSessionTrack.noteEnd(START + 8_000);
        assertEquals(-1, AgvnSessionTrack.lastStretchSecondsAtEnd());
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
