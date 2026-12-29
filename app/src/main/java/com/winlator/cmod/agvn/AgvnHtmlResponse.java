/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How "Chạy nhẹ" answers the page for a file of the game ({@link AgvnHtmlFiles}, {@link AgvnHtmlAsar}; audit of
 * 20/11/2026). Its headers: the page may open no connection WebView does not show the app first. A file is
 * always answered whole: WebView does a Range request's part itself ({@link #file}). The charset of a page, script or style sheet: none for one that is not UTF-8. Pure Java but the response.
 */
final class AgvnHtmlResponse {
    /**
     * WebView asks the app (shouldInterceptRequest) about every http(s) request, and the app answers from the game folder
     * or refuses; it does not ask about a WebSocket, which went straight to the network. This lets the page connect only
     * where the app is asked: http(s) addresses, its own host's too, and the page's own data. No 'self', which would allow
     * a WebSocket to that host. Nothing else is restricted (inline scripts, eval, pictures and sound from anywhere stay as
     * they were). What no such rule reaches: assets/agvn/html-offline.js.
     */
    static final String CSP = "connect-src data: blob: http: https:";
    /** On every answer: a script may be run as a worker, whose connections follow its own headers, not the page's. */
    static final Map<String, String> HEADERS;
    /** A page, script or style sheet up to this size is read whole to see whether it is UTF-8. */
    static final long MAX_CHECKED = 4 << 20;
    /** Of a page too large to be read whole, as much as is looked at: its charset, and the place of the app's script. */
    static final int START = 1 << 16;
    private static final Pattern CHARSET = Pattern.compile("charset\\s*=\\s*[\"']?\\s*([a-z0-9_.:-]+)");

    static {
        Map<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        h.put("Content-Security-Policy", CSP);
        HEADERS = Collections.unmodifiableMap(h);
    }

    private AgvnHtmlResponse() {}

    /**
     * The answer for a file read from {@code in} (at its first byte): always the whole file, 200, with no length and no
     * range of its own. WebView handles a Range request itself on the stream the app gives it: it skips to the first
     * byte asked and reads on, as it did before 0.1.99. From 0.1.99 to 0.1.103 the app answered a Range itself (206, a
     * stream already at the range's first byte, Content-Length and Content-Range): a video then failed to read
     * (PIPELINE_ERROR_READ) and a game whose title waits for one stood at "Now Loading" (Thiếu Nữ Tu Tiên Truyện,
     * RPG Maker MV, POCO, 22/11/2026).
     */
    static WebResourceResponse file(String mime, String encoding, InputStream in) {
        return new WebResourceResponse(mime, encoding, 200, "OK", new HashMap<>(HEADERS), in);
    }

    /** True for a page, script or style sheet small enough to be read whole ({@link #charset}). */
    static boolean checked(String mime, long size) {
        return size <= MAX_CHECKED
                && (mime.equals("text/html") || mime.equals("application/javascript") || mime.equals("text/css"));
    }

    /**
     * The answer for a page, script or style sheet read whole; {@code page}: a page that gets html-compat.js
     * ({@link AgvnHtmlFiles#inject}), put in without changing any other byte.
     */
    static WebResourceResponse text(String mime, byte[] bytes, boolean page) {
        String charset = charset(mime, bytes);
        if (page) bytes = withCompat(bytes, charset);
        return file(mime, charset, new ByteArrayInputStream(bytes));
    }

    /**
     * As {@link #text} for a page too large for that, from {@code in} at its first byte: read whole it would stand in
     * memory several times over, and one read up to a limit ended there. Its charset is the one it names, as on a PC.
     */
    static WebResourceResponse largePage(String mime, InputStream in) throws IOException {
        byte[] start = new byte[START];
        new DataInputStream(in).readFully(start);
        return file(mime, named(start), largePage(start, in));
    }

    /** {@code start} with html-compat.js's tag, byte for byte (it may end inside a letter), then {@code rest} as it is. */
    static InputStream largePage(byte[] start, InputStream rest) throws IOException {
        byte[] first = withCompat(start, null);
        PushbackInputStream page = new PushbackInputStream(rest, first.length); // available(): all of it, for WebView
        page.unread(first);
        return page;
    }

    /**
     * The page {@code html} with html-compat.js's tag; one that is not UTF-8 ({@code charset} null) byte for byte, and
     * one saved as UTF-16 (Notepad's "Unicode"), which the browser knows by its first two bytes, in UTF-16.
     */
    static byte[] withCompat(byte[] html, String charset) {
        int mark = html.length > 1 ? (html[0] & 0xff) << 8 | html[1] & 0xff : 0;
        Charset as = mark == 0xfffe ? StandardCharsets.UTF_16LE : mark == 0xfeff ? StandardCharsets.UTF_16BE
                : charset == null ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_8;
        return AgvnHtmlFiles.inject(new String(html, as)).getBytes(as);
    }

    /**
     * The charset the answer names for {@code bytes}: "UTF-8", as every text file was served, or null (none named) for a
     * script or style sheet that is not UTF-8, which the browser then reads as its page is written, and for a page that
     * is not UTF-8 and names another charset itself (&lt;meta charset="Shift_JIS"&gt;). The browser replaced every letter
     * of such a game with "�". A page that names none keeps UTF-8: the browser would guess.
     */
    static String charset(String mime, byte[] bytes) {
        if (utf8(bytes)) return "UTF-8";
        return mime.equals("text/html") ? named(bytes) : null;
    }

    /** {@link #charset} of a page by what it names itself: null for another charset, else "UTF-8". */
    static String named(byte[] page) {
        String head = new String(page, 0, Math.min(page.length, 4096), StandardCharsets.ISO_8859_1)
                .toLowerCase(Locale.ROOT);
        Matcher m = CHARSET.matcher(head);
        return m.find() && !m.group(1).equals("utf-8") && !m.group(1).equals("utf8") ? null : "UTF-8";
    }

    static boolean utf8(byte[] bytes) {
        try {
            StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }
}
