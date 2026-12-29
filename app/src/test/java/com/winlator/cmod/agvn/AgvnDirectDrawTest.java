/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

public class AgvnDirectDrawTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String folder, String... fileAndImport) throws Exception {
        File dir = tmp.newFolder(folder);
        for (int i = 0; i < fileAndImport.length; i += 2)
            Files.write(new File(dir, fileAndImport[i]).toPath(), AgvnVkd3dTest.pe(fileAndImport[i + 1]));
        return new File(dir, fileAndImport[0]);
    }

    @Test
    public void onlyAGameThatDrawsWithDirectDraw() throws Exception {
        assertTrue(AgvnDirectDraw.drawsWithIt(game("a", "Game.exe", "DDRAW.dll")));
        assertTrue("from its engine", AgvnDirectDraw.drawsWithIt(game("b", "Game.exe", "KERNEL32.dll", "engine.dll", "ddraw.dll")));
        assertFalse(AgvnDirectDraw.drawsWithIt(game("c", "Game.exe", "KERNEL32.dll")));
        assertFalse("it only asks DirectDraw for the video memory",
                AgvnDirectDraw.drawsWithIt(game("d", "Game.exe", "ddraw.dll", "render.dll", "d3d9.dll")));
        assertFalse("it brings a wrapper of its own",
                AgvnDirectDraw.drawsWithIt(game("e", "Game.exe", "ddraw.dll", "ddraw.dll", "KERNEL32.dll")));
        assertFalse(AgvnDirectDraw.drawsWithIt(new File(tmp.getRoot(), "none.exe")));
    }

    @Test
    public void bothPartsAreInTheAppAndReplaceOnlyWines() {
        for (String wrapper : Arrays.asList("cnc-ddraw", "d7vk"))
            assertTrue(new File("src/main/assets/ddrawrapper/" + wrapper + ".tzst").isFile());
        assertTrue(AgvnDirectDraw.wines("version=2.3.1,ddrawrapper=none"));
        assertTrue("a game added before there was a choice", AgvnDirectDraw.wines("version=2.3.1"));
        assertFalse("the player's choice stays", AgvnDirectDraw.wines("version=2.3.1,ddrawrapper=dd7to9"));
        assertEquals("version=2.3.1,ddrawrapper=cnc-ddraw",
                AgvnDirectDraw.apply("version=2.3.1,ddrawrapper=none", "cnc-ddraw"));
    }

    @Test
    public void theyAreOfferedForWhatThePlayerSees() throws Exception {
        AgvnDoctorTest.load();
        for (String id : Arrays.asList("report-black", "report-artifacts", "report-flicker"))
            assertTrue(id, AgvnDoctorTest.catalog.byId(id).fixes.containsAll(Arrays.asList(AgvnDirectDraw.CNC, AgvnDirectDraw.D7VK)));
    }
}
