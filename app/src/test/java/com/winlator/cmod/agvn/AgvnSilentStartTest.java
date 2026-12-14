/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** A Wine that wrote nothing (OPPO CPH2699, 0.1.135, 14/12/2026): the log names its processes and where they wait. */
public class AgvnSilentStartTest {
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
