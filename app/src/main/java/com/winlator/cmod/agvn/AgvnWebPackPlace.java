/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;

/**
 * Where the unpacked pages of a web game ({@link AgvnWebPack}) lie, and what stays in the game's own folder: its loose
 * files and its saves, which Windows and "Chạy nhẹ" then share, and which outlast pages that are unpacked again. Pure
 * Java (JVM-testable).
 */
final class AgvnWebPackPlace {
    private AgvnWebPackPlace() {}

    /** Where they are unpacked before the folder gets its name. */
    static File work(File gameDir) {
        return AgvnArchiveNames.partialFolder(gameDir, AgvnWebPack.FOLDER);
    }

    /**
     * What {@code pages}, a folder in {@link AgvnWebPack#FOLDER}, is in the game's own folder; null for any other. An exe of Enigma
     * reads the files packed in it and those beside it as one tree (music left loose, an MV game's www/save).
     */
    static File beside(File pages) {
        for (File dir = pages; dir != null; dir = dir.getParentFile()) {
            if (!dir.getName().equals(AgvnWebPack.FOLDER) || dir.getParentFile() == null) continue;
            String in = pages.getPath().substring(dir.getPath().length());
            return in.isEmpty() ? dir.getParentFile() : new File(dir.getParentFile(), in.substring(1));
        }
        return null;
    }

    /** The folder the page in {@code pages} has its save folder in: where the game has it on Windows. */
    static File savesIn(File pages) {
        File own = beside(pages);
        return own != null ? own : pages;
    }

    /** The pages in {@code made} become the game's, in place of older ones, which come back when these are none. */
    static File settle(File gameDir, File made, File exe) throws AgvnUnpackException {
        File dir = new File(gameDir, AgvnWebPack.FOLDER), aside = work(gameDir); // made: "agvn-web (2)" while there are older ones
        boolean older = !made.equals(dir) && dir.isDirectory();
        boolean placed = made.equals(dir) || (!older || dir.renameTo(aside)) && made.renameTo(dir);
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(gameDir);
        File index = placed ? AgvnHtmlGame.indexFor(gameDir, engine) : null;
        if (index == null) { // no game after all: it would only take room
            AgvnUnpackFiles.delete(placed ? dir : made);
            if (older) aside.renameTo(dir);
            throw new AgvnUnpackException(Reason.DAMAGED);
        }
        AgvnWebPackMark.note(gameDir, exe);
        // saves that came packed: the first ones of a game that has none
        File pages = index.getParentFile(), packed = new File(pages, AgvnHtmlSaves.FOLDER), saves = new File(savesIn(pages), AgvnHtmlSaves.FOLDER);
        if (engine == GameExeResolver.Engine.RPGMAKER_MV && packed.isDirectory() && !saves.exists()) {
            saves.getParentFile().mkdirs();
            packed.renameTo(saves);
        }
        if (older) AgvnUnpackFiles.delete(aside);
        return dir;
    }
}
