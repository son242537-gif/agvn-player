/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An RPG Maker MV/MZ game whose download or unpacking was cut short: a script or data file it cannot start without
 * is missing, empty, or zero bytes where its text should be. The page then stays black, or stops on an error that
 * names something else. Looked for as the game opens, among the files its own index.html and js/main.js name and
 * data/System.json, so that the player is told the cause is the download, not the game or the phone (MTool checks
 * a game the same way before it opens it: docs/agvn/hoc-tu-app-khac.md, A7). Pure Java.
 */
final class AgvnHtmlBroken {
    private static final int HEAD = 4096, PAGE = 256 << 10;
    private static final Pattern SCRIPT = Pattern.compile("<script[^>]*?\\ssrc\\s*=\\s*[\"']([^\"'?#]+)",
            Pattern.CASE_INSENSITIVE);
    /** MZ's main.js lists the scripts it loads: "js/rmmz_core.js", ... */
    private static final Pattern LISTED = Pattern.compile("[\"'](js/[A-Za-z0-9_./-]+\\.js)[\"']");

    private AgvnHtmlBroken() {}

    /** The first file of the game at {@code root} that is broken, as "js/rpg_core.js"; null when none is. */
    static String find(File root, File index) {
        Set<String> names = new LinkedHashSet<>();
        // what is commented out is not loaded: a script tag or a list entry left there may name no file
        Matcher m = SCRIPT.matcher(text(index, PAGE).replaceAll("(?s)<!--.*?-->", ""));
        while (m.find()) if (local(m.group(1))) names.add(m.group(1).trim());
        File main = AgvnHtmlFiles.resolve(root, "/js/main.js");
        if (main != null) {
            m = LISTED.matcher(text(main, PAGE).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)^\\s*//.*$", ""));
            while (m.find()) names.add(m.group(1));
        }
        names.add("data/System.json");
        for (String name : names) {
            File f = AgvnHtmlFiles.resolve(root, "/" + name);
            if (f == null || f.length() == 0 || zeros(f)) return name;
        }
        return null;
    }

    /** A file of the game, not one a page fetches from elsewhere or builds in place. */
    private static boolean local(String src) {
        String s = src.trim().toLowerCase(java.util.Locale.ROOT);
        return !s.isEmpty() && !s.contains(":") && !s.startsWith("//");
    }

    /** True when the file's first bytes are all zero: what a download that never filled it in leaves. */
    private static boolean zeros(File f) {
        byte[] head = new byte[HEAD];
        int n = read(f, head);
        if (n <= 0) return false; // unreadable: not known to be broken
        for (int i = 0; i < n; i++) if (head[i] != 0) return false;
        return true;
    }

    private static String text(File f, int max) {
        byte[] b = new byte[(int) Math.min(max, Math.max(0, f.length()))];
        int n = read(f, b);
        return n <= 0 ? "" : new String(b, 0, n, StandardCharsets.ISO_8859_1);
    }

    private static int read(File f, byte[] into) {
        int n = 0;
        try (InputStream in = new FileInputStream(f)) {
            for (int r; n < into.length && (r = in.read(into, n, into.length - n)) > 0; ) n += r;
        } catch (IOException e) {
            return -1;
        }
        return n;
    }
}
