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
 * ({@link AgvnSaveNames}), unless another game of the library has the better claim. Two entries of one game, a new version
 * beside the old one, share theirs. Paths are relative to the Windows user folder ("AppData/Roaming/...").
 */
public final class AgvnSaveOwners {
    /** How sure a folder is a game's: its program's name, its own, the place its engine saves in. */
    private static final int PROGRAM = 1, TITLE = 2, ENGINE = 3;

    /** A game of the library, as far as the folders of its saves go. */
    static final class Game {
        private final Set<String> titles, programs;
        private final File exe, dir;
        private final String engine;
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
    }

    private final Game game;
    private final List<Game> others;
    private final Map<String, Boolean> known = new HashMap<>();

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
        int claim = !Collections.disjoint(names, game.titles) ? TITLE
                : !Collections.disjoint(names, game.programs) && !othersTitle(names) ? PROGRAM : 0;
        return claim > 0 && othersPlace(rel) ? 0 : claim;
    }

    /** True when another game is called so. */
    private boolean othersTitle(Set<String> names) {
        for (Game other : others) if (!Collections.disjoint(names, other.titles)) return true;
        return false;
    }

    /** True when the engine of another game saves in the folder {@code rel}, or in one within it. */
    private boolean othersPlace(String rel) {
        for (Game other : others) {
            if (!other.mayBeIn(rel) || other.place().equalsIgnoreCase(game.place())) continue;
            if (inside(rel, other.place()) || inside(other.place(), rel)) return true;
        }
        return false;
    }

    /** True when the file {@code rel} is a save of another game: a backup of the whole user folder holds those too. */
    boolean anothers(String rel) {
        if (inside(rel, game.place())) return false;
        for (Game other : others) if (other.mayBeIn(rel) && inside(rel, other.place())) return true;
        String[] parts = rel.split("/"); // the search looks two folders deep: AppData/Roaming/<company>/<game>
        String folder = String.join("/", Arrays.asList(parts).subList(0, Math.min(parts.length - 1, 4)));
        return known.computeIfAbsent(folder, f -> {
            boolean another = false;
            for (int end = f.indexOf('/'); end > 0; ) {
                end = f.indexOf('/', end + 1);
                String part = end > 0 ? f.substring(0, end) : f;
                if (claim(part) > 0) return false;
                another |= othersTitle(names(part));
            }
            return another;
        });
    }

    /**
     * Of the folders {@code remembered} from an earlier search, those that are the game's. When none is for sure, those
     * whose name is related to the game's and that no other game has: they may well be right, and nothing better is known.
     */
    public List<String> keep(List<String> remembered) {
        List<String> own = new ArrayList<>(), related = new ArrayList<>();
        for (String rel : remembered) {
            Set<String> names = names(rel);
            if (claim(rel) > 0) own.add(rel);
            else if ((AgvnSaveNames.related(names, game.titles) || AgvnSaveNames.related(names, game.programs))
                    && !othersTitle(names) && !othersPlace(rel)) related.add(rel);
        }
        return own.isEmpty() ? related : own;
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
