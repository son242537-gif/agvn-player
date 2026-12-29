/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A film asked for from a place in its middle, answered 206 with that place named: what the player needs to jump to a
 * part it has not read yet. NO GAME GETS THIS: {@link AgvnHtmlResponse#file} answers every file whole, because 206 broke
 * films in 0.1.99 to 0.1.103. Only an address that ends with "?agvn-part=…" does, and only the test page of
 * tools/agvn/thu-phim asks so, to find out on a phone which of the two ways its WebView takes:
 *
 * <p>"cut": the stream starts at the byte asked for, as in 0.1.99. "whole": it starts at the file's first byte, and
 * WebView drops what comes before by itself (WebView 154 on a POCO F8 Pro did so in an app of our own, 26/09/2026,
 * and a stream cut by the app was cut a second time).
 */
final class AgvnHtmlFilm {
    static final String QUERY = "agvn-part=", WHOLE = "whole", CUT = "cut";
    private static final Pattern RANGE = Pattern.compile("bytes=(\\d{1,18})-(\\d{0,18})");

    private AgvnHtmlFilm() {}

    /** The answer for {@code urlPath} of the game in {@code root} asked with {@code query}; null for every other request. */
    static WebResourceResponse serve(File root, String urlPath, String query, Map<String, String> headers) {
        String how = query != null && query.startsWith(QUERY) ? query.substring(QUERY.length()) : "";
        File file = how.equals(WHOLE) || how.equals(CUT) ? AgvnHtmlFiles.resolve(root, urlPath) : null;
        if (file == null) return null;
        long[] part = part(headers, file.length());
        if (part == null) return null;
        Map<String, String> out = new HashMap<>(AgvnHtmlResponse.HEADERS);
        out.put("Accept-Ranges", "bytes");
        out.put("Content-Range", "bytes " + part[0] + "-" + part[1] + "/" + file.length());
        out.put("Content-Length", String.valueOf(part[1] - part[0] + 1));
        try {
            return new WebResourceResponse(AgvnHtmlFiles.mimeType(file.getName()), null, 206, "Partial Content", out,
                    stream(file, how.equals(CUT) ? part[0] : 0, part[1]));
        } catch (IOException e) {
            return null;
        }
    }

    /** The first and last byte that the Range of {@code headers} asks for; null without one the file has. */
    static long[] part(Map<String, String> headers, long size) {
        if (headers != null) for (Map.Entry<String, String> h : headers.entrySet()) {
            Matcher m = "Range".equalsIgnoreCase(h.getKey()) ? RANGE.matcher(h.getValue().trim()) : null;
            if (m == null || !m.matches()) continue;
            long from = Long.parseLong(m.group(1)), to = m.group(2).isEmpty() ? size - 1 : Math.min(size - 1, Long.parseLong(m.group(2)));
            return from <= to ? new long[]{from, to} : null;
        }
        return null;
    }

    /** {@code file} from byte {@code from} to byte {@code to}; available() tells what is left, by which WebView reckons. */
    static InputStream stream(File file, long from, long to) throws IOException {
        FileInputStream in = new FileInputStream(file);
        in.getChannel().position(from);
        return new FilterInputStream(in) {
            private long left = to - from + 1;

            @Override
            public int read() throws IOException {
                int b = left > 0 ? super.read() : -1;
                if (b >= 0) left--;
                return b;
            }

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                int n = left > 0 ? super.read(b, off, (int) Math.min(len, left)) : -1;
                if (n > 0) left -= n;
                return n;
            }

            @Override
            public long skip(long n) throws IOException {
                long done = super.skip(Math.max(0, Math.min(n, left)));
                left -= done;
                return done;
            }

            @Override
            public int available() {
                return (int) Math.min(left, Integer.MAX_VALUE);
            }

            @Override
            public boolean markSupported() {
                return false;
            }
        };
    }
}
