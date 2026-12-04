/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.Locale;

/**
 * "Chạy nhẹ" for KiriKiri visual novels (KiriKiri 2, KiriKiri Z, KAG): the game runs on AGVN's build of the
 * Kirikiroid2 engine (scripts/agvn/kirikiri, docs/agvn/kirikiri.md) instead of Wine. The engine reads the game's
 * archives where they are.
 * <p>It runs only what it can read. Whether it can is found on the phone, from the game's own files
 * ({@link AgvnXp3Lock#check}): an archive locked with the game's key, or one whose index is not KiriKiri's own, leaves
 * the game on Windows as before. Pure Java (JVM-testable).
 */
public final class AgvnKrkr2Game {
    /** What a KiriKiri game starts from: this archive beside the exe, or startup.tjs in this folder. */
    static final String ARCHIVE = "data.xp3", FOLDER = "data";

    private AgvnKrkr2Game() {}

    /**
     * What the engine is started with: data.xp3 (under any letter case), else the data folder that holds
     * startup.tjs; null when the folder is not a KiriKiri game laid out the usual way.
     */
    static File startup(File gameDir) {
        File[] children = gameDir != null ? gameDir.listFiles() : null;
        if (children == null) return null;
        File folder = null;
        for (File c : children) {
            if (c.isFile() && c.getName().equalsIgnoreCase(ARCHIVE)) return c;
            if (c.isDirectory() && c.getName().equalsIgnoreCase(FOLDER) && child(c, AgvnXp3Lock.STARTUP) != null) {
                folder = c;
            }
        }
        return folder;
    }

    private static File child(File dir, String name) {
        File[] children = dir.listFiles();
        if (children == null) return null;
        for (File c : children) if (c.isFile() && c.getName().equalsIgnoreCase(name)) return c;
        return null;
    }

    /**
     * True when the engine can read the game: it has something to start from, the archive it starts from holds
     * startup.tjs as it is, and no archive of the folder is locked or strange. An archive with no small file to
     * check (movies alone) does not stop the game.
     */
    public static boolean canRun(File gameDir) {
        File startup = startup(gameDir);
        if (startup == null) return false;
        if (startup.isFile() && !(AgvnXp3Lock.check(startup) == AgvnXp3Lock.State.PLAIN && AgvnXp3Lock.holdsStartup(startup))) {
            return false;
        }
        File[] children = gameDir.listFiles();
        if (children == null) return false;
        for (File c : children) {
            if (!c.isFile() || c.equals(startup) || !c.getName().toLowerCase(Locale.ROOT).endsWith(".xp3")) continue;
            AgvnXp3Lock.State state = AgvnXp3Lock.check(c);
            if (state == AgvnXp3Lock.State.LOCKED || state == AgvnXp3Lock.State.STRANGE) return false;
        }
        return true;
    }

    /**
     * True when {@code content} begins like a script KiriKiri reads: UTF-16 or UTF-8 text with its mark, KiriKiri's own
     * packed text (FE FE 00/01/02, which the engine unpacks itself), or text of a Japanese, Chinese or Western code
     * page. Scrambled content shows as control bytes within its first bytes.
     */
    static boolean looksLikeScript(byte[] content) {
        if (content == null || content.length == 0) return false;
        int a = content[0] & 0xFF, b = content.length > 1 ? content[1] & 0xFF : -1;
        int c = content.length > 2 ? content[2] & 0xFF : -1;
        if (a == 0xFF && b == 0xFE) return true;
        if (a == 0xFE && b == 0xFE && c >= 0 && c <= 2) return true;
        if (a == 0xEF && b == 0xBB && c == 0xBF) return true;
        for (int i = 0; i < Math.min(256, content.length); i++) {
            int x = content[i] & 0xFF;
            if (x < 0x20 && x != '\t' && x != '\n' && x != '\r' && x != 0x1A) return false;
        }
        return true;
    }

    /**
     * Pure: the engine's name for the texts of its own menus ("vi_vn", "ja_jp", "zh_cn", "zh_tw", else "en_us":
     * the files of assets/agvn/krkr2/locale) that goes with the language the app shows.
     */
    static String localeName(Locale shown) {
        String lang = shown == null ? "" : shown.getLanguage();
        if (lang.equals("vi")) return "vi_vn";
        if (lang.equals("ja")) return "ja_jp";
        if (!lang.equals("zh")) return "en_us";
        String country = shown.getCountry();
        boolean traditional = "Hant".equals(shown.getScript()) || country.equals("TW") || country.equals("HK")
                || country.equals("MO");
        return traditional ? "zh_tw" : "zh_cn";
    }
}
