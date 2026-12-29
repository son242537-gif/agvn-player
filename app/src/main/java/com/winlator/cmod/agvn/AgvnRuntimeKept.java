/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The app's copy of the DLLs {@link AgvnRuntimeFiles} took for the games of one folder, with a list of the files it
 * wrote beside their exe ({@link #WRITTEN}). Only a file on that list is taken away again: a game may have brought the
 * very same DLL itself, so the bytes alone do not say whose it is.
 */
public final class AgvnRuntimeKept {
    /** The files {@link #put} wrote, a path a line. */
    static final String WRITTEN = "written.txt";
    private static final String KEPT = "agvn-runtime";

    private AgvnRuntimeKept() {}

    static File dir(Context ctx, File gameDir) {
        return new File(new File(ctx.getFilesDir(), KEPT), Integer.toHexString(gameDir.getPath().hashCode()));
    }

    /** {@code found} into {@code kept} when it has {@code dll}. */
    static boolean keep(Map<String, File> found, String dll, File kept) throws IOException {
        if (!found.containsKey(dll)) return false;
        if (!kept.isDirectory() && !kept.mkdirs()) throw new IOException("cannot create " + kept);
        for (Map.Entry<String, File> e : found.entrySet()) copy(e.getValue(), new File(kept, e.getKey()));
        return true;
    }

    /** The files of {@code kept} beside the exe; one the game has there already stays. What was done, for the log. */
    static String put(File kept, File beside) {
        List<String> there = new ArrayList<>(), own = new ArrayList<>(), failed = new ArrayList<>();
        Set<String> written = written(kept);
        File[] files = kept.listFiles((dir, name) -> !name.equals(WRITTEN));
        if (files != null) for (File f : files) {
            File to = new File(beside, f.getName());
            if (to.exists()) {
                (written.contains(to.getPath()) && same(f, to) ? there : own).add(f.getName());
                continue;
            }
            try {
                written.add(to.getPath()); // before the copy: a start cut short leaves no file the list lacks
                if (!list(kept, written)) throw new IOException("cannot write the list in " + kept);
                copy(f, to);
                there.add(f.getName());
            } catch (IOException e) {
                written.remove(to.getPath());
                failed.add(f.getName());
            }
        }
        if (!failed.isEmpty()) list(kept, written);
        return "Cạnh file chạy của game: " + there + (own.isEmpty() ? "" : ", game có sẵn: " + own)
                + (failed.isEmpty() ? "" : ", không ghi được: " + failed);
    }

    /** The fix was put back: the files the app wrote go, unless changed since, then its copies. Any other file stays. */
    static void takeAway(File kept) {
        for (String path : written(kept)) {
            File there = new File(path);
            if (there.isFile() && same(new File(kept, there.getName()), there)) there.delete();
        }
        FileUtils.delete(kept);
    }

    /**
     * The game's entry {@code gone} left the library: the app's copies go, unless another entry is of the same folder.
     * The game's folder stays as it is. Off the UI thread, after the entry's file is deleted.
     */
    public static void forget(Context ctx, Shortcut gone) {
        File gameDir = AgvnEngineLogs.gameDir(gone), kept = gameDir != null ? dir(ctx, gameDir) : null;
        if (kept == null || !kept.isDirectory()) return;
        List<File> left = new ArrayList<>();
        for (Container c : new ContainerManager(ctx).getContainers()) {
            File[] cards = c.getDesktopDir().listFiles((dir, name) -> name.endsWith(".desktop"));
            if (cards != null) for (File card : cards) left.add(AgvnEngineLogs.gameDir(new Shortcut(c, card)));
        }
        forget(kept, gameDir, left);
    }

    /** {@code left}: the folders of the games still in the library. */
    static void forget(File kept, File gameDir, List<File> left) {
        if (!left.contains(gameDir)) FileUtils.delete(kept);
    }

    /** The game now in {@code gameDir} came along as {@code from} became {@code to}: so do its copies and the list. */
    static void moved(Context ctx, File gameDir, File from, File to) {
        String before = gameDir != null ? AgvnFollowGames.path(gameDir.getPath(), to, from) : null;
        if (before != null) moved(dir(ctx, new File(before)), dir(ctx, gameDir), from, to);
    }

    static void moved(File was, File now, File from, File to) {
        if (now.exists() || !was.renameTo(now)) return;
        Set<String> written = new LinkedHashSet<>();
        for (String path : written(now)) {
            String there = AgvnFollowGames.path(path, from, to);
            written.add(there != null ? there : path);
        }
        list(now, written);
    }

    private static Set<String> written(File kept) {
        File list = new File(kept, WRITTEN);
        return new LinkedHashSet<>(list.isFile() ? FileUtils.readLines(list) : new ArrayList<>());
    }

    private static boolean list(File kept, Set<String> written) {
        return FileUtils.writeString(new File(kept, WRITTEN), String.join("\n", written));
    }

    private static boolean same(File a, File b) {
        return a.length() == b.length() && AgvnMlangFix.same(FileUtils.read(a), FileUtils.read(b));
    }

    /** Whole or not at all: under another name first. */
    private static void copy(File from, File to) throws IOException {
        File part = new File(to.getPath() + ".agvn");
        try {
            Files.copy(from.toPath(), part.toPath(), StandardCopyOption.REPLACE_EXISTING);
            if (part.length() != from.length() || !part.renameTo(to)) throw new IOException("cannot write " + to);
        } finally {
            part.delete();
        }
    }
}
