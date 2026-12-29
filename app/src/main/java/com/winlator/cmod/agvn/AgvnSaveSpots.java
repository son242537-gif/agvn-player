/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Where a game of an engine the app does not know keeps its saves, once the player has said so ({@link AgvnSaveFind}): what
 * the game wrote while it was played, or a folder picked by hand. Such a game "had no saves" for good. Each is one text,
 * kept on the card: a path as in an exported zip, "game/data/save" or "profile/Documents/Toeha", of a whole folder; or with
 * the names of the files, "game/*save#.dat", # for any number, where they lie beside files of the game. Pure Java.
 */
final class AgvnSaveSpots {
    /** The card's extra, the texts with | between them, which is in no name Windows allows. */
    static final String EXTRA = "agvnSavePlaces";
    private static final String GAME = "game", USER = "profile";
    /** Folders of the Windows user folder that all games share. */
    private static final List<String> SHARED = Arrays.asList("Documents/My Games", "Saved Games", "AppData/Roaming",
            "AppData/LocalLow", "AppData/Local", "AppData", "Documents");
    private static final Pattern SAVE_FOLDER = Pattern.compile("(?i)(?:.*[^a-z])?(?:my|user|game)?sav(?:e|es|ed|ing)?"
            + "(?:[^a-z].*|data.*|games?.*|files?.*)?|user_?data|.*(?:セーブ|存档|存檔).*");
    /** What is no save whenever it is written. */
    private static final Pattern NOT_A_SAVE = Pattern.compile("(?i).*\\.(?:exe|dll|lnk|tmp)|agvn-profile\\.json|desktop\\.ini");
    /** In a folder of the game itself, whichever engine it has: its program, its scripts, its data. */
    private static final Pattern GAME_FILE = Pattern.compile("(?i).*\\.(?:exe|dll|rpa|rpyc?|xp3|wolf|pck|assets|rgss(?:ad|2a|3a))"
            + "|system\\.(?:json|rxdata|rvdata2?)|globalgamemanagers");
    /** So many kinds of files in one folder, or so many folders, are no saves: something was unpacked or cached there. */
    private static final int MOST_KINDS = 8, MOST = 12;
    /** Files looked at in one of the two folders at most. */
    private static final int LOOKED_AT = 50_000;
    /** No folder of saves is larger. */
    private static final long LARGEST = 200L << 20;

    private AgvnSaveSpots() {}

    static List<String> split(String extra) {
        List<String> out = new ArrayList<>();
        for (String spot : extra.split("\\|")) if (!spot.isEmpty()) out.add(spot);
        return out;
    }

    /** The places {@code extra} names; a text that names none inside the two folders is left out. */
    static List<AgvnSaveLocations.Location> places(String extra, File gameDir, File profile) {
        Map<String, List<String>> dirs = new LinkedHashMap<>();
        for (String spot : split(extra)) {
            int star = spot.indexOf('*');
            String dir = star < 0 ? spot : spot.substring(0, Math.max(0, star - 1));
            dirs.computeIfAbsent(dir, d -> new ArrayList<>()).add(star < 0 ? "" : spot.substring(star + 1));
        }
        List<AgvnSaveLocations.Location> out = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : dirs.entrySet()) {
            boolean whole = e.getValue().contains("");
            File dir = dir(e.getKey(), whole, gameDir, profile);
            if (dir != null) out.add(new AgvnSaveLocations.Location(dir, e.getKey(), whole ? null : pattern(e.getValue())));
        }
        return out;
    }

    private static File dir(String zipPath, boolean whole, File gameDir, File profile) {
        String top = zipPath.replaceFirst("/.*", ""), rel = zipPath.length() > top.length() ? zipPath.substring(top.length() + 1) : "";
        File root = top.equals(GAME) ? gameDir : top.equals(USER) ? profile : null;
        if (root == null || whole && (rel.isEmpty() || top.equals(USER) && SHARED.contains(rel))) return null;
        try {
            return rel.isEmpty() ? root : AgvnSaveTransfer.inside(root, rel) != null ? new File(root, rel) : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static Pattern pattern(List<String> names) {
        StringBuilder out = new StringBuilder("(?i)");
        for (String name : names) {
            if (out.length() > 4) out.append('|');
            String[] parts = name.split("#", -1);
            for (int i = 0; i < parts.length; i++) out.append(i > 0 ? "(?:#|\\d+)" : "").append(Pattern.quote(parts[i]));
        }
        return Pattern.compile(out.toString());
    }

    /**
     * {@code known} with those of {@code told}, which come first: the player knows. One within a folder that surely is the
     * game's is there already; one the app had only guessed by its name gives way. No file is in two places.
     */
    static void add(List<AgvnSaveLocations.Location> known, List<AgvnSaveLocations.Location> told) {
        List<AgvnSaveLocations.Location> first = new ArrayList<>();
        for (AgvnSaveLocations.Location t : told) {
            if (known.stream().anyMatch(k -> k.sure && (has(k, t) || k.dir.equals(t.dir) && t.files != null))) continue;
            known.removeIf(k -> has(t, k) || !k.sure && has(k, t));
            first.removeIf(f -> has(t, f));
            if (first.stream().noneMatch(f -> has(f, t))) first.add(t);
        }
        known.addAll(0, first);
    }

    private static boolean has(AgvnSaveLocations.Location folder, AgvnSaveLocations.Location other) {
        return folder.files == null && (other.dir.getPath() + File.separator).startsWith(folder.dir.getPath() + File.separator);
    }

    /**
     * What was written since {@code since} in the game's folder and in the Windows user folder and may be saves, the
     * likeliest first. {@code owners}: whose the files of the latter are.
     */
    static List<String> written(File gameDir, File profile, long since, AgvnSaveOwners owners) {
        Set<String> folders = new LinkedHashSet<>();
        Map<String, Set<String>> files = new LinkedHashMap<>(); // by their folder
        List<String> all = new ArrayList<>();
        if (gameDir != null) walk(gameDir, "", since, new int[1], all);
        for (String rel : all) {
            String save = saveFolder(rel);
            if (save != null) folders.add(GAME + "/" + save);
            else file(files, GAME, rel);
        }
        all.clear();
        walk(profile, "", since, new int[1], all);
        for (String rel : all) {
            if (!AgvnSaveBackups.mayBeSave(rel) || GameSaveManager.isIdentityPath(rel) || owners.whose(rel) < 0) continue;
            String own = ownFolder(rel);
            if (own != null) folders.add(USER + "/" + own);
            else file(files, USER, rel);
        }
        List<String> out = new ArrayList<>();
        for (String folder : folders) if (folders.stream().noneMatch(f -> folder.startsWith(f + "/"))) out.add(folder);
        for (Map.Entry<String, Set<String>> e : files.entrySet())
            if (e.getValue().size() <= MOST_KINDS) for (String name : e.getValue()) out.add(e.getKey() + "/*" + name);
        return out.size() > MOST ? new ArrayList<>(out.subList(0, MOST)) : out;
    }

    private static void walk(File dir, String rel, long since, int[] looked, List<String> out) {
        File[] inside = dir.listFiles();
        if (inside != null) for (File f : inside) {
            String name = f.getName();
            if (looked[0]++ > LOOKED_AT || Files.isSymbolicLink(f.toPath())) continue;
            if (f.isDirectory()) {
                if (!AgvnSaveNoise.folder(f)) walk(f, rel + name + "/", since, looked, out);
            } else if (f.lastModified() >= since && f.length() > 0 && !AgvnSaveNoise.file(name) && !NOT_A_SAVE.matcher(name).matches()
                    && !name.endsWith(AgvnSaveCopy.PART) && name.indexOf('*') < 0 && name.indexOf('|') < 0) {
                out.add(rel + name);
            }
        }
    }

    private static void file(Map<String, Set<String>> files, String top, String rel) {
        int slash = rel.lastIndexOf('/');
        files.computeIfAbsent(slash < 0 ? top : top + "/" + rel.substring(0, slash), d -> new LinkedHashSet<>())
                .add(rel.substring(slash + 1).replaceAll("\\d+", "#"));
    }

    /** The first folder of {@code rel}, in the game's own, that is called as one of saves; null without one. */
    private static String saveFolder(String rel) {
        for (int slash = rel.indexOf('/'), from = 0; slash >= 0; from = slash + 1, slash = rel.indexOf('/', from))
            if (SAVE_FOLDER.matcher(rel.substring(from, slash)).matches()) return rel.substring(0, slash);
        return null;
    }

    /** The folder of the game in the Windows user folder, "Documents/Toeha" or "AppData/Roaming/Studio/Toeha"; or null. */
    private static String ownFolder(String rel) {
        String shared = "";
        for (String s : SHARED) if (shared.isEmpty() && rel.startsWith(s + "/")) shared = s + "/";
        String[] parts = rel.substring(shared.length()).split("/");
        return parts.length == 1 ? null : shared + parts[0] + (parts.length > 2 ? "/" + parts[1] : "");
    }

    /** The text of the folder {@code dir}, picked by hand; null for one that is not within {@code gameDir} or {@code profile}. */
    static String spot(File dir, File gameDir, File profile) {
        for (File root : new File[]{gameDir, profile}) {
            String rel = root != null ? AgvnProfileSettings.relative(root, dir) : null;
            String spot = rel == null ? null : (root == gameDir ? GAME : USER) + "/" + rel;
            if (spot != null && spot.indexOf('|') < 0 && spot.indexOf('*') < 0 && dir(spot, true, gameDir, profile) != null) return spot;
        }
        return null;
    }

    /** False for a folder that is the game and not its saves: a file of the game is in it, or more than saves ever take. */
    static boolean mayBeSaves(File dir) {
        return size(dir) <= LARGEST;
    }

    private static long size(File dir) {
        long size = 0;
        File[] inside = dir.listFiles();
        if (inside != null) for (File f : inside) {
            if (Files.isSymbolicLink(f.toPath())) continue;
            if (!f.isDirectory() && GAME_FILE.matcher(f.getName()).matches()) return LARGEST + 1;
            size += f.isDirectory() ? size(f) : f.length();
            if (size > LARGEST) return size;
        }
        return size;
    }
}
