/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The files of a library card on the Windows desktop of its environment: "&lt;name&gt;.desktop", and beside it the .lnk
 * and .bat of a game that a Windows installer put there. The card has its file's name, and a .lnk alone is made a card
 * again the next time the library is read (ContainerManager.loadShortcuts), so the three go together. Pure Java.
 */
final class AgvnCardFiles {
    private static final String CARD = ".desktop", LINK = ".lnk";

    private AgvnCardFiles() {}

    /**
     * The names the cards on {@code desktops} have, in lower case: the shared storage, where a game's pictures and save
     * copies are kept by its name, does not tell "Game" from "game".
     */
    static Set<String> names(List<File> desktops) {
        Set<String> names = new HashSet<>();
        for (File desktop : desktops) for (String name : names(desktop)) names.add(name.toLowerCase(Locale.ROOT));
        return names;
    }

    /** The names of the cards on one desktop, as they are written. */
    static Set<String> names(File desktop) {
        Set<String> names = new HashSet<>();
        String[] files = desktop.list();
        if (files != null) for (String file : files) {
            if (file.endsWith(CARD) || file.endsWith(LINK)) names.add(file.substring(0, file.lastIndexOf('.')));
        }
        return names;
    }

    /** What a copy of {@code name} is called: "name (2)", or the first number after that no card has. */
    static String copyName(String name, Set<String> taken) {
        String base = name.replaceFirst(" \\(\\d{1,2}\\)$", "");
        int n = 2;
        while (taken.contains((base + " (" + n + ")").toLowerCase(Locale.ROOT))) n++;
        return base + " (" + n + ")";
    }

    /** The card in {@code lines} as one called {@code name} in environment {@code id}, without the settings {@code left}. */
    static String text(List<String> lines, String name, int id, Set<String> left) {
        StringBuilder text = new StringBuilder();
        boolean settings = false;
        for (String line : lines) {
            if (line.startsWith("[")) settings = line.contains("[Extra Data]");
            else if (!settings && line.startsWith("Name=")) line = "Name=" + name;
            else if (line.startsWith("container_id:")) line = "container_id:" + id;
            else if (settings && left.contains(line.substring(0, Math.max(0, line.indexOf('='))))) continue;
            text.append(line).append('\n');
        }
        return text.toString();
    }

    /** Writes the card {@code from} as {@code to}, named after its file ({@link #text}); false, and no file, on a full phone. */
    static boolean write(File from, File to, int id, Set<String> left) {
        String text = text(AgvnLibraryFile.lines(from), FileUtils.getBasename(to.getPath()), id, left);
        if (!text.isEmpty() && AgvnLibraryFile.write(to, text)) return true;
        to.delete();
        return false;
    }

    /**
     * Gives {@code card} the name {@code name}, which no card on its desktop has, and its .lnk and .bat with it: the
     * card's new file, or null, and all as it was, when it cannot be written.
     */
    static File rename(File card, String name, int id, Set<String> left) {
        File to = new File(card.getParentFile(), name + CARD);
        if (to.exists() || !write(card, to, id, left)) return null;
        if (!card.delete()) {
            to.delete();
            return null;
        }
        String base = card.getPath().substring(0, card.getPath().length() - CARD.length());
        for (String ending : new String[]{LINK, ".bat"}) {
            File beside = new File(base + ending);
            if (beside.isFile()) beside.renameTo(new File(card.getParentFile(), name + ending));
        }
        return to;
    }

    static File rename(File card, String name, int id) {
        return rename(card, name, id, Collections.emptySet());
    }

    /** True when a card on {@code desktops} has the id {@code uuid}: copies made before they got their own share it. */
    static boolean hasId(List<File> desktops, String uuid) {
        for (File desktop : desktops) {
            File[] cards = desktop.listFiles((dir, name) -> name.endsWith(CARD));
            if (cards != null) for (File card : cards) if (AgvnLibraryFile.lines(card).contains("uuid=" + uuid)) return true;
        }
        return false;
    }
}
