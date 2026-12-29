/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * The files the library is read from: the settings of an environment ({@code .container}) and the entry of a game
 * ({@code .desktop}). They were emptied first and written then, so a phone that went off in between, or had no room
 * left, kept an empty file: the environment was passed over, and all its games were gone from the library, though they
 * and their saves were still on the phone. Now such a file is written beside its place and takes it in one step, and a
 * copy of it, safe on the disk, stays in the folder {@link #COPIES} next to it. The copy answers for a file that is
 * empty or cut short all the same, but not for one that is gone: that was deleted.
 *
 * <p>Settings are saved on the main thread, at every step of a slider and at every start of a game, and waiting for the
 * disk can take long. So the copy is made a moment later, on a thread of its own; only a file that has no copy yet is
 * waited for.
 */
public final class AgvnLibraryFile {
    private static final String TAG = "AGVN";
    /** Hidden on the Windows desktop; a backup of the Windows user folder leaves it out, as it does the entries. */
    static final String COPIES = ".agvn-copy";

    private static final ScheduledExecutorService LATER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "AgvnLibraryFile");
        thread.setDaemon(true);
        return thread;
    });
    /** Files whose copy is to be made. */
    static final Set<File> WAITING = ConcurrentHashMap.newKeySet();

    /** Loads an environment from its settings. */
    public interface Loader {
        void load(int id, String settings) throws Exception;
    }

    private AgvnLibraryFile() {}

    /** Writes {@code text}; false, and the file as it was, when it cannot be written. */
    public static synchronized boolean write(File file, String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        if (Arrays.equals(data, FileUtils.read(file))) return true;
        if (!file.exists()) copyOf(file).delete(); // that of a deleted game of the same name
        if (!put(file, data, !copyOf(file).isFile())) return false;
        if (WAITING.add(file)) LATER.schedule(() -> keep(file), 1, TimeUnit.SECONDS);
        return true;
    }

    /** Makes the copy of {@code file}, unless it was deleted meanwhile, and drops the copies of deleted ones. */
    static void keep(File file) {
        WAITING.remove(file); // before it is read: what is written from now on gets a copy of its own
        String text = FileUtils.readString(file);
        if (!whole(file.getName(), text)) return;
        File copy = copyOf(file);
        copy.getParentFile().mkdir();
        put(copy, text.getBytes(StandardCharsets.UTF_8), true);
        File[] copies = copy.getParentFile().listFiles();
        for (File f : copies != null ? copies : new File[0])
            if (!new File(file.getParentFile(), f.getName()).exists()) f.delete();
    }

    private static boolean put(File file, byte[] data, boolean toDisk) {
        File part = partOf(file);
        try {
            try (FileOutputStream out = new FileOutputStream(part)) {
                out.write(data);
                if (toDisk) out.getFD().sync();
            }
            AgvnSaveCopy.replace(part, file);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "not written: " + file, e);
            part.delete();
            return false;
        }
    }

    /** What {@code file} holds, or what its copy does when it is empty or cut short; "" when it is not there. */
    public static String read(File file) {
        String text = FileUtils.readString(file), name = file.getName();
        if (whole(name, text) || !file.isFile()) return text;
        String copy = FileUtils.readString(copyOf(file));
        if (!whole(name, copy)) return text;
        Log.w(TAG, "empty or cut short, its copy is read: " + file);
        return copy;
    }

    /** The lines of {@link #read}. */
    public static ArrayList<String> lines(File file) {
        return new BufferedReader(new StringReader(read(file))).lines().collect(Collectors.toCollection(ArrayList::new));
    }

    /** Every environment in {@code home} to {@code loader}, each on its own: one that is broken hides no other. */
    public static void environments(File home, Loader loader) {
        String prefix = ImageFs.USER + "-";
        File[] dirs = home.listFiles((dir, name) -> name.startsWith(prefix));
        for (File dir : dirs != null ? dirs : new File[0]) {
            try {
                String settings = read(new File(dir, ".container"));
                if (!settings.isEmpty()) loader.load(Integer.parseInt(dir.getName().substring(prefix.length())), settings);
            } catch (Exception e) {
                Log.e(TAG, "environment not loaded: " + dir, e);
            }
        }
    }

    /** True when {@code text} is all of such a file: an entry says what to run and ends its line, settings are one {…}. */
    static boolean whole(String name, String text) {
        if (name.endsWith(".desktop")) return text.contains("\nExec=") && text.endsWith("\n");
        int open = 0;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted && c == '\\') i++;
            else if (c == '"') quoted = !quoted;
            else if (!quoted && c == '{') open++;
            else if (!quoted && c == '}' && --open == 0) return text.substring(i + 1).trim().isEmpty();
        }
        return false;
    }

    static File copyOf(File file) {
        return new File(new File(file.getParentFile(), COPIES), file.getName());
    }

    /** Where {@code file} is written first; a long name with an ending more could be too long for the storage. */
    static File partOf(File file) {
        return new File(file.getParentFile(), "." + Integer.toHexString(file.getName().hashCode()) + AgvnSaveCopy.PART);
    }
}
