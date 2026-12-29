/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** A sent log's code can be read again: support asks for it the day after, and AGVN deletes a log by it. */
public class AgvnLogCodesTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theLastCodesAreKeptNewestFirst() throws Exception {
        File file = new File(tmp.getRoot(), "agvn/log-codes.properties");
        Date at = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse("2026-12-29 14:05");
        assertEquals("nothing was sent yet", "", AgvnLogCodes.recent(file));
        AgvnLogCodes.keep(file, "", at, "Toeha");
        assertEquals("a relay that gives no code", "", AgvnLogCodes.recent(file));
        AgvnLogCodes.keep(file, "K7M2QX", at, "Quỷ Cốc Bát Hoang");
        assertEquals("K7M2QX · 2026-12-29 14:05 · Quỷ Cốc Bát Hoang", AgvnLogCodes.recent(file));
        for (int i = 1; i <= AgvnLogCodes.KEPT; i++) AgvnLogCodes.keep(file, "CODE" + i, at, "Toeha");
        String[] lines = AgvnLogCodes.recent(file).split("\n");
        assertEquals(AgvnLogCodes.KEPT, lines.length);
        for (int i = 0; i < lines.length; i++)
            assertEquals("CODE" + (AgvnLogCodes.KEPT - i) + " · 2026-12-29 14:05 · Toeha", lines[i]);
    }

    /** Big Picture is made anew when the phone turns: the log had arrived, and the send ended without a word. */
    @Test
    public void theCodeIsKeptWhateverBecameOfTheScreen() throws Exception {
        String send = source("AgvnLogSend");
        int kept = send.indexOf("if (status == SENT) AgvnLogCodes.keep(a, code[0], gameName);");
        assertTrue(kept > send.indexOf("int status = post("));
        assertTrue(kept < send.indexOf("a.isDestroyed()", send.indexOf("int status = post(")));
    }

    /** The box with a new code says "Gửi nhật ký" shows it again: a game's first box, the set-up screen's only one. */
    @Test
    public void sendLogsShowsThemAgain() throws Exception {
        String shown = ".getString(R.string.agvn_nc_log_codes, sent)", send = source("AgvnLogSend");
        assertTrue(source("AgvnLogShare").contains(shown));
        int asked = send.indexOf("if (problem.isEmpty()) new Thread(");
        assertTrue(asked > send.indexOf("private static void confirm(") && send.indexOf(shown) > asked);
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()),
                StandardCharsets.UTF_8);
    }
}
