/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Memory shared between threads (SharedArrayBuffer), for a game made for several of them: Godot 4.0 to 4.2, a later one
 * exported with "Thread Support". The browser gives it only to a page that shuts itself off from other sites' pages, by a
 * header of its web server; without it such a game stops at "features required ... are missing". Here the app is the web
 * server: a page that asks for it gets the header, on all of its answers, for its workers too, and any other game is
 * answered as before. A WebView has one more lock, which the app has to open (setCrossOriginIsolatedAllowlist of
 * androidx.webkit 1.18, not in the app yet): until then the header changes nothing there.
 */
final class AgvnHtmlThreads {
    private static final String HEADER = "Document-Isolation-Policy", VALUE = "isolate-and-credentialless";
    /** What says so in a page: Godot 4.3 or later, Godot 4.0 to 4.2 (it asks for all, always), a script that isolates it. */
    private static final Pattern NEEDS = Pattern.compile(
            "GODOT_THREADS_ENABLED\\s*=\\s*true|getMissingFeatures\\(\\s*\\)|coi-serviceworker");

    private final File index;
    private final AgvnHtmlAsar asar;
    private Boolean needed;

    /** For the game that starts at {@code index}, in the archive {@code asar} or, when that is null, in a folder. */
    AgvnHtmlThreads(File index, AgvnHtmlAsar asar) {
        this.index = index;
        this.asar = asar;
    }

    static boolean needed(String page) {
        return NEEDS.matcher(page).find();
    }

    /** {@code answer} with the header, when the game needs it. */
    WebResourceResponse with(WebResourceResponse answer) {
        if (answer == null || !needed()) return answer;
        Map<String, String> headers = new HashMap<>();
        if (answer.getResponseHeaders() != null) headers.putAll(answer.getResponseHeaders());
        headers.put(HEADER, VALUE);
        answer.setResponseHeaders(headers);
        return answer;
    }

    /** Read from the game's first page at its first request, on the page's thread. */
    synchronized boolean needed() {
        if (needed != null) return needed;
        byte[] start = new byte[AgvnHtmlViewport.HEAD];
        int n = 0;
        try (InputStream in = asar != null ? asar.open("/" + index.getName().replace("%", "%25")) : new FileInputStream(index)) {
            for (int r; n < start.length && (r = in.read(start, n, start.length - n)) > 0; ) n += r;
        } catch (IOException e) { /* the page then fails by itself */ }
        return needed = needed(new String(start, 0, n, StandardCharsets.UTF_8));
    }
}
