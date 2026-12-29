/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Properties;

/** "Tự sửa lỗi" asks whether a reported problem is gone while the game draws, not while it loads with nothing shown. */
public class AgvnRepairAskTest {
    @Test
    public void waitsWhileTheGameShowsNothing() {
        assertFalse("drawing: asked", AgvnRepairAsk.waitsForFrames(0));
        assertFalse(AgvnRepairAsk.waitsForFrames(AgvnRepairAsk.STILL_MS - 1));
        assertTrue("logo drawn, then the first scene loads", AgvnRepairAsk.waitsForFrames(30_000));
        assertTrue("Immoral Bathhouse, 17/10/2026: about 2.5 min with nothing shown", AgvnRepairAsk.waitsForFrames(150_000));
        assertFalse("3 min with nothing: frozen, asked", AgvnRepairAsk.waitsForFrames(AgvnRepairAsk.FROZEN_MS));
    }

    @Test
    public void leftWithoutAnAnswerIsAskedOnceAtTheLibrary() {
        Properties state = new Properties();
        assertFalse("no fix on trial", AgvnRepairAsk.leftOpen(true, state, "1"));
        AgvnRepair.begin(state, "report-black", Collections.emptyMap());
        AgvnRepair.trying(state, new AgvnFixes.Fix("present-sync", "Bật Đồng bộ khung hình", "1"));
        String ran = String.valueOf(System.currentTimeMillis() + 60_000);
        assertTrue("the bar asked, the player left", AgvnRepairAsk.leftOpen(true, state, ran));
        assertFalse("\"Hỏi lần sau\", or the bar had not come yet", AgvnRepairAsk.leftOpen(false, state, ran));
        assertFalse("\"Vẫn còn lỗi\" put it on in this run: not tried yet", AgvnRepairAsk.leftOpen(true, state, "1"));
        state.setProperty(AgvnRepair.ASKED, "1");
        assertFalse("not after every session", AgvnRepairAsk.leftOpen(true, state, ran));
        AgvnRepair.trying(state, new AgvnFixes.Fix("dxvk-other", "Đổi DXVK sang bản 1.10.3", "1.10.3"));
        assertTrue("the next fix is asked about too", AgvnRepairAsk.leftOpen(true, state, ran));
        state.setProperty(AgvnRepair.ASKED, "1");
        AgvnRepair.stopTrying(state);
        assertFalse(state.containsKey(AgvnRepair.ASKED));
    }

    @Test
    public void theLibraryAsksWhatTheBarAsked() throws Exception {
        String doctor = source("AgvnDoctor"), dialog = source("AgvnDoctorDialog");
        int back = doctor.indexOf("AgvnRepairEnd.afterGame(ctx, s, ev, now)) return;"), none = doctor.indexOf("if (f == null) {");
        int leave = doctor.indexOf("if (timed && !again) AgvnRepairAsk.leave(ctx, s, state);");
        assertTrue("after a fix that ended the game went back, and when the game left no problem", back > 0 && back < none && none < leave);
        assertTrue("the same words, not the doctor's own box",
                dialog.contains("f.params.containsKey(AgvnRepairAsk.OPEN)) AgvnRepairDialog.onTrial(a, s);"));
        Properties p = new Properties();
        p.setProperty("container", "3");
        p.setProperty("shortcut", "/c3/Desktop/Toeha.desktop");
        p.setProperty(AgvnDoctorStore.PARAM + AgvnRepairAsk.OPEN, "1");
        assertTrue("not when the game starts again at once: the bar asks then",
                AgvnDoctorStore.dropped(new AgvnDoctorStore.Entry(p), 3, "/c3/Desktop/Toeha.desktop"));
    }

    private static String source(String name) throws java.io.IOException {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")),
                StandardCharsets.UTF_8);
    }

    @Test
    public void timeSinceTheLastFrame() {
        AgvnSessionTrack.start(1_000);
        assertEquals("no frame yet", Long.MAX_VALUE, AgvnSessionTrack.msSinceFrame(2_000));
        AgvnSessionTrack.onFrame(5_000);
        assertEquals(3_000, AgvnSessionTrack.msSinceFrame(8_000));
        assertEquals(0, AgvnSessionTrack.msSinceFrame(4_000));
    }
}
