/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * The page's storage in the Chromium profile an NW.js or Electron game has on Windows, as Chromium keeps it now
 * ({@link AgvnChromeStore}) or did until 2017 ({@link AgvnOldChromeStore}); and the game's own files beside it.
 */
final class AgvnPageProfile {
    private static final String STORAGE = "Local Storage";
    /** Of Chromium in an Electron game's folder of data, no save of the game's. */
    private static final Pattern CHROMIUM = Pattern.compile("(?i)(?:local|session|shared|blob)[ _]?storage.*|indexeddb|databases|network.*"
            + "|partitions|.*cache|crash.*|dictionaries|shared dictionary|service worker|webstorage|web data.*|preferences|local state"
            + "|cookies.*|lockfile|lock|dips.*|trust tokens.*|transportsecurity|quotamanager.*|origin bound certs.*|gpu.*|logs"
            + "|interestgroups.*|privateaggregation.*|sharedstorage.*|devtoolsactiveport|video ?decode.*|singleton.*");

    private final AgvnChromeStore store;
    private final File old;
    final Map<String, String> values;

    private AgvnPageProfile(AgvnChromeStore store, File old) throws IOException {
        this.store = store;
        this.old = old;
        values = store != null ? store.values() : AgvnOldChromeStore.values(old);
    }

    /** That of the first of {@code homes} with something in it, else of the first there is; null for none. */
    static AgvnPageProfile in(List<File> homes) throws IOException {
        AgvnPageProfile first = null;
        for (File home : homes) {
            AgvnChromeStore store = AgvnChromeStore.open(new File(home, STORAGE + "/leveldb"));
            File old = store == null ? AgvnOldChromeStore.file(new File(home, STORAGE)) : null;
            if (store == null && old == null) continue;
            AgvnPageProfile found = new AgvnPageProfile(store, old);
            if (!found.values.isEmpty()) return found;
            if (first == null) first = found;
        }
        return first;
    }

    /** The files an Electron game named one of {@code names} keeps in the Windows user folder {@code user}, by their paths there. */
    static Map<String, File> files(File user, List<String> names) throws IOException {
        Map<String, File> out = new TreeMap<>();
        for (String name : names) {
            File[] all = new File(user, "AppData/Roaming/" + name).listFiles();
            if (all != null) for (File top : all) {
                if (CHROMIUM.matcher(top.getName()).matches()) continue;
                if (top.isFile()) out.put("AppData/Roaming/" + name + "/" + top.getName(), top);
                else for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(top, "", null)))
                    out.put(f.getPath().substring(user.getPath().length() + 1).replace(File.separatorChar, '/'), f);
            }
        }
        return out;
    }

    /** The page has {@code more} too, from the game's next start on Windows. */
    void put(Map<String, String> more) throws IOException {
        if (store != null) store.put(more);
        else AgvnOldChromeStore.put(old, more);
    }
}
