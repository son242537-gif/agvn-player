/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * A translation or patch copied into a game's folder, and taken out of it again. Each has a numbered folder in the
 * hidden {@link #DIR} of the game: the files it replaced, and a list of all it did, written before the first file is
 * touched, so that one stopped midway can be undone too. Files change place within the game's storage and are not
 * copied. The last one is undone first: what it replaced may be of the one before it. Pure Java (JVM-testable); slow,
 * off the main thread.
 */
final class AgvnPatch {
    /** In the game's folder, and so moved with it. */
    static final String DIR = ".agvn-ban-va";
    private static final String LIST = "danh-sach.txt", OLD = "cu", NEW = "moi";
    /** The lines of the list, after the name: a file it replaced, a file and a folder that were not there. */
    private static final String REPLACED = "R|", ADDED = "N|", FOLDER = "D|";
    /** And the pages the game had unpacked then ({@link AgvnWebPackMark#of}). */
    private static final String PAGES = "W|";

    private final File game, dir;
    private final List<String> lines;

    private AgvnPatch(File game, File dir, List<String> lines) {
        this.game = game;
        this.dir = dir;
        this.lines = lines;
    }

    /** Of the archive it came in. */
    String name() {
        return lines.get(0);
    }

    /** Where an archive is unpacked before it is copied; emptied by {@link #clear}. */
    static File staging(File game) {
        return new File(new File(game, DIR), NEW);
    }

    /** What was unpacked and not copied goes, also what a stopped run left. */
    static void clear(File game) {
        AgvnFilePaste.delete(staging(game), () -> false);
        new File(game, DIR).delete(); // only when it holds no patch
    }

    /** Those copied into {@code game} and not undone, the first of them first. */
    static List<AgvnPatch> applied(File game) {
        List<AgvnPatch> out = new ArrayList<>();
        for (int n : numbers(game)) {
            File dir = new File(new File(game, DIR), String.valueOf(n));
            String text = FileUtils.readString(new File(dir, LIST));
            if (text != null && !text.isEmpty()) out.add(new AgvnPatch(game, dir, Arrays.asList(text.split("\n"))));
        }
        return out;
    }

    private static int[] numbers(File game) {
        String[] names = new File(game, DIR).list();
        return names == null ? new int[0] : Arrays.stream(names).filter(name -> name.matches("[1-9][0-9]{0,8}")).mapToInt(Integer::parseInt).sorted().toArray();
    }

    /**
     * Puts the files of {@code place} into the game and keeps those they replace. Null when the player cancelled: the
     * game is as it was then, as after an error.
     */
    static AgvnPatch apply(File game, String name, AgvnPatchPlace place, AgvnUnpack.Listener listener) throws IOException {
        List<String> files = new ArrayList<>(), lines = new ArrayList<>();
        Set<String> folders = new LinkedHashSet<>();
        Set<String> known = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        known.addAll(place.files.keySet());
        long total = 0, done = 0;
        for (Map.Entry<String, File> e : place.files.entrySet()) {
            String path = e.getKey();
            File to = target(game, path);
            if (to.isDirectory()) throw new IOException(path);
            files.add((there(to) ? REPLACED : ADDED) + path);
            String made = compiled(path);
            if (made != null && known.add(made)) files.add((there(target(game, made)) ? REPLACED : ADDED) + made);
            for (int i = path.indexOf('/'); i > 0; i = path.indexOf('/', i + 1))
                if (!new File(game, path.substring(0, i)).exists()) folders.add(FOLDER + path.substring(0, i));
            total += e.getValue().length();
        }
        lines.add(name.replace('\n', ' '));
        if (AgvnWebPack.folder(game) != null) lines.add(PAGES + AgvnWebPackMark.of(game));
        lines.addAll(folders);
        lines.addAll(files);
        int[] taken = numbers(game);
        File dir = new File(new File(game, DIR), String.valueOf(taken.length == 0 ? 1 : taken[taken.length - 1] + 1));
        if (!dir.mkdirs()) throw new IOException(dir.getName());
        AgvnPatch patch = new AgvnPatch(game, dir, lines);
        try {
            try (FileOutputStream out = new FileOutputStream(new File(dir, LIST))) {
                out.write(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            for (String line : files) {
                if (listener.cancelled()) {
                    patch.undo();
                    return null;
                }
                String path = line.substring(REPLACED.length());
                File from = place.files.get(path), to = new File(game, path), old = new File(new File(dir, OLD), path);
                if (line.startsWith(REPLACED)) move(to, old);
                if (from == null) { // not of the patch: the game goes on with a copy of its own
                    if (line.startsWith(REPLACED)) Files.copy(old.toPath(), to.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
                    continue;
                }
                long size = from.length();
                move(from, to);
                listener.onProgress(done += size, total, path);
            }
            return patch;
        } catch (IOException e) {
            patch.undo();
            throw e;
        }
    }

    /**
     * What Ren'Py makes of the script {@code path} when the game starts, in place of the one the game came with; null
     * for other files. It would go on with the patch after an undo.
     */
    private static String compiled(String path) {
        String name = path.toLowerCase(Locale.ROOT);
        if (name.endsWith("_ren.py")) return path.substring(0, path.length() - 7) + ".rpyc";
        return name.endsWith(".rpy") || name.endsWith(".rpym") ? path + "c" : null;
    }

    /**
     * The game's files as they were before it. What fails can be tried again: the rest of it is still known. Pages unpacked
     * since ({@link AgvnWebPack}) have nothing of the patch, and stay: its files are of an older version.
     */
    void undo() throws IOException {
        String now = PAGES + AgvnWebPackMark.of(game);
        boolean others = lines.stream().skip(1).anyMatch(line -> line.startsWith(PAGES) && !line.equals(now));
        for (int i = lines.size() - 1; i > 0; i--) {
            String line = lines.get(i), path = line.substring(Math.min(line.length(), REPLACED.length()));
            if (line.startsWith(PAGES) || others && path.startsWith(AgvnWebPack.FOLDER + "/")) continue;
            File at = target(game, path);
            if (line.startsWith(REPLACED)) {
                File old = target(new File(dir, OLD), path);
                if (there(old)) move(old, at); // else it was not touched yet, or is back already
            } else if (line.startsWith(ADDED)) {
                if (there(at) && !at.isDirectory() && !at.delete()) throw new IOException(path);
            } else if (line.startsWith(FOLDER) && at.isDirectory()) {
                at.delete(); // stays when the game has put something of its own there
            }
        }
        AgvnFilePaste.delete(dir, () -> false);
        dir.getParentFile().delete(); // only when it was the last one
    }

    /** {@code path} of a list or an archive, never out of {@code root}, by a link neither. */
    private static File target(File root, String path) throws IOException {
        File file = path.isEmpty() || path.indexOf('\n') >= 0 ? null : AgvnArchiveNames.target(root, path);
        if (file == null) throw new IOException(path);
        return file;
    }

    private static void move(File from, File to) throws IOException {
        File parent = to.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException(parent.getName());
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE); // over a file of that name
    }

    private static boolean there(File file) {
        return file.exists() || AgvnFilePaste.isLink(file);
    }
}
