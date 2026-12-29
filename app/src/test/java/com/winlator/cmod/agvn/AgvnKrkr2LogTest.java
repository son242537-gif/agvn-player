/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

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

/** A KiriKiri game on "Chạy nhẹ" that stops: which box of the engine's is an error, and the engine's log. */
public class AgvnKrkr2LogTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final String[] OK = {"OK"};

    @Test
    public void anErrorThatEndsTheGameIsToldFromTheOtherBoxes() {
        assertTrue(AgvnKrkr2Log.isError("0.1.149 Error", OK, "0.1.149"));
        assertTrue(AgvnKrkr2Log.isError("0.1.149 The Game's Title", OK, "0.1.149"));
        assertFalse(AgvnKrkr2Log.isError("0.1.149", new String[] {"Yes", "No"}, "0.1.149")); // a patch that failed: it goes on
        assertFalse(AgvnKrkr2Log.isError("The Game's Title", OK, "0.1.149")); // the game speaks
        assertFalse(AgvnKrkr2Log.isError(" x", OK, null));
        assertFalse(AgvnKrkr2Log.isError(null, OK, "0.1.149"));
    }

    private File log(String place, String text) throws Exception {
        File f = new File(tmp.getRoot(), place + AgvnKrkr2Log.NAME);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), ("\uFEFF" + text).getBytes(StandardCharsets.UTF_16LE));
        return f;
    }

    @Test
    public void theEnginesLogIsReadableText() throws Exception {
        assertNull(AgvnKrkr2Log.file(tmp.getRoot()));
        File old = log("", "old");
        assertTrue(old.setLastModified(1_000_000_000_000L));
        File log = log("savedata/", "スクリプトで例外\r\nline 12");
        assertEquals(log, AgvnKrkr2Log.file(tmp.getRoot())); // the newest
        assertEquals("スクリプトで例外\r\nline 12", AgvnKrkr2Log.text(log));
        File out = new File(tmp.getRoot(), "out");
        AgvnKrkr2Log.copy(tmp.getRoot(), out, log.lastModified() + 60_000); // of a run before this one
        assertFalse(out.exists());
        AgvnKrkr2Log.copy(tmp.getRoot(), out, 0);
        String copy = new String(Files.readAllBytes(new File(out, AgvnKrkr2Log.COPY).toPath()), StandardCharsets.UTF_8);
        assertTrue(copy.startsWith("スクリプトで例外"));
    }

    @Test
    public void aLongLogKeepsItsEnd() throws Exception {
        StringBuilder s = new StringBuilder();
        while (s.length() < AgvnKrkr2Log.MAX_BYTES) s.append("行です\n");
        String text = AgvnKrkr2Log.text(log("", s + "終わり"));
        assertEquals(AgvnKrkr2Log.MAX_BYTES / 2, text.length());
        assertTrue(text.endsWith("行です\n終わり"));
    }
}
