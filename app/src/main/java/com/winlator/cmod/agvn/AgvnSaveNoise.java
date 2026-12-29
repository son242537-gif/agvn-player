/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.regex.Pattern;

/**
 * What lies among saves and is none: an engine writes it by itself at every start. It is no reason for another copy of the
 * saves, and the folders of it, often far larger than the saves, are in no copy.
 */
final class AgvnSaveNoise {
    /** Folders a program fills again when they are gone: what a browser or a driver remembers, reports of a crash. */
    private static final Pattern FOLDER = Pattern.compile("(?i)(?:(?:code |media |application |(?:gr|graphitedawn|dawn\\w*|d3ds?|dx|gl|gpu)?"
            + "(?:shader)?_?)?caches?|webcache.*|crash(?:es|pad|dumps))");
    private static final Pattern FILE = Pattern.compile("(?i).*\\.(?:log|dmp|upipelinecache|ushaderprecache|dxvk-cache)|output_log\\.txt");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{32}");
    /** Of a Unity game's PlayerPrefs: its screen, its quality level (AgvnUnityQuality sets it too), and what it counts for Unity. */
    private static final Pattern VALUE = Pattern.compile(
            "\"(?:Screenmanager |UnitySelectMonitor|UnityGraphicsQuality|unity\\.(?:cloud_userid|player_session)).*");

    private AgvnSaveNoise() {}

    /**
     * Also Unity/&lt;id&gt;/Analytics, which Unity writes among a game's saves (a folder a game itself calls so is no noise), and
     * a part of a game that Unity downloaded and keeps under its hash (LocalLow/Unity/&lt;game&gt;/&lt;part&gt;/&lt;hash&gt;/__data).
     */
    static boolean folder(File dir) {
        if (FOLDER.matcher(dir.getName()).matches()) return true;
        if (HASH.matcher(dir.getName()).matches() && new File(dir, "__data").isFile()) return true;
        File id = dir.getName().equals("Analytics") ? dir.getParentFile() : null;
        return id != null && id.getParentFile() != null && id.getParentFile().getName().equals("Unity");
    }

    static boolean file(String name) {
        return FILE.matcher(name).matches();
    }

    /** {@code line}: a value as {@link AgvnSavePrefs#read} returns it. */
    static boolean value(String line) {
        return VALUE.matcher(line).matches();
    }
}
