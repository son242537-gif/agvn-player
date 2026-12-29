/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Unity PlayerPrefs, where many Unity games keep their progress: the values under
 * {@code HKCU\Software\<company>\<product>} in the container's user.reg. They travel as one line per value, as Wine
 * writes it ({@code "name"=dword:…}, {@code "name"=hex:…} with continuation lines joined). Wine writes a character past
 * ASCII as an escape ({@code \x30bb}: dump_strW in its server/unicode.c), so names are compared without escapes and
 * written with them. Before, a game with a Japanese or Chinese name was left out, and a value with such a name came back
 * under another. Writing changes the lines of that key only, and the file as it was stays beside it.
 */
final class AgvnSavePrefs {
    /** The end of the name of user.reg as it was before the last {@link #write}. */
    static final String BEFORE = ".agvn-before";

    private AgvnSavePrefs() {}

    /** Value lines of {@code key} (relative to HKCU); empty when the key or user.reg is missing. */
    static List<String> read(File userReg, String key) throws IOException {
        List<String> reg = lines(userReg, key);
        Map<String, String> out = new LinkedHashMap<>();
        for (int at : find(reg, key)) {
            for (int i = at + 1, end = end(reg, at); i < end; i++) {
                StringBuilder value = new StringBuilder(utf8(reg.get(i)));
                while (value.length() > 0 && value.charAt(value.length() - 1) == '\\') { // it goes on in the next line
                    value.setLength(value.length() - 1);
                    if (i + 1 < end) value.append(reg.get(++i).trim());
                }
                String name = name(value.toString()); // none for #time=, #class=
                if (name != null) out.put(name, value.toString());
            }
        }
        return new ArrayList<>(out.values());
    }

    /** When {@code key} was last written, for telling which of two is newer (Wine's "#time=", hexadecimal); 0 unknown. */
    static long time(File userReg, String key) throws IOException {
        List<String> reg = lines(userReg, key);
        long time = 0;
        for (int at : find(reg, key))
            for (String line : reg.subList(at + 1, end(reg, at)))
                if (line.matches("#time=[0-9a-f]{1,15}")) time = Math.max(time, Long.parseLong(line.substring(6), 16));
        return time;
    }

    /** As {@link #time}, but as a file's time. */
    static long written(File userReg, String key) throws IOException {
        long time = time(userReg, key);
        return time > 0 ? time / 10_000 - AgvnRegText.TO_1970_MS : 0;
    }

    /** Writes {@code lines} (as {@link #read} returns them) under {@code key}; returns how many values were written. */
    static int write(File userReg, String key, List<String> lines) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : lines) if (name(line) != null) values.put(name(line), AgvnRegText.ascii(line));
        int written = values.size();
        List<String> reg = lines(userReg, key), now = new ArrayList<>();
        if (written == 0 || !reg.get(0).startsWith("WINE REGISTRY")) return 0; // no game to write for, a broken file

        List<Integer> found = find(reg, key);
        int at = found.isEmpty() ? -1 : found.get(found.size() - 1), end = end(reg, at); // of two, the last one counts
        String header = at < 0 ? "[" + AgvnRegText.key(key) + "]"
                : reg.get(at).substring(0, AgvnRegKey.text(reg.get(at), 1, ']', new StringBuilder()));
        long ms = System.currentTimeMillis();
        now.add(header + " " + ms / 1000);
        now.add(AgvnRegText.time(ms)); // of all Wines, this one has the newest now
        for (int i = at + 1, next; i < end; i = next) {
            for (next = i + 1; next < end && reg.get(next - 1).endsWith("\\"); ) next++;
            String value = values.remove(name(utf8(reg.get(i))));
            if (value != null) now.add(value);
            else if (!reg.get(i).startsWith("#time=")) now.addAll(reg.subList(i, next));
        }
        now.addAll(values.values());
        if (at >= 0) {
            reg.subList(at, end).clear();
            reg.addAll(at, now);
        } else {
            while (reg.get(reg.size() - 1).isEmpty()) reg.remove(reg.size() - 1);
            reg.add("");
            reg.addAll(now);
            reg.add("");
        }
        replace(userReg, String.join("\n", reg));
        return written;
    }

    /** Deletes the values of {@code key} that {@code which} takes, as {@link #read} returns them; returns how many. */
    static int remove(File userReg, String key, Predicate<String> which) throws IOException {
        List<String> reg = lines(userReg, key);
        if (!reg.get(0).startsWith("WINE REGISTRY")) return 0; // no game to delete for, a broken file
        List<Integer> found = find(reg, key);
        Collections.reverse(found); // from the last one, so that the lines of the others stay where they are
        int gone = 0;
        for (int at : found) {
            List<String> now = new ArrayList<>(), old = reg.subList(at, end(reg, at));
            for (int i = 0, next; i < old.size(); i = next) {
                for (next = i + 1; next < old.size() && old.get(next - 1).endsWith("\\"); ) next++;
                String line = utf8(old.get(i));
                if (name(line) != null && which.test(line)) gone++;
                else if (line.startsWith("#time=")) now.add(AgvnRegText.time(System.currentTimeMillis()));
                else now.addAll(old.subList(i, next));
            }
            old.clear();
            reg.addAll(at, now);
        }
        if (gone > 0) replace(userReg, String.join("\n", reg));
        return gone;
    }

    private static void replace(File userReg, String text) throws IOException {
        Files.copy(userReg.toPath(), new File(userReg.getPath() + BEFORE).toPath(), StandardCopyOption.REPLACE_EXISTING);
        File part = new File(userReg.getPath() + AgvnSaveCopy.PART);
        try {
            try (FileOutputStream out = new FileOutputStream(part)) {
                out.write(text.getBytes(StandardCharsets.ISO_8859_1));
                out.getFD().sync();
            }
            AgvnSaveCopy.replace(part, userReg);
        } finally {
            part.delete();
        }
    }

    /** The lines of {@code userReg}, a character for each byte, so the ones not touched are written as they were. */
    private static List<String> lines(File userReg, String key) throws IOException {
        String text = key != null && userReg.isFile() ? AgvnFontFiles.read(userReg) : "";
        return new ArrayList<>(Arrays.asList(text.split("\n", -1)));
    }

    /**
     * The lines that open {@code key}. Two when an older app set the graphics quality of a game with a Japanese name
     * (it wrote the name in UTF-8, without escapes) and Wine has not run since: it makes them one when it loads the file.
     */
    private static List<Integer> find(List<String> reg, String key) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < reg.size(); i++) {
            StringBuilder name = new StringBuilder();
            if (reg.get(i).startsWith("[") && AgvnRegKey.text(utf8(reg.get(i)), 1, ']', name) > 0
                    && name.toString().equalsIgnoreCase(key)) out.add(i);
        }
        return out;
    }

    /** The line after the last one of the key that {@code at} opens; 0 when there is none. */
    private static int end(List<String> reg, int at) {
        int end = at + 1;
        while (at >= 0 && end < reg.size() && !reg.get(end).isEmpty() && !reg.get(end).startsWith("[")) end++;
        return end;
    }

    /** The name in a value line, to compare: without escapes and case, as Windows does. Null for any other line. */
    private static String name(String line) {
        StringBuilder name = new StringBuilder();
        int end = line.startsWith("@") ? 1 : line.startsWith("\"") ? AgvnRegKey.text(line, 1, '"', name) : -1;
        boolean value = end > 0 && line.startsWith("=", end) && line.length() > end + 1;
        return value ? name.toString().toLowerCase(Locale.ROOT) : null;
    }

    private static String utf8(String line) {
        return new String(line.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }
}
