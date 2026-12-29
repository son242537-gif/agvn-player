/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** A web game whose page Android took is loaded again once, with smaller pictures; the second time it stops for good. */
public class AgvnHtmlReloadTest {
    private final Map<String, String> game = new HashMap<>();

    @Test
    public void onceForATapOnChoi() {
        assertTrue(AgvnHtmlReload.loads(false, game::get));
        assertFalse("again: stop, or it goes on for ever", AgvnHtmlReload.loads(true, game::get));
    }

    @Test
    public void notWhenThePlayerTurnedItOffForTheGame() {
        game.put(AgvnAutoStart.EXTRA, "0");
        assertFalse(AgvnHtmlReload.loads(false, game::get));
    }

    @Test
    public void theScreenMadeAnewKnowsItAndCapsThePictures() throws IOException {
        String screen = read("src/main/java/com/winlator/cmod/agvn/AgvnHtmlActivity.java");
        assertTrue(screen.contains("boolean again = AgvnHtmlReload.begins(this,"));
        assertTrue(screen.contains("if (compatJs != null && again) compatJs = \"window.__agvnTextureCap = \" + AgvnHtmlReload.CAP"));
        assertTrue("html-compat.js reads it", read("src/main/assets/agvn/html-compat.js").contains("window.__agvnTextureCap"));
        String gone = screen.substring(screen.indexOf("public boolean onRenderProcessGone"));
        assertTrue("told to the library only once the game is given up", gone.indexOf("reload.gone(detail.didCrash(), () -> {")
                < gone.indexOf("AgvnLightSession.pageCrashed("));
        assertTrue("a page lost behind another app is loaded when the player is back",
                screen.contains("super.onResume();\n        reload.resumed();"));
    }

    @Test
    public void otherAppsFirstWindowsLast() throws IOException {
        AgvnDoctorTest.load();
        assertEquals(Arrays.asList(AgvnStartHang.FIX, "send-logs", "run-windows"),
                AgvnDoctorTest.catalog.byId("light-page-crash").fixes);
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
