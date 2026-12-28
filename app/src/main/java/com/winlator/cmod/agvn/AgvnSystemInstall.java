/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Puts the app's own system in place: imagefs, its Proton and its drivers, from the packages in the APK. The first start
 * said "thiếu 2 GB" whatever had stopped it, on phones with 300 GB free too, and began again from nothing. Here the room
 * is measured before anything is touched, a part that fails is removed and the reason told ({@link Failure}), and the
 * next try goes on from the parts that are done; also when Android closed the app midway, then from the files that were
 * unpacked already, as long as the phone was not off since. The mark of a whole system is written last. Pure Java.
 */
abstract class AgvnSystemInstall {
    enum Problem {
        /** Too little room, before the install or in the middle of it. */
        NO_SPACE,
        /** A package in the APK is missing, cut short or changed. */
        DAMAGED,
        /** The phone refused something else: its storage or its memory. */
        OTHER
    }

    static final class Failure {
        final Problem problem;
        /** The package it stopped at, null before the first; the error as Android or the package's reader said it. */
        final String asset, detail;
        /** Bytes: the room the rest of the install needs, and what is free. */
        final long need, free;

        Failure(Problem problem, String asset, long need, long free, String detail) {
            this.problem = problem;
            this.asset = asset;
            this.need = need;
            this.free = free;
            this.detail = detail;
        }
    }

    private static final String VERSION = "version", NOW = "now";
    /** A phone with less than this left is full, whatever the error says. */
    private static final long FULL = 16L << 20;

    final List<AgvnSystemPart> parts;
    /** True once {@link #run} goes on where the app was closed. */
    volatile boolean cutOff;
    private final ImageFs image;
    private final File stateFile;
    private final int version;
    private final String boot;

    /** {@code parts}: the system itself first; {@code boot} is another one after the phone was off. */
    AgvnSystemInstall(int version, String boot, List<AgvnSystemPart> parts) {
        this.version = version;
        this.boot = boot;
        this.parts = parts;
        image = ImageFs.find(parts.get(0).folder);
        stateFile = stateFile(image);
    }

    /** There from the start of an install until all of it is in place. */
    static File stateFile(ImageFs image) {
        return new File(image.getConfigDir(), ".install"); // goes when the system goes
    }

    abstract long free();

    /** Unpacks {@code part}'s package; {@code each} is told every file, and null from it leaves that one out. */
    abstract void unpack(AgvnSystemPart part, OnExtractFileListener each) throws IOException;

    void progress(AgvnSystemPart part, int percent) {}

    /** The system that is there goes now. */
    void replacing() {}

    /** Everything is in place; the mark follows. */
    void replaced() {}

    /**
     * Unpacks what is not in place yet, or all of it {@code again}, when that leaves {@code spare} bytes free. Null when
     * the system is whole, else why it stopped: the next call without {@code again} goes on.
     */
    Failure run(boolean again, long spare) {
        Properties state = AgvnPropsFile.load(stateFile);
        String begun = state.getProperty(NOW, "");
        cutOff = !again && !begun.isEmpty();
        boolean whole = !again && image.isValid() && image.getVersion() >= version;
        boolean goOn = whole || !again && String.valueOf(version).equals(state.getProperty(VERSION))
                && (isDone(state, parts.get(0)) || begun.equals(now(parts.get(0))));
        List<AgvnSystemPart> todo = new ArrayList<>();
        for (AgvnSystemPart p : parts)
            if (!goOn || begun.startsWith(p.asset + " ") || !p.isThere() || !whole && !isDone(state, p)) todo.add(p);
        long need = need(todo, spare), free = free();
        for (AgvnSystemPart p : todo)
            if (p.packed <= 0) return new Failure(Problem.DAMAGED, p.asset, need, free, "not in the APK");
        if (!todo.isEmpty() && free < need) return new Failure(Problem.NO_SPACE, null, need, free, "");
        if (!goOn) {
            replacing();
            image.getImgVersionFile().delete(); // first: half a system must not pass for a whole one
            stateFile.delete();
            for (AgvnSystemPart p : parts) p.remove();
            state.clear();
            state.setProperty(VERSION, String.valueOf(version));
        }
        for (int i = 0; i < todo.size(); i++) {
            AgvnSystemPart p = todo.get(i);
            try {
                install(p, state);
            } catch (IOException | RuntimeException e) {
                Problem problem = problem(e, free()); // asked while its files still fill the phone
                p.remove(); // half a Proton would look installed, and a full phone needs the room
                state.remove(NOW);
                save(state);
                free = free();
                need = need(todo.subList(i, todo.size()), spare);
                // it had been measured to fit and did not: more than what is free now
                return new Failure(problem, p.asset, Math.max(need, free + spare), free, String.valueOf(e));
            }
        }
        if (!whole) {
            replaced();
            image.createImgVersionFile(version);
            if (image.getVersion() < version) return new Failure(problem(null, free()), null, spare, free(), "no mark");
        }
        stateFile.delete();
        return null;
    }

    private void install(AgvnSystemPart p, Properties state) throws IOException {
        String now = now(p);
        boolean goOn = now.equals(state.getProperty(NOW)); // its files are as the closed app left them
        if (!goOn) p.remove();
        p.folder.mkdirs();
        state.setProperty(NOW, now);
        save(state);
        long[] bytes = {0};
        unpack(p, (file, size) -> {
            bytes[0] += size;
            progress(p, (int) Math.min(100, bytes[0] * 100 / Math.max(1, p.unpacked)));
            if (!goOn || size == 0 || !file.isFile() || file.length() != size) return file;
            FileUtils.chmod(file, 0771); // the app may have been closed between the two
            return null;
        });
        state.remove(NOW);
        state.setProperty(p.asset, String.valueOf(p.packed));
        save(state);
    }

    /** The room {@code todo} needs besides {@code spare}: what is there of it goes, or is not written again. */
    private static long need(List<AgvnSystemPart> todo, long spare) {
        long need = spare;
        for (AgvnSystemPart p : todo) need += Math.max(0, p.unpacked - p.size());
        return need;
    }

    /** Android's writes name their error ("write failed: ENOSPC (No space left on device)"); a bad package has none. */
    static Problem problem(Exception e, long free) {
        if (free < FULL) return Problem.NO_SPACE;
        for (Throwable t = e; t != null; t = t.getCause()) {
            String text = String.valueOf(t.getMessage());
            if (text.contains("ENOSPC") || text.contains("EDQUOT")) return Problem.NO_SPACE;
            if (text.contains(" failed: E") || text.contains("memory")) return Problem.OTHER;
        }
        return e != null ? Problem.DAMAGED : Problem.OTHER;
    }

    private String now(AgvnSystemPart p) {
        return p.asset + " " + p.packed + " " + boot;
    }

    /** Done from the very package this APK has. */
    private static boolean isDone(Properties state, AgvnSystemPart p) {
        return String.valueOf(p.packed).equals(state.getProperty(p.asset));
    }

    private void save(Properties state) {
        image.getConfigDir().mkdirs();
        AgvnPropsFile.store(state, stateFile, null);
    }
}
