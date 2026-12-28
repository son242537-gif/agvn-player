/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The key that opens the cheat table of a game AGVN's team gave one ("Mở cheat (F1)"), found from what the team puts in
 * the game's folder, so that any other game, which may use F1 for something else, gets no such button. Their guide
 * ("HUONG DAN CHEAT - AGVN.txt", beside the exe or the page) names the key: F1, or another one where the game itself
 * uses F1. A copy without the guide still has the cheat's own file; F1 is the team's rule then. Reads the storage: not
 * on the UI thread. Pure Java.
 */
final class AgvnCheatKey {
    static final String USUAL = "F1";
    /** Where the cheat's file is: beside the exe, or in the scripts of a web, Ren'Py, KiriKiri or Artemis game. */
    private static final String[] FOLDERS = {"", "js/plugins", "www/js/plugins", "agvn", "game", "game/agvn", "system"};
    /** The guide's words: "hoặc phím F1", "Nhấn F2 hoặc bấm CHEAT". */
    private static final Pattern KEY = Pattern.compile("(?:phím|nhấn|bấm)\\s+(F(?:1[0-2]|[1-9]))(?!\\d)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private AgvnCheatKey() {}

    /** "F1" to "F12", or null for a game without the team's cheat; either folder may be null or gone. */
    static String find(File gameDir, File exeDir) {
        String key = guided(gameDir);
        if (key == null) key = guided(exeDir);
        return key != null ? key : hasCheat(gameDir) || hasCheat(exeDir) ? USUAL : null;
    }

    private static String guided(File dir) {
        for (String name : names(dir)) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (isCheat(lower) && lower.endsWith(".txt")) return keyIn(FileUtils.readString(new File(dir, name)));
        }
        return null;
    }

    /** The key the guide's line about CHEAT names (other lines name other keys: "F11: toàn màn hình"). */
    static String keyIn(String guide) {
        for (String line : Normalizer.normalize(guide, Normalizer.Form.NFC).split("\n")) {
            Matcher key = KEY.matcher(line);
            if (line.contains("CHEAT") && key.find()) return key.group(1).toUpperCase(Locale.ROOT);
        }
        return USUAL;
    }

    private static boolean hasCheat(File dir) {
        if (dir == null) return false;
        for (String folder : FOLDERS)
            for (String name : names(folder.isEmpty() ? dir : new File(dir, folder))) {
                String lower = name.toLowerCase(Locale.ROOT);
                if (isCheat(lower) && !lower.endsWith(".log") && !lower.endsWith(".txt")) return true; // not what it wrote
            }
        for (String name : names(dir)) // a Unity game's: <game>_Data/Managed
            if (name.endsWith("_Data") && new File(dir, name + "/Managed/AGVN.dll").isFile()) return true;
        return false;
    }

    private static boolean isCheat(String lowerName) {
        return lowerName.contains("agvn") && lowerName.contains("cheat");
    }

    private static String[] names(File dir) {
        String[] names = dir != null ? dir.list() : null;
        return names != null ? names : new String[0];
    }
}
