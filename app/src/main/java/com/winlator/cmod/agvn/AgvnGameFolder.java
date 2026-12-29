/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

/**
 * The folder of a game on "Dung lượng": how large it is, and whether it may be removed with the game. It may only when it
 * is the game's alone: not a folder that phones and Windows have for everything (Download, a chat app's, Program Files),
 * none that holds something of the app, none that another game is in, and none with archives or the player's own pictures
 * beside the game. When in doubt the files stay. Pure Java.
 */
final class AgvnGameFolder {
    /** {@link #GONE}: there is no such folder any more. {@link #SHARED}: not a game's own, or not known. */
    enum State {OWN, GONE, SHARED, OTHER_GAME}

    /** A game of the library: its name, its folder (null when not known) and what it starts. */
    static final class Game {
        final String name;
        final File dir, exe;

        Game(String name, File dir, File exe) {
            this.name = name;
            this.dir = dir;
            this.exe = exe;
        }
    }

    /** What {@link #check} finds; {@link #other}: the other game's name, or the folder it is in. */
    static final class Answer {
        final State state;
        final String other;

        Answer(State state, String other) {
            this.state = state;
            this.other = other;
        }
    }

    /** Folders at the top of a storage that are for everything. */
    private static final Set<String> STORAGE = new HashSet<>(Arrays.asList("android", "download", "downloads", "documents",
            "dcim", "pictures", "music", "movies", "bluetooth", "agvn", "agvn-player", "games"));
    /** The same on an environment's drive C:, at any depth: a storage may well have a game in a folder "Windows". */
    private static final Set<String> DRIVE = new HashSet<>(Arrays.asList("windows", "programdata", "program files",
            "program files (x86)", "common files", "users", "public", "xuser", "desktop", "documents", "my documents",
            "downloads", "appdata", "local", "locallow", "roaming", "programs", "temp", "steam", "steamapps", "common"));

    /** A download, which may be another game's; not "data.001", which games have too. */
    private static final Pattern ARCHIVE = Pattern.compile("(?i).+\\.(zip|rar|7z)(\\.\\d{3})?");

    private AgvnGameFolder() {}

    /** The folder of a game: the one it was added with, else that of its exe; null when neither is known. */
    static File of(String gameDir, File exe) {
        if (gameDir != null && !gameDir.isEmpty()) return new File(gameDir);
        return exe != null && exe.isAbsolute() ? exe.getParentFile() : null;
    }

    /**
     * Whether the folder of {@code game} may go. It must lie in one of {@code storages}, those of the phone, or of {@code
     * drives}, the environments' drive C:. {@code kept}: the app's own folder; {@code others}: every other game of the
     * library. Reads files.
     */
    static Answer check(Game game, List<File> storages, List<File> drives, File kept, List<Game> others) {
        if (game.dir == null) return new Answer(State.SHARED, null);
        if (!game.dir.isDirectory()) return new Answer(State.GONE, null);
        String dir = path(game.dir);
        if (shared(game.dir, storages, drives, kept)) return new Answer(State.SHARED, null);
        for (Game other : others) {
            String there = other.dir != null ? path(other.dir) : null;
            if (other.exe != null && other.exe.isAbsolute() && within(path(other.exe), dir)
                    // a folder that is no game's own, for its exe lies in Download, says nothing of what is below it
                    || there != null && (within(there, dir) || within(dir, there) && !common(there, storages, drives)))
                return new Answer(State.OTHER_GAME, other.name);
        }
        String exe = game.exe != null && game.exe.isAbsolute() ? path(game.exe) : "";
        AgvnGameScanner.Root below = new AgvnGameScanner.Root(game.dir, 2);
        boolean known = AgvnGameScanner.isGameDir(game.dir);
        AgvnGameScanner.Found search = AgvnGameScanner.find(Collections.singletonList(below));
        if (!known) search.games.addAll(search.unsure); // of a game known as one, such a folder is a part
        for (File found : search.games) { // not in the library, so not named there
            GameExeResolver.Engine engine = GameExeResolver.detectEngine(found);
            if (within(exe, path(found)) || known && engine == GameExeResolver.Engine.UNKNOWN
                    || GameExeResolver.resolveExe(found, engine) == null) continue; // a part of the game
            return new Answer(State.OTHER_GAME, found.getName());
        }
        return new Answer(othersThings(game.dir) ? State.SHARED : State.OWN, null);
    }

    /** Something lies loose in {@code dir} that a game does not bring: the exe was unpacked among the player's files. */
    private static boolean othersThings(File dir) {
        String[] names = dir.list();
        if (names != null) for (String name : names) if (ARCHIVE.matcher(name).matches()) return true;
        return AgvnNoMedia.personal(dir, 0);
    }

    /** {@code dir} is not one game's: a folder for everything, or one that holds the app's own ({@code kept}). */
    static boolean shared(File dir, List<File> storages, List<File> drives, File kept) {
        return common(path(dir), storages, drives) || within(path(kept), path(dir));
    }

    /** {@code dir} is in no storage and on no drive, or it is a folder there for everything. */
    private static boolean common(String dir, List<File> storages, List<File> drives) {
        for (File drive : drives) {
            String root = path(drive);
            if (dir.startsWith(root + "/"))
                return DRIVE.contains(dir.substring(dir.lastIndexOf('/') + 1)) || within(dir, root + "/windows");
        }
        for (File storage : storages) {
            String root = path(storage);
            if (dir.startsWith(root + "/"))
                return STORAGE.contains(dir.substring(root.length() + 1)) || within(dir, root + "/android")
                        || AgvnNoMedia.SHARED.contains(dir.substring(dir.lastIndexOf('/') + 1)); // "Download/Telegram"
        }
        return true;
    }

    /** {@code path} is {@code folder} or lies in it. */
    private static boolean within(String path, String folder) {
        return path.equals(folder) || path.startsWith(folder + "/");
    }

    /** Past every link; small letters, as the phone's storage takes "Game" and "game" for one folder. */
    private static String path(File file) {
        return AgvnGameScanner.canonical(file).replace(File.separatorChar, '/').toLowerCase(Locale.ROOT);
    }

    /** The bytes in {@code dir}, without what its links lead to; -1 once {@code stopped}. */
    static long size(File dir, BooleanSupplier stopped) {
        long[] sum = {0};
        try {
            Files.walkFileTree(dir.toPath(), new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes a) {
                    return a.isOther() ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE; // a PC's kind of link
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                    if (a.isRegularFile()) sum[0] += a.size();
                    return stopped.getAsBoolean() ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path folder, IOException e) {
                    return FileVisitResult.CONTINUE; // one that broke off is counted as far as it was read
                }
            });
        } catch (IOException | RuntimeException e) {
            // what was counted until then
        }
        return stopped.getAsBoolean() ? -1 : sum[0];
    }
}
