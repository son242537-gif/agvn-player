/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The key that opens the cheat table of a game AGVN's team gave one ("Mở cheat (F1)"), found from what the team puts in
 * the game's folder, so that any other game, which may use F1 for something else, gets no such button. Their guide
 * ("HUONG DAN CHEAT - AGVN.txt", "HUONG-DAN.txt", beside the exe or the page) names the key: F1, or another one where
 * the game itself uses F1. A copy without such a guide still has the cheat's own file: a Unity game's says its key, for
 * the others F1 is the team's rule. Reads the storage: not on the UI thread. Pure Java.
 */
final class AgvnCheatKey {
    static final String USUAL = "F1";
    /** Where the cheat's file is: beside the exe, or in the scripts of a web, Ren'Py, KiriKiri or Artemis game. */
    private static final String[] FOLDERS = {"", "js/plugins", "www/js/plugins", "agvn", "game", "game/agvn", "system"};
    private static final int ANY_CASE = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final String NAME = "(F(?:1[0-2]|[1-9])|Insert)\\b";
    /** The guide's words: "hoặc phím F1", "Nhấn F2 hoặc bấm CHEAT". */
    private static final Pattern KEY = Pattern.compile("(?:phím|nhấn|bấm)\\s+" + NAME, ANY_CASE);
    /** Other words for it: a key after the cheat on its line, "nút CHEAT (hoặc F10)", or before it in a sentence. */
    private static final Pattern NEAR = Pattern.compile("(?:cheat.*?|(?=[^.]*cheat))\\b" + NAME, ANY_CASE);
    /** Where a line goes on with the one before: "kéo để dời chỗ), hoặc bấm F1", "• Hoặc bấm phím F2". */
    private static final Pattern WRAP = Pattern.compile("\\s*\\n\\s*(?=(?:[•*-]\\s*)?[Hh]oặc|\\p{Ll})");
    /** What a Unity cheat writes on its table: "F2 bật/tắt", "F9 mở / đóng bảng". */
    private static final Pattern TABLE = Pattern.compile(NAME + " (?:bật|mở) ?/ ?(?:tắt|đóng)");

    private AgvnCheatKey() {}

    /** "F1" to "F12" or "INSERT", null for a game without the team's cheat; either folder may be null or gone. */
    static String find(File gameDir, File exeDir) {
        String key = guided(gameDir);
        if (key == null) key = guided(exeDir);
        if (key == null) key = ofCheat(gameDir);
        return key != null ? key : ofCheat(exeDir);
    }

    private static String guided(File dir) {
        for (String name : names(dir)) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".txt") || !isCheat(lower) && !lower.contains("huong")) continue;
            String key = keyIn(FileUtils.readString(new File(dir, name)));
            if (key != null) return key;
        }
        return null;
    }

    /** The key the guide's line about CHEAT names, or null (other lines name other keys: "F11: toàn màn hình"). */
    static String keyIn(String guide) {
        String[] lines = WRAP.matcher(Normalizer.normalize(guide, Normalizer.Form.NFC)).replaceAll(" ").split("\n");
        for (String line : lines) {
            Matcher key = KEY.matcher(line);
            if (line.contains("CHEAT") && key.find()) return key.group(1).toUpperCase(Locale.ROOT);
        }
        for (String line : lines) {
            Matcher key = NEAR.matcher(line);
            if (key.find()) return key.group(1).toUpperCase(Locale.ROOT);
        }
        return null;
    }

    /** The key by the cheat's own file, or null where there is none. */
    private static String ofCheat(File dir) {
        if (dir == null) return null;
        for (String name : names(dir)) { // a Unity game's: <game>_Data/Managed
            byte[] dll = name.endsWith("_Data") ? FileUtils.read(new File(dir, name + "/Managed/AGVN.dll")) : null;
            if (dll == null) continue;
            for (int at = 0; at < Math.min(2, dll.length); at++) { // a text in it may start at an odd byte
                Matcher key = TABLE.matcher(new String(dll, at, dll.length - at, StandardCharsets.UTF_16LE));
                if (key.find()) return key.group(1).toUpperCase(Locale.ROOT);
            }
            return USUAL;
        }
        for (String folder : FOLDERS)
            for (String name : names(folder.isEmpty() ? dir : new File(dir, folder))) {
                String lower = name.toLowerCase(Locale.ROOT);
                if (isCheat(lower) && !lower.endsWith(".log")) return USUAL; // not what it wrote
            }
        return null;
    }

    private static boolean isCheat(String lowerName) {
        return lowerName.contains("agvn") && lowerName.contains("cheat");
    }

    private static String[] names(File dir) {
        String[] names = dir != null ? dir.list() : null;
        return names != null ? names : new String[0];
    }
}
