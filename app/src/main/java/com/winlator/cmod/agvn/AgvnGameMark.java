/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Whether another folder holds the very game of a card, asked before the card is pointed at it ({@link AgvnMovedGame}):
 * another game would go on with this one's saves. The program does not tell alone, for every RPG Maker game has the same
 * "Game.exe": the file with the game's own data counts too. The sizes of both are noted when the game is added and at each
 * start, while it is where its card says. Pure Java but {@link #note} and {@link #noted}.
 */
final class AgvnGameMark {
    enum Match {
        /** The same program and the same data: the folder was moved, renamed or copied. */
        SAME,
        /** It cannot be told: the game was never noted, or only one of the two is the same (a new version, another game). */
        UNSURE,
        /** Neither is the same. */
        OTHER
    }

    private static final String PREFS = "agvn_game_marks";
    /** The files in which the engines keep what is one game's own. */
    private static final Pattern DATA = Pattern.compile("(?i)rpg_rt\\.ldb|system\\.(json|r[xv]data2?)|nscript\\.dat"
            + "|(commonevent|database)\\.dat|catalog\\.json|globalgamemanagers|data\\.unity3d"
            + "|.+\\.(rgssad|rgss2a|rgss3a|wolf|xp3|nsa|dts|rpa|rpyc|pck|assets|asar|nw|win|ks|swf)");

    private AgvnGameMark() {}

    /**
     * The game in {@code dir} that starts with {@code exe} (a path below it): the size of its program, "|", the name and
     * the size of its largest file of data. What is not there is left out.
     */
    static String of(File dir, String exe) {
        File program = new File(dir, exe), data = data(dir);
        return (program.isFile() ? String.valueOf(program.length()) : "") + "|"
                + (data != null ? data.getName().toLowerCase(Locale.ROOT) + ":" + data.length() : "");
    }

    /**
     * {@code was}: what was noted of the card's game, "" for nothing; {@code now}: what a folder has by the same
     * {@code exe} ({@link #of}); {@code light}: the game runs on "Chạy nhẹ", which needs no program.
     */
    static Match compare(String was, String now, String exe, boolean light) {
        if (was.length() < 2) return Match.UNSURE; // not noted, or nothing the app knows is in its folder
        int cut = was.indexOf('|');
        boolean program = cut > 0 && now.startsWith(was.substring(0, cut + 1));
        boolean data = cut + 1 < was.length() && now.endsWith(was.substring(cut));
        if (data) return program || light ? Match.SAME : Match.UNSURE;
        if (!program) return Match.OTHER;
        // no file of data in either: the program tells, unless many games have one of that name
        String name = exe.substring(exe.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        boolean common = AgvnProfileCatalog.GENERIC.contains(name) || AgvnFileGame.unnamed(name);
        return was.equals(now) && !common ? Match.SAME : Match.UNSURE;
    }

    /** In the folder, those in it, and those in its www and Data, where RPG Maker MV and Wolf RPG keep theirs. */
    private static File data(File dir) {
        List<File> places = new ArrayList<>();
        places.add(dir);
        for (File sub : list(dir)) {
            if (!sub.isDirectory()) continue;
            places.add(sub);
            if (sub.getName().matches("(?i)www|data")) for (File below : list(sub)) if (below.isDirectory()) places.add(below);
        }
        File largest = null;
        for (File place : places) for (File f : list(place)) {
            if (!DATA.matcher(f.getName()).matches() || !f.isFile()) continue;
            long more = largest == null ? 1 : f.length() - largest.length();
            // of two of one size the first by name: a copied folder may list its files in another order
            if (more > 0 || more == 0 && f.getName().compareToIgnoreCase(largest.getName()) < 0) largest = f;
        }
        return largest;
    }

    private static File[] list(File dir) {
        File[] files = dir.listFiles();
        return files != null ? files : new File[0];
    }

    /** Notes the game of {@code s} as it is now; off the main thread, while it is where its card says. */
    static void note(Context ctx, Shortcut s) {
        try {
            File dir = AgvnImportTwin.folderOf(s);
            String mark = dir != null ? of(dir, AgvnMovedGame.program(s)) : "";
            if (mark.length() > 1 && !mark.equals(noted(ctx, s))) prefs(ctx).edit().putString(key(s), mark).apply();
        } catch (RuntimeException e) {
            Log.w("AGVN", "game not noted: " + s.file, e);
        }
    }

    /** What was noted of the game of {@code s}; "" for one the app has not started since it notes them. */
    static String noted(Context ctx, Shortcut s) {
        return prefs(ctx).getString(key(s), "");
    }

    private static String key(Shortcut s) {
        return AgvnGameVersions.exeOf(s).getPath();
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
