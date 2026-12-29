/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Whose saves a folder in the Windows user folder holds: all games of a container share that folder, and GameSaveManager
 * looks for a game's part of it. A folder is the game's when its engine saves there (Unity, Unreal, Godot:
 * {@link AgvnSaveLocations#inProfile}) or when its whole name is that of the game or of its program
 * ({@link AgvnSaveNames}), unless another game of the library has the better claim. While there is none, one that is only
 * called much like the game will do ("GTA San Andreas User Files"). Two entries of one game, a new version beside the old
 * one, share theirs. Paths are relative to the Windows user folder ("AppData/Roaming/...").
 */
public final class AgvnSaveOwners {
    /** How sure a folder is a game's: a name like it, its program's name, its own, the place its engine saves in. */
    private static final int LIKE = 1, PROGRAM = 2, TITLE = 3, ENGINE = 4;

    /** A game of the library, as far as the folders of its saves go. */
    static final class Game {
        private final Set<String> titles, programs;
        private final File exe;
        final File dir;
        final String engine;
        private String place;

        Game(String title, File exe, File dir, String engine) {
            this.titles = AgvnSaveNames.of(title);
            if (dir != null) titles.addAll(AgvnSaveNames.of(dir.getName()));
            String program = exe.getName().substring(exe.getName().lastIndexOf('\\') + 1); // a Windows path, as it is
            this.programs = AgvnSaveNames.of(program.replaceFirst("\\.[^.]*$", ""));
            this.exe = exe;
            this.dir = dir;
            this.engine = engine;
        }

        /** False when its engine saves elsewhere than around {@code rel}: {@link #place} reads the game's files. */
        private boolean mayBeIn(String rel) {
            switch (engine) {
                case "UNITY": return rel.startsWith("AppData/LocalLow/");
                case "UNREAL": return rel.startsWith("AppData/Local/");
                case "GODOT": return rel.startsWith(AgvnGodotUserDir.ROAMING);
                default: return false;
            }
        }

        /** The folder its engine saves in, or "". */
        private String place() {
            if (place == null) {
                List<String> rels = AgvnSaveLocations.inProfile(exe, dir, engine, Collections.emptyList());
                place = rels.isEmpty() ? "" : rels.get(0);
            }
            return place;
        }

        /** How much {@code names}, of a folder, are like the game's ({@link AgvnSaveNames#related}). */
        private int like(Set<String> names) {
            return Math.max(AgvnSaveNames.related(names, titles), AgvnSaveNames.related(names, programs));
        }
    }

    private final Game game;
    private final List<Game> others;
    private final Map<String, Integer> known = new HashMap<>();

    AgvnSaveOwners(Game game, List<Game> others) {
        this.game = game;
        this.others = others;
    }

    /** {@code shortcut}'s game and the others of its container, as their files in the library say. Worker threads. */
    public static AgvnSaveOwners of(Shortcut shortcut) {
        List<Game> others = new ArrayList<>();
        File[] entries = shortcut.container.getDesktopDir().listFiles((dir, name) -> name.endsWith(".desktop"));
        if (entries != null) for (File entry : entries) if (!entry.equals(shortcut.file)) others.add(read(entry));
        File exe = AgvnGameVersions.exeOf(shortcut);
        Game game = new Game(shortcut.name, exe, dir(shortcut.getExtra(AgvnGameImporter.EXTRA_GAME_DIR), exe),
                shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        game.programs.addAll(AgvnSaveNames.of(shortcut.wmClass.replaceFirst("(?i)\\.exe$", "")));
        return new AgvnSaveOwners(game, others);
    }

    /** The game of a library entry's file. A Shortcut would load its icon and its cover too. */
    static Game read(File entry) {
        Map<String, String> extras = AgvnHtmlGame.readExtras(entry);
        File exe = AgvnHtmlGame.exeIn(entry);
        if (exe == null) exe = new File("");
        String engine = extras.getOrDefault(AgvnGameImporter.EXTRA_ENGINE, "");
        return new Game(entry.getName().replaceFirst("\\.desktop$", ""), exe,
                dir(extras.getOrDefault(AgvnGameImporter.EXTRA_GAME_DIR, ""), exe), engine);
    }

    private static File dir(String gameDir, File exe) {
        return !gameDir.isEmpty() ? new File(gameDir) : exe.isAbsolute() ? exe.getParentFile() : null;
    }

    /** How sure it is that the folder {@code rel} is the game's; 0 when it is not, or is rather another's. */
    public int claim(String rel) {
        if (inside(rel, game.place())) return ENGINE;
        Set<String> names = names(rel);
        int like = game.like(names);
        int claim = !Collections.disjoint(names, game.titles) ? TITLE
                : like == 0 || othersTitle(names) ? 0
                : !Collections.disjoint(names, game.programs) ? PROGRAM : like >= othersLike(names) ? LIKE : 0;
        return claim > 0 && othersPlace(rel) ? 0 : claim;
    }

    /** True when the library has no other game for that Windows user folder. */
    boolean alone() {
        return others.isEmpty();
    }

    /** True when another game is called so. */
    private boolean othersTitle(Set<String> names) {
        for (Game other : others) if (!Collections.disjoint(names, other.titles)) return true;
        return false;
    }

    /** How much {@code names} are like those of another game, of the one they are most like. */
    private int othersLike(Set<String> names) {
        int most = 0;
        for (Game other : others) most = Math.max(most, other.like(names));
        return most;
    }

    /** True when the engine of another game saves in the folder {@code rel}, or in one within it. */
    private boolean othersPlace(String rel) {
        for (Game other : others) {
            if (!other.mayBeIn(rel) || other.place().equalsIgnoreCase(game.place())) continue;
            if (inside(rel, other.place()) || inside(other.place(), rel)) return true;
        }
        return false;
    }

    /**
     * Whose save the file {@code rel} is, as a backup of the whole user folder holds those of all games: 1 the game's, -1
     * another's, 0 not known. A folder that surely is the game's decides, else the last one whose name tells something: a
     * game's is in its maker's.
     */
    int whose(String rel) {
        if (inside(rel, game.place())) return 1;
        for (Game other : others) if (other.mayBeIn(rel) && inside(rel, other.place())) return -1;
        String[] parts = rel.split("/");
        int top = 0; // as deep as the search looks: AppData/Roaming/<company>/<game>
        while (top < parts.length - 1 && names(parts[top]).isEmpty()) top++;
        String folder = String.join("/", Arrays.asList(parts).subList(0, Math.min(parts.length - 1, top + 2)));
        return known.computeIfAbsent(folder, f -> {
            int whose = 0;
            for (String part = f; !part.isEmpty(); part = part.substring(0, Math.max(0, part.lastIndexOf('/')))) {
                int claim = claim(part);
                if (claim > LIKE) return 1;
                if (whose == 0) whose = claim > 0 ? 1 : othersLike(names(part)) > 0 ? -1 : 0;
            }
            return whose;
        });
    }

    /**
     * Of the folders {@code found} by their names, now or in an earlier search, those that surely are the game's. One that is
     * only called much like it does not count as found: the next search may see the one the game has made since.
     */
    public List<String> keep(List<String> found) {
        List<String> sure = new ArrayList<>();
        for (String rel : found) if (claim(rel) > LIKE) sure.add(rel);
        return sure;
    }

    /** {@code found} by name under {@code profile}, and the folder the game's engine saves in, when it is there. */
    public List<String> withEngine(File profile, List<String> found) {
        String place = game.place();
        if (place.isEmpty() || !new File(profile, place).isDirectory()) return found;
        for (String rel : found) if (inside(place, rel)) return found;
        found.add(0, place);
        return found;
    }

    private static Set<String> names(String rel) {
        return AgvnSaveNames.of(rel.substring(rel.lastIndexOf('/') + 1));
    }

    /** True when {@code rel} is {@code folder} or in it; Windows does not tell upper from lower case. */
    private static boolean inside(String rel, String folder) {
        return !folder.isEmpty() && (rel + "/").regionMatches(true, 0, folder + "/", 0, folder.length() + 1);
    }
}
