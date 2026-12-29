/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/**
 * Files a web game keeps packed as .gz for its web server to name so ("Content-Encoding: gzip") and the browser to
 * unpack. WebView unpacks nothing the app answers with, whatever the headers say, so the app does it: for the Build
 * folder of a game made with Unity 2020 or later, whose page asks for "x.wasm.gz" and means what is in it, and for a
 * file that is there only as .gz. Any other .gz goes out as it is, for a game that unpacks its own, and so do an older
 * Unity's .unityweb files, which its page unpacks. Brotli (.br) is left packed: nothing in the app opens it.
 */
final class AgvnHtmlGzip {
    private static final String END = ".gz";

    private AgvnHtmlGzip() {}

    /** The answer for URL path {@code urlPath}, whose file is {@code file} or null, out of a .gz; null for any other. */
    static WebResourceResponse serve(File root, String urlPath, File file) {
        if (urlPath == null) return null;
        File packed = file == null ? AgvnHtmlFiles.resolve(root, urlPath + END) : unity(file) ? file : null;
        try {
            return packed != null ? answer(packed.getName(), new FileInputStream(packed), file == null) : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean unity(File file) {
        if (!packed(file.getName())) return false;
        String[] names = file.getParentFile().list();
        return names != null && unity(file.getName(), Arrays.asList(names));
    }

    /** True for the .gz {@code name} in a folder of {@code names} with the loader of Unity 2020 or later. */
    static boolean unity(String name, Collection<String> names) {
        if (!packed(name) || names == null) return false;
        for (String n : names) if (n.toLowerCase(Locale.ROOT).endsWith(".loader.js")) return true;
        return false;
    }

    static boolean packed(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(END);
    }

    /**
     * What is in {@code in}, a file named {@code name}, by its name without ".gz". A file that was unpacked already and
     * kept that name goes out as it is; null for it when {@code only} a packed one will do.
     */
    static WebResourceResponse answer(String name, InputStream in, boolean only) throws IOException {
        PushbackInputStream file = new PushbackInputStream(in, 2); // available(): all of it, for WebView
        int first = file.read(), second = first < 0 ? -1 : file.read();
        if (second >= 0) file.unread(second);
        if (first >= 0) file.unread(first);
        boolean gzip = first == 0x1f && second == 0x8b;
        if (!gzip && only) {
            file.close();
            return null;
        }
        String mime = AgvnHtmlFiles.mimeType(name.substring(0, name.length() - END.length()));
        return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, gzip ? unpacked(file) : file);
    }

    /** What is in {@code packed}, read as it is asked for. */
    static InputStream unpacked(InputStream packed) throws IOException {
        return new FilterInputStream(new GZIPInputStream(packed, 1 << 16)) {
            @Override
            public int available() {
                return 0; // GZIPInputStream says 1, which WebView takes for the length; 0 is one it does not know
            }
        };
    }
}
