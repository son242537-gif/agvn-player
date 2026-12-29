/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;
import java.io.IOException;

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

    /** Where the pages of before are while the new ones take their name. */
    private static File older(File gameDir) {
        return AgvnArchiveNames.partialFolder(gameDir, AgvnWebPack.FOLDER + "-cu");
    }

    /**
     * All pages are in {@link #work}, and get their name next. They are marked first: an app ended here leaves whole pages,
     * which {@link #mend} knows. Older ones make way once the new are on the storage for good.
     */
    static void ready(File gameDir, File exe) throws AgvnUnpackException {
        File made = work(gameDir), dir = new File(gameDir, AgvnWebPack.FOLDER);
        AgvnWebPackMark.note(made, gameDir, exe);
        if (!dir.isDirectory()) return;
        try {
            AgvnUnpackSpent.sync(made);
        } catch (IOException e) {
            throw new AgvnUnpackException(Reason.CANNOT_WRITE, made.getPath(), 0, e);
        }
        if (!dir.renameTo(older(gameDir))) throw new AgvnUnpackException(Reason.CANNOT_WRITE, dir.getPath());
    }

    /** The game has no pages, as the app was ended, or failed, while they changed: the new ones if they are whole, else those of before. */
    static void mend(File gameDir) {
        File dir = new File(gameDir, AgvnWebPack.FOLDER), made = work(gameDir);
        if (!dir.exists()) (AgvnWebPackMark.on(made) ? made : older(gameDir)).renameTo(dir);
    }

    /** The pages of before go, when the game has its new ones. Slow: off the main thread. */
    static void clear(File gameDir) {
        File older = older(gameDir), work = work(gameDir);
        if (!older.isDirectory() || AgvnWebPack.folder(gameDir) == null) return;
        AgvnWebPackMark.remove(older); // half of them, left by an app ended here, are no pages to come back
        AgvnUnpackFiles.delete(older.renameTo(work) ? work : older);
    }

    /** The folder the page in {@code pages} has its save folder in: where the game has it on Windows. */
    static File savesIn(File pages) {
        File own = beside(pages);
        return own != null ? own : pages;
    }

    /** The pages just unpacked to {@code made} are the game's, and older ones go; an error when they are none ({@link #mend} then). */
    static File settle(File gameDir, File made) throws AgvnUnpackException {
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(gameDir);
        File index = made.equals(AgvnWebPack.folder(gameDir)) ? AgvnHtmlGame.indexFor(gameDir, engine) : null;
        if (index == null) { // no game after all: it would only take room
            AgvnUnpackFiles.delete(made);
            throw new AgvnUnpackException(Reason.DAMAGED);
        }
        if (engine == GameExeResolver.Engine.RPGMAKER_MV) {
            File pages = index.getParentFile(), older = older(gameDir);
            // the player's, when the version of before had its pages, and so its saves, in www and this one has not, or the other way round
            if (older.isDirectory()) first(new File(new File(older, "www").isDirectory() ? new File(gameDir, "www") : gameDir, AgvnHtmlSaves.FOLDER), pages);
            first(new File(pages, AgvnHtmlSaves.FOLDER), pages); // else those that came packed
        }
        clear(gameDir);
        return made;
    }

    /** {@code saves} are the first ones of a game that has none where its {@code pages} look for them. */
    private static void first(File saves, File pages) {
        File to = AgvnHtmlSaves.folder(pages);
        if (!saves.isDirectory() || to.exists()) return;
        to.getParentFile().mkdirs();
        saves.renameTo(to);
    }
}
