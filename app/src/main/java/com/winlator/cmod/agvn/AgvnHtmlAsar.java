/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Serves the page of an Electron game packed in app.asar ({@link AgvnElectronGame}) to "Chạy nhẹ", as
 * {@link AgvnHtmlFiles} serves a game folder: from the page's folder in the archive, names found ignoring case, the
 * game's pages with html-compat.js first, and nothing from outside the archive (app.asar.unpacked/ aside) but
 * resources/patch/: a file there wins over the archive's, as the main script of an Electron 44 game served them
 * (31/10/2026).
 */
final class AgvnHtmlAsar {
    /** A page up to this size is read whole; a larger one gets its script as it goes ({@link AgvnHtmlResponse#largePage}). */
    static final int MAX_PAGE = 16 << 20;
    private static final Map<String, String> CORS = AgvnHtmlResponse.HEADERS; // with the page's limit on connections

    private final AgvnAsar asar;
    /** The page's folder in the archive, "" or "web-desktop/". */
    private final String root;
    /** resources/patch/ beside the archive, or null. */
    private final File patch;
    /** What an RPG Maker game gets for a file that is missing or that its key does not open. */
    private final AgvnHtmlAsarStandIn standIns;

    private AgvnHtmlAsar(AgvnAsar asar, String root) {
        this.asar = asar;
        this.root = root;
        File dir = new File(asar.file.getParentFile(), "patch");
        patch = dir.isDirectory() ? dir : null;
        standIns = new AgvnHtmlAsarStandIn(this, asar.file.getPath() + "/" + root);
    }

    /** For a page inside an app.asar ({@code index}: "…/resources/app.asar/index.html"); null for any other page. */
    static AgvnHtmlAsar forPage(File index) {
        File archive = AgvnAsar.archiveOf(index);
        AgvnAsar asar = archive != null ? AgvnAsar.of(archive) : null;
        if (asar == null || asar.find(AgvnAsar.pathIn(archive, index)) == null) return null;
        String inner = AgvnAsar.pathIn(archive, index.getParentFile());
        return new AgvnHtmlAsar(asar, inner.isEmpty() ? "" : inner + "/");
    }

    /** The archive's path for URL path {@code urlPath} ("/res/a%20b.png"; for "/x/" x/index.html), or null for none. */
    String find(String urlPath) {
        String path = AgvnHtmlFiles.decode(urlPath == null ? "" : urlPath);
        String page = path.isEmpty() || path.endsWith("/") ? asar.find(root + path + "/index.html") : null;
        return page != null ? page : asar.find(root + path);
    }

    /** The length of the file for URL path {@code urlPath}, resources/patch/'s or the archive's; -1 for none. */
    long size(String urlPath) {
        File f = patched(urlPath);
        String real = f == null ? find(urlPath) : null;
        return f != null ? f.length() : real != null ? asar.length(real) : -1;
    }

    /** The file for URL path {@code urlPath}, as {@link #size} has it. */
    InputStream open(String urlPath) throws IOException {
        File f = patched(urlPath);
        String real = f == null ? find(urlPath) : null;
        if (f == null && real == null) throw new IOException("not there: " + urlPath);
        return f != null ? new java.io.FileInputStream(f) : asar.open(real);
    }

    /** The names in folder {@code dir} ("img/system") of the page's folder in the archive, or null when there is none. */
    java.util.List<String> names(String dir) {
        return asar.children(root + dir, new java.util.HashSet<>());
    }

    /** URL path {@code urlPath} ("/res/a%20b.png", still encoded) from resources/patch/, as the page's folder is there. */
    private String inPatch(String urlPath) {
        String path = urlPath == null || urlPath.equals("/") ? "" : urlPath.startsWith("/") ? urlPath.substring(1) : urlPath;
        return "/" + root + (path.isEmpty() ? "index.html" : path);
    }

    /** The file of resources/patch/ that stands for URL path {@code urlPath}, or null when it has none. */
    File patched(String urlPath) {
        File f = patch != null ? AgvnHtmlFiles.resolve(patch, inPatch(urlPath)) : null;
        return f != null && f.isFile() ? f : null;
    }

    /** As {@link AgvnHtmlFiles#head}: 200 when resources/patch/ or the archive has the file, else 404. */
    WebResourceResponse head(String urlPath) {
        return patched(urlPath) != null || find(urlPath) != null || standIns.has(urlPath) ? AgvnHtmlFs.json("") : AgvnHtmlFs.missing();
    }

    /** As {@link AgvnHtmlFs#serve}, from the page's folder in the archive and in resources/patch/. */
    WebResourceResponse fs(String urlPath) {
        String json = fsJson(urlPath);
        return json != null ? AgvnHtmlFs.json(json) : AgvnHtmlFs.missing();
    }

    /**
     * The answer of {@link #fs}, or null when neither has such a file or folder. It tells what {@link #serve} gives: of
     * a patched file its own size (it was the archive's, 12/2026), and in a folder the files resources/patch/ adds.
     */
    String fsJson(String urlPath) {
        String op = AgvnHtmlFs.op(urlPath), path = AgvnHtmlFs.path(urlPath);
        String inner = (root + AgvnHtmlFiles.decode(path).replaceAll("^/+", "")).replaceAll("/+$", "");
        File own = patch != null ? AgvnHtmlFs.walk(patch, "/" + root + path) : null;
        if (op.equals("stat")) {
            if (own != null && own.isFile()) return AgvnHtmlFs.stat(false, own.length(), own.lastModified());
            String real = asar.find(inner);
            if (real != null) return AgvnHtmlFs.stat(false, asar.size(real), asar.file.lastModified());
        }
        java.util.Set<String> dirs = new java.util.HashSet<>();
        java.util.List<String> names = op.isEmpty() ? null : asar.children(inner, dirs);
        File[] added = op.isEmpty() || own == null ? null : own.listFiles();
        if (names == null && added == null) return null;
        if (op.equals("stat")) return AgvnHtmlFs.stat(true, 0, asar.file.lastModified());
        java.util.Set<String> all = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER); // a name in both once
        if (names != null) all.addAll(names);
        if (added != null) for (File f : added) if (all.add(f.getName()) && f.isDirectory()) dirs.add(f.getName());
        return AgvnHtmlFs.list(all, dirs);
    }

    /**
     * As {@link AgvnHtmlFiles#serve}: the file, the
     * entry page with {@code compatJs}, what stands in for a picture ({@link AgvnHtmlAsarStandIn}), or 404 told to
     * {@code missing}.
     */
    WebResourceResponse serve(String urlPath, String entry, String compatJs, Consumer<String> standIn, Consumer<String> missing,
                              boolean tried) {
        if (AgvnHtmlFiles.COMPAT_PATH.equals(urlPath) && compatJs != null) return text("application/javascript", compatJs);
        WebResourceResponse instead = standIns.serve(urlPath, standIn, missing, tried);
        if (instead != null) return instead;
        if (patched(urlPath) != null) return AgvnHtmlFiles.serve(patch, entry, inPatch(urlPath), compatJs, null, missing);
        String real = find(urlPath);
        WebResourceResponse unpacked = unpacked(urlPath, real);
        if (unpacked != null) return unpacked;
        if (real == null) {
            Log.w("AGVN", "Electron game file missing: " + urlPath);
            if (missing != null) missing.accept(AgvnHtmlFiles.decode(urlPath == null ? "" : urlPath) + " (không có trong app.asar)");
            return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", CORS, new ByteArrayInputStream(new byte[0]));
        }
        String name = real.substring(real.lastIndexOf('/') + 1), mime = AgvnHtmlFiles.mimeType(name);
        boolean page = compatJs != null && (name.equalsIgnoreCase("index.html") || name.equalsIgnoreCase(entry));
        long length = asar.length(real);
        boolean large = page && length > MAX_PAGE;
        if (!large && (page || AgvnHtmlResponse.checked(mime, length))) { // read whole: UTF-8 or not, the page's script
            byte[] bytes = asar.bytes(real, MAX_PAGE);
            if (bytes != null) return AgvnHtmlResponse.text(mime, bytes, page);
        }
        try {
            InputStream in = asar.open(real);
            if (large) return AgvnHtmlResponse.largePage(mime, in);
            return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, in);
        } catch (IOException e) {
            return AgvnHtmlFiles.blocked();
        }
    }

    /** As {@link AgvnHtmlGzip#serve}, for the archive's file {@code real} (null for none) of URL path {@code urlPath}. */
    private WebResourceResponse unpacked(String urlPath, String real) {
        String packed = real != null ? real : find(urlPath + ".gz");
        if (packed == null || !AgvnHtmlGzip.packed(packed)) return null;
        int name = packed.lastIndexOf('/') + 1;
        if (real != null && !AgvnHtmlGzip.unity(real.substring(name), asar.children(real.substring(0, name), new java.util.HashSet<>())))
            return null;
        try {
            return AgvnHtmlGzip.answer(packed.substring(name), asar.open(packed), real == null);
        } catch (IOException e) {
            return null;
        }
    }

    private static WebResourceResponse text(String mime, String body) {
        return new WebResourceResponse(mime, "UTF-8", 200, "OK", CORS,
                new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }
}
