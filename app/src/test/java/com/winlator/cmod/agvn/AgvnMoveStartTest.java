/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A game that is to run on another Wine moves, saves and all, before its screen opens, however it is started. */
public class AgvnMoveStartTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File card(String extras) throws Exception {
        File card = tmp.newFile();
        Files.write(card.toPath(), ("[Desktop Entry]\nName=Game\nExec=env WINEPREFIX=\"/w\" wine D:\\\\Game\\\\Game.exe\n\n[Extra Data]\n"
                + extras).getBytes(StandardCharsets.UTF_8));
        return card;
    }

    @Test
    public void theCardTellsThatTheGameMovesFirst() throws Exception {
        assertTrue(AgvnGameMove.asked(card("uuid=a\nagvnMoveTo=3\n")));
        assertTrue("set to Windows by the player", AgvnGameMove.asked(card("agvnRunner=wine\nagvnMoveTo=3\n")));
        assertFalse(AgvnGameMove.asked(card("uuid=a\n")));
        assertFalse(AgvnGameMove.asked(card("agvnMoveTo=\n")));
        assertFalse("needs no Wine: it does not wait for the move", AgvnGameMove.asked(card("agvnRunner=renpy\nagvnMoveTo=3\n")));
        assertFalse("the card is gone", AgvnGameMove.asked(new File(tmp.getRoot(), "gone.desktop")));
    }

    @Test
    public void theGameScreenLetsTheMoveGoFirst() throws Exception {
        String screen = source("XServerDisplayActivity.java");
        int start = screen.indexOf("public void onCreate(Bundle savedInstanceState)");
        int move = screen.indexOf("AgvnMoveActivity.stop(this)", start), opens = screen.indexOf("setContentView(", start);
        assertTrue("the icon and Big Picture come here straight", start > 0 && move > start && move < opens);
        assertTrue("once a start", source("agvn/AgvnMoveActivity.java").contains(".putExtra(EXTRA_DONE, true)"));
    }

    @Test
    public void engineIniIsWrittenWhereTheGameRuns() throws Exception {
        assertTrue("not into the environment it leaves",
                source("agvn/PreLaunchCheck.java").contains("if (!AgvnGameMove.asked(shortcut)) applyUeConfig("));
        String move = source("agvn/AgvnGameMove.java");
        int gone = move.indexOf("now.putExtra(EXTRA_TO, null);"), ini = move.indexOf("PreLaunchCheck.applyUeConfig(ctx, now);");
        assertTrue(gone > 0 && ini > gone);
    }

    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
