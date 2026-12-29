/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An Electron game's whole folder at {@value #PREFIX} of its page's address, for its main script
 * (assets/agvn/html-electron-main.js): the page itself has only the folder it is in, and the main script, its modules and
 * the data it reads are beside or above that. As Electron shows it, app.asar is a folder
 * ("/__agvn/pc/resources/app.asar/main.js"). Read only, and nothing outside the game's folder.
 */
final class AgvnElectronFiles {
    static final String PREFIX = "/__agvn/pc";

    private final File gameDir;

    AgvnElectronFiles(File gameDir) {
        this.gameDir = gameDir;
    }

    /** {@code file} of the game's folder as the main script names it. */
    String path(File file) {
        return PREFIX + file.getPath().substring(gameDir.getPath().length()).replace(File.separatorChar, '/');
    }

    static boolean handles(String urlPath) {
        if (urlPath == null) return false;
        String path = AgvnHtmlFs.handles(urlPath) ? AgvnHtmlFs.path(urlPath) : urlPath;
        return path.equals(PREFIX) || path.startsWith(PREFIX + "/");
    }

    /** The answer for {@code urlPath}, which {@link #handles} took: a file, its facts, or a folder's names. */
    WebResourceResponse serve(String method, String urlPath) {
        if (AgvnHtmlFs.handles(urlPath)) {
            String json = json(AgvnHtmlFs.op(urlPath), AgvnHtmlFs.path(urlPath));
            return json != null ? AgvnHtmlFs.json(json) : AgvnHtmlFs.missing();
        }
        try {
            InputStream in = open(urlPath);
            if (in == null) return AgvnHtmlFs.missing();
            if ("HEAD".equalsIgnoreCase(method)) {
                in.close();
                return AgvnHtmlFs.json("");
            }
            String mime = AgvnHtmlFiles.mimeType(urlPath);
            return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, in);
        } catch (IOException e) {
            return AgvnHtmlFiles.blocked();
        }
    }

    /** The file at {@code urlPath}, or null when there is none. */
    InputStream open(String urlPath) throws IOException {
        File f = file(urlPath), archive = f != null ? AgvnAsar.archiveOf(f) : null;
        AgvnAsar asar = archive != null ? AgvnAsar.of(archive) : null;
        if (asar != null) {
            String real = asar.find(AgvnAsar.pathIn(archive, f));
            return real != null ? asar.open(real) : null;
        }
        return f != null && f.isFile() ? new FileInputStream(f) : null;
    }

    /** "stat" or "list" ({@code op}) of {@code urlPath}, as {@link AgvnHtmlFs} answers; null when it is not there. */
    String json(String op, String urlPath) {
        File f = file(urlPath), archive = f != null ? AgvnAsar.archiveOf(f) : null;
        AgvnAsar asar = archive != null ? AgvnAsar.of(archive) : null;
        if (f == null || op.isEmpty()) return null;
        boolean stat = op.equals("stat");
        if (asar == null && f.isFile()) return stat ? AgvnHtmlFs.stat(false, f.length(), f.lastModified()) : null;
        String inner = asar != null ? AgvnAsar.pathIn(archive, f) : "", real = asar != null ? asar.find(inner) : null;
        if (real != null) return stat ? AgvnHtmlFs.stat(false, asar.size(real), archive.lastModified()) : null;
        Set<String> dirs = new HashSet<>();
        List<String> names = asar != null ? asar.children(inner, dirs) : null;
        File[] files = asar == null ? f.listFiles() : null;
        if (files != null) for (File child : files) if (child.isDirectory()) dirs.add(child.getName());
        if (files != null) names = Arrays.asList(f.list());
        if (names == null) return null;
        return stat ? AgvnHtmlFs.stat(true, 0, (asar != null ? archive : f).lastModified()) : AgvnHtmlFs.list(names, dirs);
    }

    /** The file or folder of {@code urlPath}, a path in an app.asar as it is; null for one that is not there. */
    private File file(String urlPath) {
        String rest = urlPath.substring(PREFIX.length());
        File found = AgvnHtmlFs.walk(gameDir, rest);
        if (found != null) return found;
        String path = AgvnHtmlFiles.decode(rest).replace('\\', '/');
        File inside = new File(gameDir, path);
        return !(path + "/").contains("/../") && AgvnAsar.archiveOf(inside) != null ? inside : null;
    }
}
