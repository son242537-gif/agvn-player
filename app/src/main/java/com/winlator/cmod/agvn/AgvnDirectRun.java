/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * "Chạy / Mở" in the file manager: a program started without an entry in the library, from a card written for this one
 * start. The app calls a game by its card's name (the question of "Tự sửa lỗi", the folder of its logs, the loading
 * screen), so the card has the name of the program's file; every program was "temp_run" (POCO, 29/12/2026). Pure Java
 * (JVM-testable).
 */
public final class AgvnDirectRun {
    /** The folder of these cards in the app's cache: it holds the last one, which a fix and "start again" still need. */
    static final String DIR = "agvn-run";
    private static final String CARD = ".desktop";
    /** The longest file name the phone's storage takes, in bytes. */
    private static final int MAX_NAME = 255;

    private AgvnDirectRun() {}

    /** Writes the card that starts {@code program} in environment {@code containerId}. */
    public static File card(File cacheDir, File program, int containerId, String winePrefix) throws IOException {
        File dir = new File(cacheDir, DIR);
        File[] before = dir.listFiles((d, name) -> name.endsWith(CARD));
        if (before != null) for (File old : before) old.delete();
        dir.mkdirs();
        String name = program.getName();
        while ((name + CARD).getBytes(StandardCharsets.UTF_8).length > MAX_NAME)
            name = name.substring(0, name.offsetByCodePoints(name.length(), -1));
        File card = new File(dir, name + CARD);
        String text = "[Desktop Entry]\nName=" + program.getName() + "\nExec=env WINEPREFIX=\"" + winePrefix + "\" wine \""
                + program.getAbsolutePath() + "\"\nType=Application\ncontainer_id:" + containerId + "\n\n[Extra Data]\n"
                + "simTouchScreen=1\n"; // touch = mouse click at the touched spot by default (see docs/agvn/device-findings.md)
        if (!AgvnLibraryFile.write(card, text)) throw new IOException("cannot write " + card);
        return card;
    }

    /**
     * True when there is nothing to ask about: a program started this way ended by itself with exit code 0. An installer
     * or a tool did its work, often without a window (a silent .msi), and was told as "Game tắt ngay sau khi mở", with
     * fixes for games. Not one the kernel ended for want of RAM, which shows code 0 too ({@link AgvnEvidence#lowRam}),
     * nor one whose OpenGL did not open the GPU: the doctor learns that and starts it again at once, with Zink.
     */
    static boolean done(File card, AgvnEvidence ev) {
        File dir = card.getParentFile();
        return dir != null && dir.getName().equals(DIR) && ev.endedByGame && !ev.playerQuit && ev.exitClean && !ev.lowRam()
                && !AgvnOpenGlCheck.freedrenoFailed(ev.lines);
    }
}
