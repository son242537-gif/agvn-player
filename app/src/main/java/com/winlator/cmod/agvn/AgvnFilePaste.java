/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * "Dán" and "Xóa" of the file manager ({@link com.winlator.cmod.FileManagerFragment}), which touch nothing the player did
 * not mean. A folder pasted over one of the same name is put together with it: only files of the same name are replaced,
 * and only once the whole copy has arrived. A paste that fails or is cancelled takes back what it wrote and nothing else.
 * A link is a link: removed as one, never entered or read, as a Wine drive is a link to the phone's whole storage. Pure
 * Java (JVM-testable); slow, off the main thread.
 */
public final class AgvnFilePaste {
    /** What stands where {@code source} would land. */
    public enum Spot {
        FREE,
        /** Another file or folder of that name. */
        TAKEN,
        /** The source itself: it is pasted into the folder it lies in. */
        SAME,
        /** The folder pasted into is the source, or lies inside it. */
        INSIDE
    }

    public interface Listener {
        /** From the working thread, often. */
        void onProgress(long doneBytes, long totalBytes);

        boolean cancelled();
    }

    /** The copy does not fit; {@link #missing}: the bytes it lacks. */
    public static final class NoRoom extends IOException {
        public final long missing;

        NoRoom(long missing) {
            super("no room");
            this.missing = missing;
        }
    }

    /** A copy is made under this hidden name beside its place, and takes the place whole: half a game never shows as one. */
    static final String PARTIAL = ".agvn-dang-dan";

    private AgvnFilePaste() {}

    public static Spot spot(File source, File dir) {
        if (within(dir, source)) return Spot.INSIDE;
        File dest = new File(dir, source.getName());
        if (same(source, dest)) return Spot.SAME;
        return dest.exists() || isLink(dest) ? Spot.TAKEN : Spot.FREE;
    }

    /** A file may take a file's place, and two folders are put together; a file and a folder stay beside each other. */
    public static boolean fits(File source, File dest) {
        return !isLink(source) && !isLink(dest) && source.isDirectory() == dest.isDirectory();
    }

    /**
     * Copies ({@code move}: moves) {@code source} to {@code dest}, together with what is there. False when the player
     * cancelled. Until it is done {@code dest} is as it was, but for a move on one storage, which needs no copy; a
     * moved source goes last, and only what was copied of it.
     */
    public static boolean run(File source, File dest, boolean move, Listener listener) throws IOException {
        return run(source, dest, move, move, listener);
    }

    /** {@code rename}: try to move without copying (the tests also look at a move between two storages). */
    static boolean run(File source, File dest, boolean move, boolean rename, Listener listener) throws IOException {
        File dir = dest.getAbsoluteFile().getParentFile(), work = new File(dir, PARTIAL);
        if (isLink(source) || same(source, dest) || within(dir, source)) throw new IOException(source.getName());
        if (rename) {
            try {
                merge(source, dest);
                return true;
            } catch (IOException e) {
                // another storage: copied; what may have moved is in place already
            }
        }
        if (within(source, work)) work = AgvnArchiveNames.freeFolder(dir, PARTIAL);
        else delete(work, () -> false); // left by a run the phone killed: copies of something, no more
        try {
            long total = size(source), free = dir.getUsableSpace();
            if (total > free && dir.getTotalSpace() > 0) throw new NoRoom(total - free); // 0 of 0: it cannot be told
            List<File> copied = new ArrayList<>();
            long[] bytes = {0};
            if (!copy(source, work, total, bytes, copied, listener)) return false;
            if (move && size(source) != bytes[0]) throw new IOException(source.getName()); // written to meanwhile
            merge(work, dest);
            // a source inside the folder it went to may hold what was just put there
            if (move && !within(source, dest)) for (int i = copied.size() - 1; i >= 0; i--) copied.get(i).delete();
            return true;
        } finally {
            delete(work, () -> false); // nothing there any more when all went well
        }
    }

    /** Removes {@code file} with all it holds, past what cannot be removed; stops where it is when cancelled. */
    public static void delete(File file, BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean()) return;
        File[] children = isLink(file) ? null : file.listFiles();
        if (children != null) for (File child : children) delete(child, cancelled);
        file.delete();
    }

    /** {@code from} takes the free place {@code to}; or what it holds goes into the folder there, file by file. */
    private static void merge(File from, File to) throws IOException {
        boolean there = to.exists() || isLink(to);
        if (there && from.isDirectory() && fits(from, to)) {
            File[] children = from.listFiles();
            if (children == null) throw new IOException(from.getName());
            for (File child : children) merge(child, new File(to, child.getName()));
            from.delete(); // stays when something else has come into it
            return;
        }
        File place = there && !fits(from, to) ? AgvnArchiveNames.freeFolder(to.getParentFile(), to.getName()) : to;
        Files.move(from.toPath(), place.toPath(), StandardCopyOption.ATOMIC_MOVE); // over a file of that name
    }

    private static boolean copy(File from, File to, long total, long[] done, List<File> copied, Listener listener) throws IOException {
        if (listener.cancelled()) return false;
        if (isLink(from)) return true;
        if (from.isDirectory()) {
            File[] children = from.listFiles();
            if (children == null) throw new IOException(from.getName()); // cannot be read: not taken for empty
            if (!to.isDirectory() && !to.mkdirs()) throw new IOException(to.getName());
            copied.add(from);
            for (File child : children) if (!copy(child, new File(to, child.getName()), total, done, copied, listener)) return false;
            return true;
        }
        try (FileInputStream in = new FileInputStream(from); FileOutputStream out = new FileOutputStream(to)) {
            byte[] buffer = new byte[1 << 16];
            for (int n; (n = in.read(buffer)) > 0; ) {
                if (listener.cancelled()) return false;
                out.write(buffer, 0, n);
                done[0] += n;
                listener.onProgress(done[0], total);
            }
            out.getFD().sync();
        }
        copied.add(from);
        return true;
    }

    /** The bytes a copy of {@code file} has. */
    private static long size(File file) throws IOException {
        if (isLink(file)) return 0;
        if (!file.isDirectory()) return file.length();
        File[] children = file.listFiles();
        if (children == null) throw new IOException(file.getName());
        long sum = 0;
        for (File child : children) sum += size(child);
        return sum;
    }

    /** A link, or what has no content to copy (a socket, a pipe). */
    public static boolean isLink(File file) {
        try {
            BasicFileAttributes a = Files.readAttributes(file.toPath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            return a.isSymbolicLink() || a.isOther();
        } catch (IOException | RuntimeException e) {
            return false; // nothing there
        }
    }

    private static boolean same(File a, File b) {
        try {
            return Files.isSameFile(a.toPath(), b.toPath());
        } catch (IOException | RuntimeException e) {
            return false; // one of them is not there
        }
    }

    /** {@code file} is {@code folder} or lies in it, whatever links the player came through. */
    private static boolean within(File file, File folder) {
        for (File at = real(file); at != null; at = at.getParentFile()) if (same(at, folder)) return true;
        return false;
    }

    static File real(File file) {
        try {
            return file.toPath().toRealPath().toFile();
        } catch (IOException | RuntimeException e) {
            return file.getAbsoluteFile();
        }
    }
}
