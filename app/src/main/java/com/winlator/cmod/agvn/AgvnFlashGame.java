/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Flash game: a folder whose game is a .swf. "Chạy nhẹ" plays it on a page of the app's own (assets/agvn/flash.html)
 * with Ruffle ({@link AgvnRuffle}); its "page" in the library is the movie. A folder with an exe too keeps to Windows
 * until the player picks "Chạy nhẹ" in "Cách chạy"; one without an exe could not be added at all. Nothing here finds a
 * game while Ruffle is not published. Pure Java but the answers.
 */
final class AgvnFlashGame {
    /** The page's name in the game's folder, where the movie's own relative names start from. */
    static final String PAGE = "agvn-flash.html";
    static final String RUFFLE = "/__agvn/ruffle/";
    /** Where {@link #page} puts the movie's name in flash.html. */
    private static final String NAME = "AGVN_MOVIE";
    /** The installers of Flash Player that web pages kept beside their movie. */
    private static final List<String> INSTALLERS = Arrays.asList("expressinstall.swf", "playerproductinstall.swf");
    /** Names of the movie a game of several starts with. */
    private static final List<String> FIRST = Arrays.asList("main", "index", "game", "start");
    private static final Pattern IN_PAGE = Pattern.compile("[\"'=\\s/]([^\"'=<>?/]+\\.swf)\\b", Pattern.CASE_INSENSITIVE);

    private AgvnFlashGame() {}

    static boolean isMovie(File f) {
        return isMovie(f.getName());
    }

    static boolean isMovie(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(".swf");
    }

    /** The movie the game in {@code gameDir} starts with; null for another game, and while Ruffle is not published. */
    static File movie(File gameDir) {
        return AgvnRuffle.PART.published() ? find(gameDir) : null;
    }

    /** {@link #movie} of a folder without an exe, which only "Chạy nhẹ" can play. */
    static File movieAlone(File gameDir) {
        File movie = movie(gameDir);
        return movie == null || GameExeResolver.resolveExe(gameDir, GameExeResolver.Engine.UNKNOWN) != null ? null : movie;
    }

    /**
     * The movie {@code gameDir} starts with: its only one, else the one a page beside it names, one named as its exe or
     * as such a movie is, else the largest. Null without one, for a game of a known engine, whose movies are parts of it,
     * and for an Adobe AIR program, which needs more than Flash.
     */
    static File find(File gameDir) {
        File[] files = gameDir != null ? gameDir.listFiles() : null;
        if (files == null) return null;
        Arrays.sort(files);
        List<File> movies = new ArrayList<>();
        for (File f : files) {
            if (isMovie(f) && !INSTALLERS.contains(f.getName().toLowerCase(Locale.ROOT)) && flash(f)) movies.add(f);
        }
        if (movies.isEmpty() || new File(gameDir, "META-INF/AIR").isDirectory()
                || GameExeResolver.detectEngine(gameDir) != GameExeResolver.Engine.UNKNOWN) return null;
        if (movies.size() == 1) return movies.get(0);
        List<String> names = new ArrayList<>();
        for (File f : files) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (!f.isFile() || !(n.endsWith(".html") || n.endsWith(".htm"))) continue;
            Matcher m = IN_PAGE.matcher(new String(start(f, 64 * 1024), StandardCharsets.UTF_8));
            while (m.find()) names.add(AgvnHtmlFiles.decode(m.group(1)));
        }
        for (File f : files) {
            if (f.isFile() && GameExeResolver.isExe(f.getName()))
                names.add(f.getName().substring(0, f.getName().length() - 4) + ".swf");
        }
        for (String first : FIRST) names.add(first + ".swf");
        for (String name : names) for (File f : movies) if (f.getName().equalsIgnoreCase(name)) return f;
        File largest = movies.get(0);
        for (File f : movies) if (f.length() > largest.length()) largest = f;
        return largest;
    }

    /** True for a file that starts as a Flash movie does: "FWS", or packed "CWS" and "ZWS". */
    private static boolean flash(File f) {
        byte[] b = start(f, 3);
        return b.length == 3 && (b[0] == 'F' || b[0] == 'C' || b[0] == 'Z') && b[1] == 'W' && b[2] == 'S';
    }

    /** At most {@code max} first bytes of {@code f}; none when it cannot be read. */
    private static byte[] start(File f, int max) {
        byte[] b = new byte[(int) Math.min(f.length(), max)];
        try (InputStream in = new FileInputStream(f)) {
            int n = 0;
            for (int r; n < b.length && (r = in.read(b, n, b.length - n)) > 0; ) n += r;
            return Arrays.copyOf(b, n);
        } catch (IOException e) {
            return new byte[0];
        }
    }

    /** flash.html ({@code template}) for the movie called {@code name}. */
    static String page(String template, String name) {
        return template.replace(NAME, AgvnHtmlKeys.js(name));
    }

    /** The app's own answer for URL path {@code path}: the page, or a file of Ruffle's in {@code ruffle}; null for the game's. */
    static WebResourceResponse serve(String path, String page, File ruffle) {
        if (path == null) return null;
        if (path.equals("/" + PAGE)) return AgvnHtmlResponse.text("text/html", page.getBytes(StandardCharsets.UTF_8), true);
        if (!path.startsWith(RUFFLE)) return null;
        File file = AgvnHtmlFiles.resolve(ruffle, path.substring(RUFFLE.length() - 1));
        if (file == null) return AgvnHtmlFiles.blocked();
        String mime = AgvnHtmlFiles.mimeType(file.getName());
        try {
            return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, new FileInputStream(file));
        } catch (IOException e) {
            return AgvnHtmlFiles.blocked();
        }
    }
}
