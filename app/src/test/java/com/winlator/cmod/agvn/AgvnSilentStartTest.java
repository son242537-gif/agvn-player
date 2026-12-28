/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** A Wine that wrote nothing (OPPO CPH2699, 0.1.135, 14/12/2026): the log names its processes and where they wait. */
public class AgvnSilentStartTest {
    /** LD_PRELOAD with "Tra tệp nhanh" in it, and without. */
    private static final String WITH = "/lib/libfakeinput.so:/lib/" + AgvnFastDir.LIB, WITHOUT = "/lib/libfakeinput.so";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @After
    public void forget() {
        AgvnSilentStart.reset();
    }

    @Test
    public void aWineThatSaysNothingForHalfAMinuteHangs() throws Exception {
        AgvnSilentStart.starts(WITH, esync("1"), proton());
        assertEquals("the look at 30 seconds", 15, looks(100, true));
        assertEquals("told once", 0, looks(100, true));
    }

    @Test
    public void aLineAtTheLastMomentSettlesIt() throws Exception {
        AgvnSilentStart.starts(WITH, esync("1"), proton());
        assertEquals(0, looks(14, true));
        assertFalse(AgvnSilentStart.hangs(AgvnStartupProgress.TICK_MS, true, true));
        assertEquals("a game that loads for minutes after it", 0, looks(400, true));
    }

    @Test
    public void timeStoppedOrWithThePlayerAwayIsNotWinesSilence() throws Exception {
        AgvnSilentStart.starts(WITH, esync("1"), proton());
        assertEquals(0, looks(10, true));
        assertEquals(0, looks(500, false));
        assertEquals("it goes on where it was", 5, looks(100, true));
    }

    @Test
    public void aSilentWineThatMayBeWellIsLeftAlone() throws Exception {
        String proton = proton();
        AgvnSilentStart.starts(WITHOUT, esync("1"), proton); // a start without the library: there is no other way
        assertEquals(0, looks(100, true));
        for (EnvVars env : new EnvVars[]{esync("0"), new EnvVars(), null}) { // no esync: the server writes no such line
            AgvnSilentStart.starts(WITH, env, proton);
            assertEquals(0, looks(100, true));
        }
        AgvnSilentStart.starts(WITH, esync("1"), wine("other", "a server that knows no esync"));
        assertEquals(0, looks(100, true));
        AgvnSilentStart.starts(WITH, esync("1"), new File(tmp.getRoot(), "none").getPath());
        assertEquals(0, looks(100, true));
        AgvnSilentStart.starts(WITH, esync("1"), proton);
        AgvnSilentStart.reset(); // the next game's session begins
        assertEquals(0, looks(100, true));
    }

    /** Told of Wine's start once LD_PRELOAD has the library; looked at by the start watch; no end for the doctor. */
    @Test
    public void theAppAsksAtTheRightPlaces() throws Exception {
        String launcher = source("xenvironment/components/GuestProgramLauncherComponent.java");
        int library = launcher.indexOf("AgvnFastDir.preload("), told = launcher.indexOf(
                "AgvnSilentStart.starts(ld_preload, this.envVars, imageFs.getWinePath());");
        assertTrue(library > 0 && told > library && told < launcher.indexOf("ProcessHelper.exec("));
        assertTrue(source("agvn/AgvnStartupProgress.java").contains("AgvnSilentStart.startsAgain("));
        assertTrue(source("agvn/AgvnDoctor.java").contains("if (s == null || AgvnSilentStart.again()) return;"));
    }

    /** The start watch's looks, none of which finds a sign of life: the one, from 1, at which Wine hangs; 0 for none. */
    private static int looks(int count, boolean runs) {
        for (int i = 1; i <= count; i++) if (AgvnSilentStart.hangs(AgvnStartupProgress.TICK_MS, runs, false)) return i;
        return 0;
    }

    private static EnvVars esync(String value) {
        EnvVars env = new EnvVars();
        env.put("WINEESYNC", value);
        return env;
    }

    /** A Wine as Proton 9 and 10 are: their server holds the line it writes as it starts. */
    private String proton() throws Exception {
        return wine("proton", "\u0000server/esync.c\u0000esync: up and running.\n\u0000");
    }

    private String wine(String name, String server) throws Exception {
        File wine = tmp.newFolder(name), bin = new File(wine, "bin");
        assertTrue(bin.mkdir());
        Files.write(new File(bin, "wineserver").toPath(), server.getBytes(StandardCharsets.US_ASCII));
        return wine.getPath();
    }

    private static String source(String path) throws Exception {
        File f = new File("src/main/java/com/winlator/cmod/" + path);
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void aProcessIsNamedWithItsStateAndWhereItWaits() {
        String stat = "1234 (wineserver) S 915 1234 915 0 -1 4194560 100 0 0 0 1 2";
        assertEquals("wineserver (1234) đang chờ (S), 3 luồng, chờ ở do_epoll_wait, syscall 22",
                AgvnSilentStart.describe("1234", stat, "do_epoll_wait\n", "22 0x5 0x7ff 0x40\n", 3));
        // a name with spaces and brackets, a stopped process, files the phone does not let the app read
        assertEquals("My (game).exe (77) bị dừng (T)",
                AgvnSilentStart.describe("77", "77 (My (game).exe) T 1 1", "0", "", 0));
        assertEquals("? (5) trạng thái ?", AgvnSilentStart.describe("5", "", "", "", 0));
        assertEquals("wine (9) đang chạy (R), syscall running",
                AgvnSilentStart.describe("9", "9 (wine) R 1", "", "running", 0));
    }

    @Test
    public void toldAtHalfAMinuteAndAtAMinute() {
        assertFalse(AgvnSilentStart.due(14_000, 0));
        assertTrue(AgvnSilentStart.due(15_000, 0));
        assertFalse(AgvnSilentStart.due(30_000, 1));
        assertTrue(AgvnSilentStart.due(60_000, 1));
    }

    @Test
    public void theLineSaysWhenThereIsNoProcessAtAll() {
        String none = AgvnSilentStart.line(15, Collections.emptyList());
        assertTrue(none, none.endsWith("Không có tiến trình Wine nào đang chạy."));
        String two = AgvnSilentStart.line(60, Arrays.asList("wine (1) đang chờ (S)", "wineserver (2) bị dừng (T)"));
        assertTrue(two, two.contains("sau hơn 60 giây"));
        assertTrue(two, two.endsWith("wine (1) đang chờ (S); wineserver (2) bị dừng (T)"));
    }

    /** Only a Wine with no line at all is looked at, from the watch that keeps Wine's last lines. */
    @Test
    public void checkedFromTheSlowWatchWithWinesLineCount() throws Exception {
        File f = new File("src/main/java/com/winlator/cmod/agvn/AgvnSessionLog.java");
        String log = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        assertTrue(log.contains("AgvnSilentStart.check(nowMs, AgvnWineTail.get().seen());"));
        assertTrue(log.contains("AgvnSilentStart.reset();"));
        AgvnWineTail tail = new AgvnWineTailProbe().tail();
        assertEquals(0, tail.seen());
        tail.call("esync: up and running.");
        tail.call("esync: up and running.");
        assertEquals("a repeated line counts too", 2, tail.seen());
        tail.reset();
        assertEquals(0, tail.seen());
    }

    /** The one tail of the app, emptied before and after. */
    private static final class AgvnWineTailProbe {
        AgvnWineTail tail() {
            AgvnWineTail t = AgvnWineTail.get();
            t.reset();
            return t;
        }
    }
}
