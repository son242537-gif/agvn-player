/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.List;

/** A game that runs well and crashes each time it shuts down: nothing to ask the player, who was leaving. */
public class AgvnClosingTest {
    private static final String PLAYS = "info:  Game: Game.exe";
    private static final String[] CRASH = {
            "wine: Unhandled page fault on read access to 0000000000000000 at address 0000000140001234 (thread 0100), starting debugger...",
            "Unhandled exception: page fault on read access to 0x00000000 in 64-bit code (0x0000000140001234).",
            "=>0 0x0000000140001234 in game (+0x1234) (0x000000000011fd10)"};
    private static final String UNITY_CRASH = "Crash!!!\nSymInit: Symbol-SearchPath: '.;D:\\G1', symOptions: 534\n"
            + "========== END OF STACKTRACE ===========\n";
    private static AgvnProblemCatalog catalog;
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @BeforeClass
    public static void load() throws IOException {
        try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
    }

    @Before
    @After
    public void newGame() {
        AgvnWineTail.get().reset();
        AgvnSessionTrack.start(0);
    }

    private static void wine(String... lines) {
        for (String line : lines) AgvnWineTail.get().call(line);
    }

    /** The session's evidence as {@link AgvnDoctor#evidence} reads it: the game drew its window, the player left. */
    private static AgvnEvidence evidence(long seconds, String unity) {
        AgvnSessionTrack.exitStarted();
        AgvnEvidence ev = new AgvnEvidence();
        ev.lines.addAll(AgvnClosing.lines());
        String crashed = AgvnCrashScan.describe(AgvnClosing.crash());
        ev.crashed = crashed != null;
        if (crashed != null) ev.params.put("crash", crashed);
        AgvnUnityCrash.into(ev, unity);
        ev.started = ev.bigWindowSeen = true;
        ev.endedByGame = AgvnSessionTrack.endedByGame();
        ev.playerQuit = AgvnSessionTrack.playerQuit();
        ev.seconds = seconds;
        return ev;
    }

    private static void ranWell(AgvnEvidence ev) {
        assertNull("nothing to ask", catalog.find(ev));
        assertTrue("its settings are kept as good ones", ev.good());
        assertFalse("a fix on trial stays", AgvnRepairEnd.endedTooSoon(ev, false));
    }

    private static String asked(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding found = catalog.find(ev);
        return found == null ? null : found.id();
    }

    @Test
    public void aCrashAfterTheGameWasAskedToCloseIsNotAsked() {
        for (long seconds : new long[]{1200, 40}) {
            newGame();
            wine(PLAYS);
            AgvnClosing.begin(null);
            wine(CRASH);
            ranWell(evidence(seconds, null));
        }
        newGame();
        AgvnClosing.begin(null);
        AgvnUnrealBox.onWindowName("The UE4-Game Game has crashed and will close"); // Unreal's own box
        ranWell(evidence(1200, null));
    }

    @Test
    public void oneThatHadBegunIsWithAllItsReport() {
        wine(PLAYS, CRASH[0]);
        AgvnClosing.begin(null);
        wine(CRASH[1], CRASH[2]);
        AgvnEvidence ev = evidence(1200, null);
        assertEquals("crash", asked(ev));
        assertEquals("page fault đọc 0x00000000 trong game+0x1234", ev.params.get("crash"));
        newGame();
        AgvnUnrealBox.onWindowName("The UE4-Game Game has crashed and will close");
        AgvnClosing.begin(null);
        assertEquals("ue-crash-box", asked(evidence(1200, null)));
        newGame();
        wine(CRASH);
        assertEquals("a new game, not asked to close", "crash", asked(evidence(1200, null)));
    }

    @Test
    public void unitysLogIsReadAsFarAsItWentThen() throws IOException {
        List<File> logs = Collections.singletonList(tmp.newFile("Player.log"));
        append(logs, "Initialize engine version: 6000.0.30f1 (62b05ba0686a)\n");
        AgvnClosing.begin(null);
        AgvnClosing.noteLogs(logs);
        append(logs, UNITY_CRASH);
        assertNotNull("there it is", AgvnUnityCrashFiles.inLogs(logs, 0));
        String unity = AgvnUnityCrashFiles.inLogs(logs, 0, AgvnClosing.logs());
        assertNull(unity);
        ranWell(evidence(1200, unity));

        newGame();
        AgvnClosing.noteLogs(logs); // the player leaves a game that had crashed
        append(logs, "A crash has been intercepted by the crash handler.\n");
        assertEquals("Unity báo crash", AgvnUnityCrashFiles.inLogs(logs, 0, AgvnClosing.logs()));
        newGame();
        assertTrue("forgotten with the game", AgvnClosing.logs().isEmpty());
    }

    /** The wait is not the game's: neither its frames nor Wine, gone before the app ends it, change who left when. */
    @Test
    public void theGamesEndIsWhenItWasAsked() {
        AgvnClosing.begin(null);
        long end = AgvnSessionTrack.endMs();
        assertTrue(end > 0);
        AgvnSessionTrack.wineEnded();
        AgvnSessionTrack.exitStarted();
        assertTrue(AgvnSessionTrack.playerQuit() && !AgvnSessionTrack.endedByGame());
        assertEquals(end, AgvnSessionTrack.endMs());
    }

    @Test
    public void theWaitForTheGameToCloseIsNotTheGamesTime() {
        // the player left 7 s into a start, no window yet; the app gave the game its 5 s to close, and 12 s without a
        // window read as a game that does not open
        AgvnSessionTrack.start(1_000);
        assertEquals("it plays", 7, AgvnSessionTrack.seconds(8_500));
        AgvnSessionTrack.noteEnd(8_500); // the player's exit
        AgvnEvidence ev = new AgvnEvidence();
        ev.playerQuit = true;
        ev.seconds = AgvnSessionTrack.seconds(13_500);
        assertEquals(7, ev.seconds);
        assertNull("nothing to ask", asked(ev));
        ev.seconds = AgvnEvidence.QUIT_AFTER_S;
        assertEquals("no-start", asked(ev));
    }

    @Test
    public void theExitNotesItAndTheDoctorReadsIt() throws IOException {
        assertTrue(source("AgvnGracefulExit").replaceAll("\\s+", " ").contains(
                "AgvnClosing.begin(activity.agvnShortcut()); game.originClient.sendEvent(new DeleteWindow(game));"));
        String doctor = source("AgvnDoctor");
        String afterGame = doctor.substring(doctor.indexOf("static void afterGame("), doctor.indexOf("static void afterKill("));
        assertTrue(afterGame.contains("evidence(s, screen, AgvnClosing.lines(), AgvnClosing.crash(),"));
        assertTrue(afterGame.contains("AgvnUnityCrashFiles.inLogs(AgvnEngineLogs.of(s), AgvnSessionTrack.startMs(), AgvnClosing.logs())"));
        String watch = source("AgvnUnityCrashWatch");
        assertTrue("no bar over a game that is closing", watch.substring(watch.indexOf("void found("))
                .contains("if (AgvnSessionTrack.playerQuit()) return;"));
    }

    private static void append(List<File> logs, String text) throws IOException {
        Files.write(logs.get(0).toPath(), text.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()),
                StandardCharsets.UTF_8);
    }
}
