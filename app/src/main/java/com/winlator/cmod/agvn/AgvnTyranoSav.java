/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The saves of a Tyrano game on Windows that is set to keep them in files ("configSave=file"): beside its exe,
 * "&lt;project&gt;_tyrano_data.sav" with what the page has under "&lt;project&gt;_tyrano_data" on "Chạy nhẹ", to the
 * letter ($.setStorageFile and $.setStorageWeb of tyrano/libs.js).
 */
final class AgvnTyranoSav {
    /** The keys a Tyrano game keeps, as the names of their files. */
    static final String FILES = ".+_(?:sf|tyrano_data|tyrano_auto_save|tyrano_quick_save)\\.sav";
    private static final Pattern FILE = Pattern.compile("(?i)" + FILES);
    private static final Pattern IN_FILES = Pattern.compile("(?m)^\\s*;?\\s*configSave\\s*=\\s*file\\b");

    private AgvnTyranoSav() {}

    /** True when the game of the page in {@code root} keeps its saves in files on Windows. */
    static boolean used(File root) {
        File config = AgvnHtmlFiles.resolve(root, "/data/system/Config.tjs");
        String text = config != null ? AgvnNwjsGame.read(config) : null;
        Matcher m = IN_FILES.matcher(text != null ? text : "");
        return m.find();
    }

    /** True for a key of the page that is such a save. */
    static boolean is(String key) {
        return FILE.matcher(key + ".sav").matches();
    }

    /** The saves in {@code dir}, by the page's keys. */
    static Map<String, String> read(File dir) throws IOException {
        Map<String, String> out = new TreeMap<>();
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) if (f.isFile() && FILE.matcher(f.getName()).matches())
            out.put(f.getName().substring(0, f.getName().length() - 4), new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
        return out;
    }

    /** Those of {@code values} that are such saves, as files in {@code dir}. */
    static void write(Map<String, String> values, File dir, AgvnSaveCopy copy) throws IOException {
        for (Map.Entry<String, String> e : values.entrySet()) if (is(e.getKey()))
            copy.add(new ByteArrayInputStream(e.getValue().getBytes(StandardCharsets.UTF_8)), new File(dir, e.getKey() + ".sav"),
                    System.currentTimeMillis());
    }

    /**
     * Such files came into {@code place}, a page's, with {@code copy} ("Nhập save" of a PC's saves): the page has them from
     * its next start, with whatever else it has.
     */
    static void into(AgvnSaveLocations.Location place, AgvnSaveCopy copy) throws IOException {
        if (!AgvnHtmlStorePlace.ZIP.equals(place.zipPath)) return;
        Map<String, String> came = read(place.dir);
        for (String key : came.keySet().toArray(new String[0])) if (!copy.has(new File(place.dir, key + ".sav"))) came.remove(key);
        if (came.isEmpty()) return;
        Map<String, String> all = AgvnPageData.read(new File(place.dir, AgvnHtmlStoreFile.NAME));
        all.putAll(came);
        AgvnHtmlStoreFile.put(place.dir, all);
    }
}
