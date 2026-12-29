/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A web game made of several pages: what {@link AgvnHtmlActivity} settles for a request that opens one, before the file
 * is served.
 *
 * <p>"/x", a folder with a page of its own (x/index.html), goes to "/x/", as a web server sends it there: the page's
 * own addresses start from its folder. An Electron game whose main script served its pages that way went white at each
 * move between them (10/12/2026). WebResourceResponse refuses every 3xx, so the answer is a page that goes on by
 * itself. "/x/" is that folder's page ({@link AgvnHtmlFiles#resolve}).
 *
 * <p>Every page of an NW.js or Electron game gets html-compat.js: on a PC require, process and nw are there on each of
 * them. Only the page the game starts on and the ones named index.html got it, so a game that goes on to game.html
 * missed them from there on. So does every page of a plain web game, whose saves (html-store.js) and way to the network
 * (html-offline.js) are each page's. An RPG Maker or Tyrano game is one page, and stays as it was.
 *
 * <p>Only where a page opens, in the window or in a frame: a page that a script reads as text stays as the game has it,
 * and a folder that fs asks for is no file. Pure Java but the answer.
 */
final class AgvnHtmlPages {
    /** To the same address with "/" after its path, "?…" and "#…" kept; the way back does not come through it. */
    static final String TO_FOLDER = "<!DOCTYPE html><meta charset=\"utf-8\"><script>var u = new URL(location.href);"
            + " u.pathname += '/'; location.replace(u.href);</script>";
    /** Files that tell an RPG Maker MV, an MZ and a Tyrano game, in a folder or in app.asar. */
    private static final String[] ONE_PAGE = {"/js/rpg_core.js", "/js/rmmz_core.js", "/tyrano/tyrano.js",
            "/data/system/Config.tjs"};

    private final File root;
    private final AgvnHtmlAsar asar;
    private final boolean every;

    /** {@code asar}: the archive the page is in, or null for one in {@code root}; {@code every}: no RPG Maker game. */
    AgvnHtmlPages(File root, AgvnHtmlAsar asar, boolean every) {
        this.root = root;
        this.asar = asar;
        this.every = every;
    }

    /** True for a request that opens a page: the window's, or a frame's, which takes XHTML as no script's does. */
    static boolean opens(boolean mainFrame, Map<String, String> headers) {
        if (mainFrame || headers == null) return mainFrame;
        for (Map.Entry<String, String> h : headers.entrySet()) {
            if (!"Accept".equalsIgnoreCase(h.getKey())) continue;
            return h.getValue() != null && h.getValue().contains("application/xhtml+xml");
        }
        return false;
    }

    /** True when URL path {@code path}, opened as a page, is a folder with an index.html: {@link #toFolder} answers. */
    boolean folder(String path) {
        return path != null && !path.endsWith("/") && size(path) < 0 && size(path + "/") >= 0;
    }

    static WebResourceResponse toFolder() {
        byte[] page = TO_FOLDER.getBytes(StandardCharsets.UTF_8);
        return AgvnHtmlResponse.file("text/html", "UTF-8", new ByteArrayInputStream(page));
    }

    /**
     * The name of the page that gets html-compat.js when {@code path} opens: its own where every page gets it, else
     * {@code first}, the page the game starts on. A page too large to be read whole is served as it was.
     */
    String compatPage(String path, String first) {
        String name = AgvnHtmlFiles.decode(path == null ? "" : path);
        name = name.substring(name.lastIndexOf('/') + 1);
        if (!every || name.equalsIgnoreCase(first) || !AgvnHtmlFiles.mimeType(name).equals("text/html")
                || size(path) > AgvnHtmlAsar.MAX_PAGE) return first;
        for (String file : ONE_PAGE) if (size(file) >= 0) return first;
        return name;
    }

    /** The length of the game's file for URL path {@code path}, or -1 when it has none. */
    private long size(String path) {
        if (asar != null) return asar.size(path);
        File file = AgvnHtmlFiles.fileFor(root, path);
        return file != null ? file.length() : -1;
    }
}
