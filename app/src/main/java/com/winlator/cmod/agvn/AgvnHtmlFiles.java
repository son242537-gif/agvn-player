/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.WebResourceResponse;

import com.winlator.cmod.core.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serves a web game's files to the WebView. Games made on Windows often name files with the wrong upper/lower case
 * ("Actor1.png" vs "actor1.png"), which Windows ignores but Android does not, so a missing file is looked up again
 * ignoring case. A sound or video asked for in a format the game does not ship is served in the one it does
 * ({@link #sibling}). Nothing outside the game folder (an MV game's www/ and the one above it) is ever served.
 */
public final class AgvnHtmlFiles {
    private static final Map<String, String> MIME = new HashMap<>();
    /** Served from the app, not the game folder. */
    public static final String COMPAT_PATH = "/__agvn/compat.js";
    /** What {@link #inject} looks for: a comment, which it passes over, the doctype (1), the head (2), a script (3). */
    private static final Pattern PLACE = Pattern.compile("<!--.*?-->|(<!doctype[^>]*>)|(<head(?:\\s[^>]*)?>)|(<script)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    /** 1x1 fully transparent PNG. */
    static final byte[] TRANSPARENT_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=");
    /** With the page's limit on connections ({@link AgvnHtmlResponse#CSP}). */
    private static final Map<String, String> CORS = AgvnHtmlResponse.HEADERS;
    /**
     * Formats RPG Maker picks between: .m4a/.mp4 on a phone, .ogg/.webm on a PC; encrypted .rpgmvm/.rpgmvo (MV) or with
     * a trailing "_" (MZ). A game ships one of each pair, and the browser tells the formats apart by their content.
     */
    private static final String[][] SIBLINGS = {{".m4a", ".ogg"}, {".rpgmvm", ".rpgmvo"}, {".m4a_", ".ogg_"}, {".mp4", ".webm"}};

    static {
        String[][] types = {
                {"html", "text/html"}, {"htm", "text/html"}, {"js", "application/javascript"}, {"mjs", "application/javascript"},
                {"json", "application/json"}, {"css", "text/css"}, {"txt", "text/plain"}, {"xml", "text/xml"},
                {"ks", "text/plain"}, {"tjs", "text/plain"}, {"csv", "text/csv"}, {"svg", "image/svg+xml"},
                {"png", "image/png"}, {"jpg", "image/jpeg"}, {"jpeg", "image/jpeg"}, {"gif", "image/gif"},
                {"webp", "image/webp"}, {"bmp", "image/bmp"}, {"ico", "image/x-icon"},
                {"ogg", "audio/ogg"}, {"m4a", "audio/mp4"}, {"mp3", "audio/mpeg"}, {"wav", "audio/wav"},
                {"opus", "audio/ogg"}, {"mp4", "video/mp4"}, {"webm", "video/webm"}, {"ogv", "video/ogg"},
                {"woff", "font/woff"}, {"woff2", "font/woff2"}, {"ttf", "font/ttf"}, {"otf", "font/otf"},
                {"wasm", "application/wasm"}};
        for (String[] t : types) MIME.put(t[0], t[1]);
    }

    private AgvnHtmlFiles() {}

    /**
     * The response for URL path {@code urlPath}: the game file (index.html and page {@code entry}, the game's first or
     * the one {@link AgvnHtmlPages} names, with {@code compatJs} loaded first, see assets/agvn/html-compat.js), a
     * transparent picture for a missing .png so the game does not stop (also for a missing or broken encrypted one,
     * {@link AgvnHtmlStandIn}, whose plain file goes instead when the game has it), told to {@code standIn}, or 404,
     * told to {@code missing} (a font, a data file, a sound...). Either may be null. An encrypted picture made with
     * another key than the game's goes out as the game's key opens it ({@link AgvnHtmlWrongKey}).
     */
    public static WebResourceResponse serve(File root, String entry, String urlPath, String compatJs, Consumer<String> standIn,
                                            Consumer<String> missing) {
        return serve(root, entry, urlPath, compatJs, standIn, missing, false);
    }

    /** As above; {@code tried}: a plugin asks, not the engine ({@link AgvnHtmlStandIn#tried}), see {@link #shownEmpty}. */
    static WebResourceResponse serve(File root, String entry, String urlPath, String compatJs, Consumer<String> standIn,
                                     Consumer<String> missing, boolean tried) {
        if (COMPAT_PATH.equals(urlPath) && compatJs != null)
            return text("application/javascript", compatJs);
        File file = fileFor(root, urlPath);
        byte[] plain = AgvnHtmlStandIn.plainFor(root, urlPath, file); // its plain file, encrypted for the engine
        byte[] empty = plain == null ? AgvnHtmlStandIn.bytesFor(root, urlPath, file, TRANSPARENT_PNG) : null;
        if (empty != null) {
            String why = AgvnHtmlStandIn.why(root, urlPath, file);
            Log.w("AGVN", "HTML game picture " + why + (tried ? ", tried by a plugin: " : ", shown empty: ") + urlPath);
            return shownEmpty("application/octet-stream", empty, decode(urlPath) + " (" + why + ")", standIn, tried);
        }
        if (plain != null) return new WebResourceResponse("application/octet-stream", null, 200, "OK", CORS, new ByteArrayInputStream(plain));
        if (AgvnHtmlStandIn.shortSound(urlPath, file)) { // too short to decrypt: a missing sound, which the game skips
            String why = AgvnHtmlStandIn.why(root, urlPath, file);
            Log.w("AGVN", "HTML game sound " + why + ", served as missing: " + urlPath);
            if (missing != null) missing.accept(decode(urlPath) + " (" + why + ")");
            return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", CORS, empty());
        }
        byte[] clear = file == null ? AgvnHtmlStandIn.decryptedFor(root, urlPath) : null; // its encrypted file, made plain
        if (file == null && clear == null) clear = AgvnHtmlStamp.bytesFor(root, urlPath); // a plugin's list of the game's files
        if (clear != null) return new WebResourceResponse(mimeType(urlPath), null, 200, "OK", CORS, new ByteArrayInputStream(clear));
        WebResourceResponse unpacked = AgvnHtmlGzip.serve(root, urlPath, file);
        if (unpacked != null) return unpacked;
        if (file == null) {
            String why = AgvnHtmlStandIn.why(root, urlPath, null);
            Log.w("AGVN", "HTML game file missing: " + urlPath + " (" + why + ")");
            if (urlPath != null && urlPath.toLowerCase(Locale.ROOT).endsWith(".png"))
                return shownEmpty("image/png", TRANSPARENT_PNG, decode(urlPath) + " (" + why + ")", standIn, tried);
            if (missing != null) missing.accept(decode(urlPath == null ? "" : urlPath) + " (" + why + ")");
            return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", CORS, empty());
        }
        String mime = mimeType(file.getName());
        boolean page = compatJs != null && (file.getName().equalsIgnoreCase("index.html") || file.getName().equalsIgnoreCase(entry));
        boolean large = page && file.length() > AgvnHtmlAsar.MAX_PAGE; // a story kept in one file, its pictures too
        if (!large && (page || AgvnHtmlResponse.checked(mime, file.length()))) { // read whole: UTF-8 or not, and the page's script
            byte[] bytes = FileUtils.read(file);
            if (bytes != null) return AgvnHtmlResponse.text(mime, page ? AgvnHtmlViewport.screenWide(root, bytes) : bytes, page);
        }
        try {
            if (large) return AgvnHtmlResponse.largePage(mime, new java.io.FileInputStream(file));
            return AgvnHtmlResponse.file(mime, isText(mime) ? "UTF-8" : null, AgvnHtmlWrongKey.open(root, urlPath, file, standIn));
        } catch (IOException e) {
            return blocked();
        }
    }

    /**
     * The empty picture {@code png} for one that the game lacks ({@code item}: its name and why). To a plugin that asks
     * by itself ({@code tried}) it comes with 404: one that tries names, "pose-1.png" and when there is none "pose.png",
     * took the empty one for the picture, and a figure was gone (RPG Maker MZ, 26/12/2026); one that does not look at the
     * status goes on with the empty one, as before. A name that is only tried is no file the game lacks, so it is not
     * told, but for a system picture, whose loss the player sees.
     */
    static WebResourceResponse shownEmpty(String mime, byte[] png, String item, Consumer<String> standIn, boolean tried) {
        if (standIn != null && (!tried || AgvnHtmlStandIn.systemPicture(item))) standIn.accept(item);
        return new WebResourceResponse(mime, null, tried ? 404 : 200, tried ? "Not Found" : "OK", CORS, new ByteArrayInputStream(png));
    }

    /**
     * {@code urlPath} without a first folder named as {@code root} itself, which {@code root} does not hold: "/www/img/a.png"
     * for a game whose root is its www folder. RPG Maker MV plugins find the game's folder from the page's address
     * (location.pathname.replace(/(\/www|)\/[^\/]*$/, '/www/')), which in "Chạy nhẹ" gives "/www/" for the root, and
     * SRD_PreloaderCore's image folders were not found (0.1.93, 14/11/2026). Null when there is no such folder in it.
     */
    static String withoutRootName(File root, String urlPath) {
        if (urlPath == null) return null;
        String path = urlPath.startsWith("/") ? urlPath.substring(1) : urlPath;
        int slash = path.indexOf('/');
        String first = decode(slash < 0 ? path : path.substring(0, slash));
        if (!first.equalsIgnoreCase(root.getName()) || new File(root, first).exists()) return null;
        return slash < 0 ? "/" : path.substring(slash);
    }

    /** The file for {@code urlPath}, else in its other format ({@link #sibling}), else in {@link AgvnNwjsGame#appDir}. */
    static File fileFor(File root, String urlPath) {
        File file = resolve(root, urlPath);
        if (file != null) return file;
        String inRoot = withoutRootName(root, urlPath);
        if (inRoot != null && (file = resolve(root, inRoot)) != null) return file;
        String other = sibling(urlPath);
        file = other != null ? resolve(root, other) : null;
        File app = file == null ? AgvnNwjsGame.appDir(root) : null;
        return app != null ? resolve(app, urlPath) : file;
    }

    /** {@code urlPath} with the other extension of its format pair ("/audio/a.m4a" -> "/audio/a.ogg"), or null. */
    static String sibling(String urlPath) {
        if (urlPath == null) return null;
        String lower = urlPath.toLowerCase(Locale.ROOT);
        for (String[] pair : SIBLINGS) {
            for (int i = 0; i < 2; i++) {
                if (lower.endsWith(pair[i])) return urlPath.substring(0, urlPath.length() - pair[i].length()) + pair[1 - i];
            }
        }
        return null;
    }

    /**
     * {@code html} with the compatibility script as the very first script, before the engine's: at the start of its
     * &lt;head&gt;, or before a script that comes sooner. A page with neither keeps its &lt;!doctype&gt; first: with
     * anything but a comment before it, the browser lays the page out in its quirks mode.
     */
    static String inject(String html) {
        int at = html.startsWith("\uFEFF") ? 1 : 0; // after a byte order mark, which counts only as the first bytes
        Matcher m = PLACE.matcher(html);
        while (m.find()) {
            if (m.group(1) != null) at = m.end();
            else if (m.group(2) != null || m.group(3) != null) {
                at = m.group(2) != null ? m.end() : m.start();
                break;
            }
        }
        return html.substring(0, at) + "<script src=\"" + COMPAT_PATH + "\"></script>" + html.substring(at);
    }

    private static WebResourceResponse text(String mime, String body) {
        WebResourceResponse r = new WebResourceResponse(mime, "UTF-8",
                new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        r.setResponseHeaders(CORS);
        return r;
    }

    public static WebResourceResponse blocked() {
        return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", Collections.emptyMap(), empty());
    }

    private static InputStream empty() {
        return new ByteArrayInputStream(new byte[0]);
    }

    /** MIME type by extension; RPG Maker's encrypted .rpgmvp/.rpgmvo/.png_ files are plain bytes. */
    public static String mimeType(String name) {
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String type = MIME.get(ext);
        return type != null ? type : "application/octet-stream";
    }

    public static boolean isText(String mimeType) {
        return mimeType.startsWith("text/") || mimeType.equals("application/javascript") || mimeType.equals("application/json")
                || mimeType.equals("image/svg+xml");
    }

    /**
     * A HEAD for URL path {@code urlPath}, which html-compat.js sends for fs.existsSync: 200 when the game has the file
     * (its other format of a pair, or its encrypted form, included), else 404. Never the empty picture a GET of a
     * missing .png gets: a mod that used its own picture when mods/X/img/a.png existed took every picture from its
     * folder, all 1×1, and the screen went black with no error (RPG Maker MV, 0.1.77, 06/11/2026).
     */
    public static WebResourceResponse head(File root, String urlPath) {
        File file = fileFor(root, urlPath);
        boolean there = file != null && !AgvnHtmlStandIn.shortSound(urlPath, file)
                || AgvnHtmlStandIn.plainFor(root, urlPath, file) != null;
        return new WebResourceResponse(there ? mimeType(urlPath == null ? "" : urlPath) : "text/plain", null,
                there ? 200 : 404, there ? "OK" : "Not Found", CORS, empty());
    }

    /**
     * The file for URL path {@code urlPath} ("/img/a%20b.png") under {@code root}, or null. A path that ends with "/"
     * is a folder's: its index.html, as a web server gives it (a game of several pages, each in its folder, got 404 for
     * all but the first, 10/12/2026).
     */
    public static File resolve(File root, String urlPath) {
        String path = decode(urlPath == null ? "" : urlPath);
        File page = path.isEmpty() || path.endsWith("/") ? under(root, path + "/index.html") : null;
        return page != null ? page : under(root, path);
    }

    private static File under(File root, String path) {
        File current = root;
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) return null;
            File exact = new File(current, part);
            if (exact.exists()) {
                current = exact;
                continue;
            }
            current = ignoringCase(current, part);
            if (current == null) return null;
        }
        return current.isFile() ? current : null;
    }

    private static File ignoringCase(File dir, String name) {
        File[] children = dir.listFiles();
        if (children == null) return null;
        for (File c : children) if (c.getName().equalsIgnoreCase(name)) return c;
        return null;
    }

    /**
     * URL path {@code path} as the file name it stands for ("/img/a%20b.png" -> "/img/a b.png"; "+" stays "+").
     * A "%" that is no escape stays a "%": a file named "RUN%(8).png" beside a folder with a space or a Vietnamese
     * name came out with nothing decoded at all (URLDecoder refuses the whole path), and was not found. GameNative
     * met such names in OMORI (url-sanitize.js, read 15/12/2026).
     */
    static String decode(String path) {
        byte[] in = path.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(in.length);
        for (int i = 0; i < in.length; i++) {
            int hi = i + 2 < in.length && in[i] == '%' ? Character.digit(in[i + 1], 16) : -1;
            int lo = hi >= 0 ? Character.digit(in[i + 2], 16) : -1;
            if (lo >= 0) {
                out.write(hi << 4 | lo);
                i += 2;
            } else {
                out.write(in[i]);
            }
        }
        return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }
}
