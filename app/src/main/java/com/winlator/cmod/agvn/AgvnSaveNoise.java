/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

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
    /** Of a Unity game's PlayerPrefs: its screen, its quality level (AgvnUnityQuality sets it too), and what it counts for Unity. */
    private static final Pattern VALUE = Pattern.compile(
            "\"(?:Screenmanager |UnitySelectMonitor|UnityGraphicsQuality|unity\\.(?:cloud_userid|player_session)).*");

    private AgvnSaveNoise() {}

    static boolean folder(String name) {
        return FOLDER.matcher(name).matches();
    }

    static boolean file(String name) {
        return FILE.matcher(name).matches();
    }

    /** {@code line}: a value as {@link AgvnSavePrefs#read} returns it. */
    static boolean value(String line) {
        return VALUE.matcher(line).matches();
    }
}
