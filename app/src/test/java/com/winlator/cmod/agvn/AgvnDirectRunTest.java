/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.FileUtils;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** "Chạy / Mở" in the file manager: what the app calls the program, and when there is nothing to ask once it ended. */
public class AgvnDirectRunTest {
    private static final String PREFIX = "/home/xuser/.wine";
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theProgramIsCalledByTheNameOfItsFile() throws Exception {
        File cache = tmp.newFolder("cache"), setup = new File("/storage/emulated/0/Download/DirectX setup.msi");
        File card = AgvnDirectRun.card(cache, setup, 3, PREFIX);
        assertEquals("a game is called by the name of its card", "DirectX setup.msi", FileUtils.getBasename(card.getPath()));
        List<String> lines = Files.readAllLines(card.toPath(), StandardCharsets.UTF_8);
        assertTrue(lines.toString(), lines.contains("Exec=env WINEPREFIX=\"" + PREFIX + "\" wine \"" + setup.getAbsolutePath() + "\""));
        assertTrue(lines.toString(), lines.contains("container_id:3"));
        assertTrue("touch clicks where it touches", lines.indexOf("simTouchScreen=1") > lines.indexOf("[Extra Data]"));
        assertTrue("whole, as the library reads it", AgvnLibraryFile.whole(card.getName(), AgvnLibraryFile.read(card)));

        File next = AgvnDirectRun.card(cache, new File("/storage/emulated/0/Download/Game.exe"), 3, PREFIX);
        assertEquals("Game.exe.desktop", next.getName());
        assertTrue(next.isFile());
        assertFalse("only the last one is kept", card.exists());
    }

    @Test
    public void aNameTooLongForACardIsCut() throws Exception {
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 100; i++) name.append(AgvnUnpackFixtures.name("体", "xxx"));
        File card = AgvnDirectRun.card(tmp.newFolder("cache"), new File("/Download/" + name + ".exe"), 1, PREFIX);
        assertTrue(card.isFile());
        int bytes = card.getName().getBytes(StandardCharsets.UTF_8).length;
        assertTrue("the storage takes 255 bytes: " + bytes, bytes <= 255 && bytes > 250);
        assertTrue("the program keeps its own", AgvnLibraryFile.read(card).contains(name + ".exe\"\n"));
    }

    /** A program that closed by itself with code 0 and never showed a window: a silent .msi. */
    private static AgvnEvidence silent() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = ev.exitKnown = ev.exitClean = true;
        ev.seconds = 9;
        return ev;
    }

    @Test
    public void nothingIsAskedOnceAProgramDidItsWork() {
        File card = new File(new File("cache", AgvnDirectRun.DIR), "setup.msi.desktop");
        assertTrue("by itself it reads as a game that never started", silent().noStart());
        assertTrue(AgvnDirectRun.done(card, silent()));
        assertFalse("a game of the library is asked about, as before", AgvnDirectRun.done(new File("Desktop/Hoa.desktop"), silent()));
        AgvnEvidence failed = silent(), left = silent(), killed = silent();
        failed.exitClean = false;
        assertFalse("it ended with an error", AgvnDirectRun.done(card, failed));
        left.playerQuit = true;
        assertFalse("the player gave up on it", AgvnDirectRun.done(card, left));
        killed.lowRamFreeMb = 90;
        killed.lowRamFloorMb = 200;
        assertFalse("the kernel ended it for want of RAM: code 0 too", AgvnDirectRun.done(card, killed));
        AgvnEvidence noPicture = silent();
        noPicture.lines.add("libGL error: " + AgvnOpenGlCheck.KGSL_FAILED);
        assertFalse("its OpenGL did not open the GPU: it starts again with Zink", AgvnDirectRun.done(card, noPicture));
    }
}
