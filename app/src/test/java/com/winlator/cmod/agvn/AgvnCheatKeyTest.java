/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Mở cheat" is offered for the games AGVN's team gave a cheat, with the key their guide names, and for no others. */
public class AgvnCheatKeyTest {
    private static final String GUIDE = "HUONG DAN CHEAT - AGVN.txt";
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private void put(String path, String text) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void theGuideNamesTheKey() {
        assertEquals("F1", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên bên phải màn hình, hoặc phím F1.\r\n"));
        assertEquals("F3", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên bên phải màn hình, hoặc phím F3."));
        assertEquals("F2", AgvnCheatKey.keyIn("Nhấn F2 hoặc bấm CHEAT ở góc trên bên phải."));
        assertEquals("F2", AgvnCheatKey.keyIn("Bấm CHEAT ở góc trên bên phải hoặc nhấn F2. F1 mở trợ giúp của game."));
        assertEquals("F12", AgvnCheatKey.keyIn("Mở bảng CHEAT: nhấn f12"));
        assertEquals("a line about something else names another key", "F5",
                AgvnCheatKey.keyIn("Nhấn F11 hoặc Alt+Enter: toàn màn hình.\nMở CHEAT: phím F5\n"));
        assertEquals("no key named: the team's rule", "F1", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên.\nNhấn F11: toàn màn hình."));
    }

    @Test
    public void itIsFoundBesideTheGameOrTheExe() throws Exception {
        put("one/" + GUIDE, "Bấm nút CHEAT, hoặc phím F3.");
        assertEquals("F3", AgvnCheatKey.find(new File(tmp.getRoot(), "one"), null));
        put("two/Game/Binaries/Win64/" + GUIDE, "Bấm nút CHEAT, hoặc phím F2.");
        File two = new File(tmp.getRoot(), "two");
        assertEquals("F2", AgvnCheatKey.find(two, new File(two, "Game/Binaries/Win64")));
        assertEquals("F2", AgvnCheatKey.find(null, new File(two, "Game/Binaries/Win64")));
    }

    @Test
    public void withoutTheGuideTheCheatsFileSaysSo() throws Exception {
        String[] files = {"agvncheat.dll", "js/plugins/AGVN_Cheat.js", "www/js/plugins/AGVN_Cheat.js",
                "game/zz_agvn_cheat.rpyc", "agvn/agvn_cheat.js", "system/agvn_cheat.iet", "Name_Data/Managed/AGVN.dll"};
        for (int i = 0; i < files.length; i++) {
            put(i + "/" + files[i], "x");
            assertEquals(files[i], "F1", AgvnCheatKey.find(new File(tmp.getRoot(), String.valueOf(i)), null));
        }
    }

    @Test
    public void otherGamesHaveNone() throws Exception {
        put("game/Game.exe", "x");
        put("game/js/plugins/Cheat_Menu.js", "x"); // someone else's, with keys of its own
        put("game/Name_Data/Managed/Assembly-CSharp.dll", "x");
        put("game/agvn-profile.json", "{}");
        put("game/AGVN-cheat.log", "a cheat since taken out wrote it");
        File game = new File(tmp.getRoot(), "game");
        assertNull(AgvnCheatKey.find(game, game));
        assertNull(AgvnCheatKey.find(new File(tmp.getRoot(), "gone"), null));
        assertNull(AgvnCheatKey.find(null, null));
        assertTrue(game.isDirectory());
    }
}
