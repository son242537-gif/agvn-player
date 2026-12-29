/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;

/**
 * A set of archives ({@link AgvnArchiveSeries}) whose archives are deleted one by one, as the player agreed to when the
 * phone had no room for the set and the game. What came out of a deleted archive is nowhere else any more, so the hidden
 * folder it is in tells which archives it has, and is kept whatever stops the work: the next unpacking of the set goes
 * on from there. An archive goes only once its files and this list are on the storage. Pure Java (JVM-testable).
 */
final class AgvnUnpackSpent {
    /** In the hidden folder. "last": the set's highest number. A key per archive done: its number; size, files, entries left out, top folder. */
    private static final String FILE = ".agvn-da-xong";

    /** The hidden folder. */
    final File dir;
    private final Properties list;

    private AgvnUnpackSpent(File dir, Properties list) {
        this.dir = dir;
        this.list = list;
    }

    static AgvnUnpackSpent begin(File dir, AgvnArchiveSeries series) {
        Properties list = new Properties();
        list.setProperty("place", series.archives.get(0).getAbsoluteFile().getParent());
        list.setProperty("name", series.baseName);
        list.setProperty("kind", series.kind);
        list.setProperty("last", String.valueOf(series.numbers.get(series.numbers.size() - 1)));
        return new AgvnUnpackSpent(dir, list);
    }

    /** What the hidden folder {@code dir} keeps; null when all in it can be had from its archives again. */
    static AgvnUnpackSpent of(File dir) {
        AgvnUnpackSpent spent = new AgvnUnpackSpent(dir, AgvnPropsFile.load(new File(dir, FILE)));
        if (spent.list.isEmpty()) return null;
        if (AgvnUnpackSeries.game(dir).isDirectory()) return spent;
        for (String key : spent.list.stringPropertyNames())
            if (number(key) >= 0 && !AgvnUnpackFiles.isEmpty(AgvnUnpackSeries.part(dir, number(key)))) return spent;
        return null; // the game has its own folder already: only empty ones are left
    }

    /** What an earlier unpacking of {@code series} keeps in {@code gamesRoot}, or null. */
    static AgvnUnpackSpent find(AgvnArchiveSeries series, File gamesRoot) {
        String place = series.archives.get(0).getAbsoluteFile().getParent();
        File[] dirs = gamesRoot.listFiles((dir, name) -> name.endsWith(AgvnArchiveNames.PARTIAL_SUFFIX));
        if (dirs != null) for (File dir : dirs) {
            AgvnUnpackSpent spent = of(dir);
            if (spent != null && place.equals(spent.list.getProperty("place")) && series.baseName.equalsIgnoreCase(spent.list.getProperty("name"))
                    && series.kind.equalsIgnoreCase(spent.list.getProperty("kind"))) return spent;
        }
        return null;
    }

    /** The one of {@code roots} that keeps something of the series {@code picked} is one of; null for none. */
    static File root(File picked, List<File> roots) {
        AgvnArchiveSeries series = AgvnArchiveSeries.find(picked);
        if (series != null) for (File root : roots) if (find(series, root) != null) return root;
        return null;
    }

    /** An archive of the set that is still there, the last one, which is never deleted; or null. */
    File archive() {
        File found = null;
        int highest = -1;
        File[] files = new File(list.getProperty("place", "")).listFiles();
        if (files != null) for (File f : files) {
            Matcher m = AgvnArchiveKind.PART_N.matcher(f.getName());
            if (!m.matches() || !m.group(1).equalsIgnoreCase(list.getProperty("name")) || !m.group(3).equalsIgnoreCase(list.getProperty("kind"))
                    || number(m.group(2)) <= highest) continue;
            highest = number(m.group(2));
            found = f;
        }
        return found;
    }

    private static int number(String text) {
        return text.matches("\\d{1,4}") ? Integer.parseInt(text) : -1;
    }

    /** What an archive that was not done yet left goes: its room is needed. */
    void clean() {
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) {
            boolean keep = f.getName().equals(FILE) || f.getName().equals(AgvnUnpack.NOMEDIA) || f.equals(AgvnUnpackSeries.game(dir));
            for (String key : list.stringPropertyNames()) keep |= number(key) >= 0 && f.equals(AgvnUnpackSeries.part(dir, number(key)));
            if (!keep) AgvnUnpackFiles.delete(f);
        }
    }

    int last() {
        return number(list.getProperty("last", ""));
    }

    boolean has(int number) {
        return list.containsKey(String.valueOf(number));
    }

    private String[] entry(int number) {
        return list.getProperty(String.valueOf(number)).split("\\|", 4);
    }

    long size(int number) {
        return Long.parseLong(entry(number)[0]);
    }

    /** What unpacking the archive {@code number} gave, its files in {@link AgvnUnpackSeries#part}. */
    AgvnUnpack.Result result(int number) {
        String[] entry = entry(number);
        AgvnUnpack.Result r = new AgvnUnpack.Result(AgvnUnpackSeries.part(dir, number), Integer.parseInt(entry[1]), Integer.parseInt(entry[2]));
        r.top = entry[3].isEmpty() ? null : entry[3];
        return r;
    }

    /** The files of the archive {@code number} are in their folder: on the storage for good, and in the list. */
    void add(int number, long size, AgvnUnpack.Result r) throws AgvnUnpackException {
        try {
            sync(AgvnUnpackSeries.part(dir, number));
            list.setProperty(String.valueOf(number), size + "|" + r.files + "|" + r.rejected + "|" + (r.top != null ? r.top : ""));
            File file = new File(dir, FILE), work = new File(dir, FILE + ".tmp");
            try (FileOutputStream out = new FileOutputStream(work)) {
                list.store(out, null);
                out.getFD().sync();
            }
            Files.move(work.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            list.remove(String.valueOf(number));
            throw new AgvnUnpackException(Reason.CANNOT_WRITE, dir.getPath(), 0, e);
        }
    }

    /** All files in {@code dir} are on the storage for good. */
    static void sync(File dir) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) throw new IOException(dir.getPath());
        for (File f : files) {
            if (f.isDirectory()) {
                sync(f);
                continue;
            }
            try (RandomAccessFile open = new RandomAccessFile(f, "rw")) {
                open.getFD().sync();
            }
        }
    }

    /** The game is in its place: nothing here is worth keeping any more. */
    void forget() {
        new File(dir, FILE).delete();
    }
}
