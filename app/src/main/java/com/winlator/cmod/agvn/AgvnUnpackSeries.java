/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Unpacks a series of archives ({@link AgvnArchiveSeries}: name.part1.zip, name.part2.zip...) into one game folder, as
 * "extract all here" would on a PC: each archive in turn, with the same password, into a hidden folder; then their
 * content is put together (a file two archives hold: the later one's) and the folder gets its name. Anything that
 * fails, or "Hủy", removes all of it, but what came out of archives that were deleted ({@link AgvnUnpackSpent}): the
 * next unpacking goes on from that. The progress is the series': by the size of the archives done. Pure Java
 * (JVM-testable).
 */
final class AgvnUnpackSeries {
    private static final String PART = ".agvn-phan-", GAME = ".agvn-game";

    private AgvnUnpackSeries() {}

    static AgvnUnpack.Result extract(AgvnArchiveSeries series, String password, File gamesRoot, File sevenZip,
                                     AgvnUnpack.Listener listener, long freeBytes) throws AgvnUnpackException {
        AgvnUnpackSpent spent = AgvnUnpackSpent.find(series, gamesRoot);
        if (spent != null) series.upTo(spent.last());
        for (int number : series.gone.keySet()) {
            if (spent != null && spent.has(number)) continue;
            AgvnUnpackException missing = new AgvnUnpackException(Reason.MISSING_PART, series.gone.get(number));
            missing.kept = spent != null;
            throw missing;
        }
        if (spent != null && series.gone.isEmpty()) { // every archive is there (again): from the start, as the first time
            AgvnUnpackFiles.delete(spent.dir);
            spent = null;
        }
        if (spent != null) spent.clean();
        long all = 0;
        for (File archive : series.archives) all += archive.length();
        for (int number : series.gone.keySet()) all += spent.size(number);
        long total = Math.max(1, all);
        String name = AgvnArchiveNames.folderName(series.baseName);
        File staging = spent != null ? spent.dir : AgvnUnpackFiles.begin(gamesRoot, name);
        try {
            if (room(series, spent, password, gamesRoot, sevenZip, listener, freeBytes) && spent == null)
                spent = AgvnUnpackSpent.begin(staging, series);
            List<File> dirs = new ArrayList<>();
            List<String> tops = new ArrayList<>();
            int files = 0, rejected = 0;
            long before = 0;
            int last = series.numbers.get(series.numbers.size() - 1), first = series.gone.isEmpty() ? series.numbers.get(0)
                    : Math.min(series.numbers.get(0), series.gone.firstKey());
            for (int number = first; number <= last; number++) {
                File archive = series.gone.containsKey(number) ? null : series.archives.get(series.numbers.indexOf(number));
                if (listener.cancelled()) throw new AgvnUnpackException(Reason.CANCELLED);
                if (spent != null && spent.has(number)) {
                    AgvnUnpack.Result r = spent.result(number);
                    dirs.add(r.dir);
                    tops.add(r.top);
                    files += r.files;
                    rejected += r.rejected;
                    before += spent.size(number);
                    if (archive != null && number != last && archive.length() == spent.size(number)) archive.delete();
                    continue;
                }
                long start = before, size = archive.length();
                AgvnUnpack.Listener part = new AgvnUnpack.Listener() {
                    @Override
                    public void onProgress(long doneBytes, long totalBytes, String file) {
                        double share = totalBytes > 0 ? Math.min(1.0, (double) doneBytes / totalBytes) : 0;
                        listener.onProgress(start + (long) (share * size), total, file);
                    }

                    @Override
                    public boolean cancelled() {
                        return listener.cancelled();
                    }
                };
                AgvnUnpack.Result r = AgvnUnpack.extract(AgvnArchiveSeries.single(archive, series.baseName), password, staging,
                        sevenZip, part, freeBytes);
                // out of the way of the next archive, which may unpack to the same name
                File kept = part(staging, number);
                AgvnUnpackFiles.delete(kept); // stopped before it was in the list
                if (!r.dir.renameTo(kept)) throw new AgvnUnpackException(Reason.CANNOT_WRITE, r.dir.getPath());
                dirs.add(kept);
                tops.add(r.top);
                files += r.files;
                rejected += r.rejected;
                before += size;
                if (spent == null) continue;
                spent.add(number, size, r);
                if (number != last) archive.delete(); // the last one: its room is not needed any more
            }
            // every archive has the same top folder: it is the game's folder, as for one archive. Else what an archive
            // had in a top folder stays in it, beside what the others had loose.
            String top = tops.get(0);
            for (String t : tops) if (t == null || top == null || !t.equalsIgnoreCase(top)) top = null;
            File game = game(staging);
            if (!game.isDirectory() && !game.mkdirs()) throw new AgvnUnpackException(Reason.CANNOT_WRITE, game.getPath());
            for (int i = 0; i < dirs.size(); i++) {
                new File(dirs.get(i), AgvnUnpack.NOMEDIA).delete();
                move(dirs.get(i), top != null || tops.get(i) == null ? game : new File(game, tops.get(i)));
            }
            AgvnUnpackFiles.touch(new File(game, AgvnUnpack.NOMEDIA));
            listener.onProgress(total, total, "");
            File dir = AgvnArchiveNames.freeFolder(gamesRoot, top != null ? AgvnArchiveNames.folderName(top) : name);
            if (!game.renameTo(dir)) throw new AgvnUnpackException(Reason.CANNOT_WRITE, dir.getPath());
            if (spent != null) spent.forget();
            spent = null;
            AgvnUnpack.Result result = new AgvnUnpack.Result(dir, files, rejected);
            result.archiveFiles = new ArrayList<>(series.archives);
            result.archiveFiles.removeIf(archive -> !archive.exists());
            result.top = top;
            return result;
        } catch (AgvnUnpackException e) {
            e.kept = needed(spent, series);
            throw e;
        } finally {
            if (!needed(spent, series)) AgvnUnpackFiles.delete(staging);
        }
    }

    /** Something came out of an archive that is deleted. */
    private static boolean needed(AgvnUnpackSpent spent, AgvnArchiveSeries series) {
        if (spent == null) return false;
        for (int i = 0; i < series.archives.size(); i++)
            if (spent.has(series.numbers.get(i)) && !series.archives.get(i).exists()) return true;
        return !series.gone.isEmpty();
    }

    /** The hidden folder of the files of the archive {@code number}. */
    static File part(File staging, int number) {
        return new File(staging, PART + number);
    }

    /** Where they are put together. */
    static File game(File staging) {
        return new File(staging, GAME);
    }

    /**
     * Room for all of it, before any is unpacked: the last archive told that it is short after minutes of work. True when
     * the archives are to be deleted one by one, as the player agreed to; an error that says so when that alone would help.
     */
    private static boolean room(AgvnArchiveSeries series, AgvnUnpackSpent spent, String password, File gamesRoot, File sevenZip,
                                AgvnUnpack.Listener listener, long freeBytes) throws AgvnUnpackException {
        long content = 0, largest = 0, deleted = 0, most = 0;
        boolean known = series.numbers.get(0) > 0 && gamesRoot.getTotalSpace() == series.archives.get(0).getTotalSpace();
        for (int i = 0; i < series.archives.size(); i++) {
            if (spent != null && spent.has(series.numbers.get(i))) continue;
            File archive = series.archives.get(i);
            long[] bytes = AgvnUnpack.contentBytes(AgvnArchiveSeries.single(archive, series.baseName), password, sevenZip, listener);
            known &= bytes[0] > 0; // one that cannot be read must not be found after the others are deleted
            content += bytes[0];
            largest = Math.max(largest, bytes[1]);
            most = Math.max(most, content - deleted);
            deleted += archive.length();
        }
        if (spent != null || known && listener.deletesArchives()) {
            AgvnUnpackFiles.checkRoom(most, largest, gamesRoot, freeBytes);
            return true;
        }
        try {
            AgvnUnpackFiles.checkRoom(content, largest, gamesRoot, freeBytes);
            return false;
        } catch (AgvnUnpackException e) {
            long free = freeBytes >= 0 ? freeBytes : gamesRoot.getUsableSpace();
            e.fitsDeleting = known && most + AgvnUnpack.SPARE_BYTES <= free;
            e.archives = series.archives.size();
            e.lastArchive = series.archives.get(e.archives - 1).getName();
            throw e;
        }
    }

    /** What {@code from} holds goes into {@code to}: folders both have are put together, a file both have is replaced. */
    static void move(File from, File to) throws AgvnUnpackException {
        File[] children = from.listFiles();
        if (children == null) return;
        if (!to.isDirectory() && !to.mkdirs()) throw new AgvnUnpackException(Reason.CANNOT_WRITE, to.getPath());
        for (File child : children) {
            File target = new File(to, child.getName());
            if (child.isDirectory() && target.isDirectory()) {
                move(child, target);
                continue;
            }
            if (target.exists()) AgvnUnpackFiles.delete(target);
            if (!child.renameTo(target)) throw new AgvnUnpackException(Reason.CANNOT_WRITE, target.getPath());
        }
    }
}
