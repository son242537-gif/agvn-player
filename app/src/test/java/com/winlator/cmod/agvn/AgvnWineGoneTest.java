/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

public class AgvnWineGoneTest {
    private static Map<String, String> processes(String... pidAndName) {
        Map<String, String> all = new LinkedHashMap<>();
        for (int i = 0; i < pidAndName.length; i += 2) all.put(pidAndName[i], pidAndName[i + 1]);
        return all;
    }

    @Test
    public void aProcessThatWentIsNamed() {
        Map<String, String> before = processes("10", "wineserver", "11", "services.exe", "12", "winedevice.exe", "13", "game.exe");
        assertNull("nothing went", AgvnWineGone.describe(before, before, 5));
        assertNull("the first look", AgvnWineGone.describe(processes(), before, 5));
        assertNull("one more came", AgvnWineGone.describe(processes("13", "game.exe"), before, 5));
        String gone = AgvnWineGone.describe(before, processes("10", "wineserver", "11", "services.exe", "13", "game.exe"), 5);
        assertTrue(gone, gone.contains("winedevice.exe (12); trước đó 4 tiến trình, còn 3; trong 5 giây"));
        assertTrue("it does not end by itself", gone.contains("có thể Android đã tắt nó"));
        assertFalse(gone, gone.contains("ngoài app"));
        gone = AgvnWineGone.describe(before, processes("10", "wineserver"), 5);
        assertFalse("the game itself is gone: Wine closes", gone.contains("Android"));
    }

    @Test
    public void aGamesOwnProgramMayEndByItself() {
        String gone = AgvnWineGone.describe(processes("20", "launcher.exe", "21", "game.exe"), processes("21", "game.exe"), 300);
        assertTrue(gone, gone.contains("launcher.exe (20)"));
        assertFalse(gone, gone.contains("Android"));
        assertTrue("the polls stop while the player is away", gone.contains("(người chơi ở ngoài app)"));
    }

    @Test
    public void namesComeFromTheCommandLine() {
        assertEquals("winedevice.exe", AgvnWineGone.name("C:\\windows\\system32\\winedevice.exe\0"));
        assertEquals("my game.exe", AgvnWineGone.name("D:\\Games\\My Game.exe\0-windowed\0"));
        assertEquals("wineserver", AgvnWineGone.name("/data/user/0/app/files/imagefs/opt/wine/bin/wineserver\0"));
        assertEquals("?", AgvnWineGone.name(""));
        assertTrue(AgvnWineGone.own("wineserver") && AgvnWineGone.own("explorer.exe"));
        assertFalse(AgvnWineGone.own("game.exe"));
    }
}
