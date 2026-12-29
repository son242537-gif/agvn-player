/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * A log package larger than the relay takes ({@link AgvnLogSend#MAX_BYTES}) was refused, and the player left to send
 * it some other way. A smaller copy goes instead: without the big files of the game's oldest session, then of the next
 * one, and at last the biggest of the newest session's and of the app's own. The small files stay, so every session
 * still says how it ended and what happened. {@link #NOTE} in the copy names what was left out. Pure Java.
 */
final class AgvnLogFit {
    /** The copy's list of the files left out. */
    static final String NOTE = "app/bo-bot.txt";
    /** Files up to this size in the package stay (a session's summary, its events, the phone's facts). */
    static final long SMALL = 16L << 10;
    /** Room for {@link #NOTE}. */
    private static final long NOTE_ROOM = 64L << 10;
    /** "20261226-204146/wine.log", or in the export of the settings "phien/Game/20261226-204146/wine.log". */
    private static final Pattern SESSION = Pattern.compile("(?:^|/)(\\d{8}-\\d{6})/[^/]+$");

    private AgvnLogFit() {}

    /**
     * Writes {@code out}: {@code zip} with as many files left out as it takes to stay within {@code max} bytes. Their
     * names, the first to go first; null when that is not enough, or a file cannot be read or written.
     */
    static List<String> fit(File zip, File out, long max) {
        try (ZipFile in = new ZipFile(zip)) {
            List<ZipEntry> entries = new ArrayList<>(Collections.list(in.entries()));
            List<String> left = new ArrayList<>();
            long size = zip.length() + NOTE_ROOM;
            for (ZipEntry e : order(entries)) {
                if (size <= max) break;
                size -= e.getCompressedSize();
                left.add(e.getName());
            }
            if (size > max) return null;
            copy(in, entries, left, out);
            return out.length() <= max ? left : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** What may go, the first to go first: the oldest session's files, then the next one's, the biggest first in each. */
    private static List<ZipEntry> order(List<ZipEntry> entries) {
        String newest = "";
        List<ZipEntry> big = new ArrayList<>();
        for (ZipEntry e : entries) {
            if (session(e.getName()).compareTo(newest) > 0) newest = session(e.getName());
            if (e.getCompressedSize() > SMALL) big.add(e);
        }
        String last = newest; // the app's logcat and the game's own logs are about the newest session: they go with it
        big.sort(Comparator.comparing((ZipEntry e) -> session(e.getName()).isEmpty() ? last : session(e.getName()))
                .thenComparing(ZipEntry::getCompressedSize, Comparator.reverseOrder()));
        return big;
    }

    /** The session {@code file} of a package is of, by its folder's name (they sort by time), or "". */
    static String session(String file) {
        Matcher m = SESSION.matcher(file);
        return m.find() ? m.group(1) : "";
    }

    private static void copy(ZipFile in, List<ZipEntry> entries, List<String> left, File to) throws IOException {
        Set<String> skip = new HashSet<>(left);
        skip.add(NOTE);
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(to))) {
            byte[] buf = new byte[64 * 1024];
            for (ZipEntry e : entries) {
                if (skip.contains(e.getName())) continue;
                out.putNextEntry(new ZipEntry(e.getName()));
                try (InputStream file = in.getInputStream(e)) {
                    for (int n; (n = file.read(buf)) > 0; ) out.write(buf, 0, n);
                }
                out.closeEntry();
            }
            out.putNextEntry(new ZipEntry(NOTE));
            out.write(("Gói quá lớn để gửi nên app bỏ bớt " + left.size() + " tệp cũ nhất, lớn nhất:\n"
                    + String.join("\n", left) + "\n").getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
    }
}
