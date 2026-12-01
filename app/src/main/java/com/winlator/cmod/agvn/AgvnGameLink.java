/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A link to a game's archive that the app can download itself (maintainer's decision, 01/12/2026): agvn.io lists
 * each game's files on other hosts, and of those only Pixeldrain says a file's size and SHA-256 and lets a download
 * that was cut off go on. The player gives the link (shares it from the browser, or pastes it); links to the other
 * hosts stay with the browser. Pure Java.
 */
final class AgvnGameLink {
    /** What a text the player gave holds. */
    enum Kind { FILE, LIST, OTHER, NONE }

    static final String HOST = "pixeldrain.com";
    private static final Pattern FILE = Pattern.compile(
            "(?i)https?://(?:www\\.)?pixeldrain\\.com/(?:u|api/file)/([A-Za-z0-9_-]{4,40})(?![A-Za-z0-9_-])");
    private static final Pattern LIST = Pattern.compile("(?i)https?://(?:www\\.)?pixeldrain\\.com/(?:l|d)/");
    private static final Pattern ANY = Pattern.compile("(?i)https?://[^\\s]+");

    final String id;

    private AgvnGameLink(String id) {
        this.id = id;
    }

    /** The first file link in {@code text} (a shared text is often a title, then the address); null for none. */
    static AgvnGameLink find(String text) {
        Matcher m = FILE.matcher(text == null ? "" : text);
        return m.find() ? new AgvnGameLink(m.group(1)) : null;
    }

    static Kind kind(String text) {
        String s = text == null ? "" : text;
        if (FILE.matcher(s).find()) return Kind.FILE;
        if (LIST.matcher(s).find()) return Kind.LIST;
        return ANY.matcher(s).find() ? Kind.OTHER : Kind.NONE;
    }

    /** The file's page, as the player sees it in the browser. */
    String page() {
        return "https://" + HOST + "/u/" + id;
    }

    /** The file itself; its facts are at this address plus "/info". */
    String api() {
        return "https://" + HOST + "/api/file/" + id;
    }

    /** What the host says about a file. */
    static final class Info {
        String name = "";
        long size;
        /** Lower-case hex; empty when the host did not say. */
        String sha256 = "";
        /** Empty: the file can be downloaded at once. Else the host's word for why not (a captcha, mostly). */
        String availability = "";
        /** Bytes a second the host allows this download; 0 for no limit. */
        long speedLimit;
    }

    /** Reads the host's answer about a file; throws when it is not one. */
    static Info info(String json) throws IOException {
        Map<String, String> f = fields(json);
        if (!"true".equals(f.get("success")) && !f.containsKey("size")) throw new IOException("not a file's facts");
        Info info = new Info();
        info.name = text(f.get("name"));
        info.size = number(f.get("size"));
        info.sha256 = text(f.get("hash_sha256")).toLowerCase(Locale.ROOT);
        if (!info.sha256.matches("[0-9a-f]{64}")) info.sha256 = "";
        info.availability = text(f.get("availability"));
        if (info.availability.isEmpty() && "false".equals(f.get("can_download"))) info.availability = "refused";
        info.speedLimit = Math.max(0, number(f.get("download_speed_limit")));
        if (info.size <= 0 || info.name.isEmpty()) throw new IOException("a file without a name or a size");
        return info;
    }

    /** The host's word for a refusal ({"success":false,"value":"not_found"}); empty when the text has none. */
    static String refusal(String json) {
        try {
            return text(fields(json).get("value"));
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    /**
     * The members of the JSON object {@code json}, each value as written (a string still in its quotes, with its
     * escapes). Objects and arrays inside are kept whole; nothing in them is read.
     */
    static Map<String, String> fields(String json) throws IOException {
        Map<String, String> out = new HashMap<>();
        String s = json == null ? "" : json.trim();
        if (!s.startsWith("{")) throw new IOException("not a JSON object");
        int i = 1;
        while (i < s.length()) {
            i = skip(s, i, " \t\r\n,");
            if (i >= s.length() || s.charAt(i) == '}') break;
            int keyEnd = value(s, i);
            String key = text(s.substring(i, keyEnd));
            i = skip(s, keyEnd, " \t\r\n:");
            int end = value(s, i);
            if (end <= i) throw new IOException("JSON cut off at " + i);
            out.put(key, s.substring(i, end));
            i = end;
        }
        return out;
    }

    private static int skip(String s, int i, String chars) {
        while (i < s.length() && chars.indexOf(s.charAt(i)) >= 0) i++;
        return i;
    }

    /** The end of the JSON value that starts at {@code i}. */
    private static int value(String s, int i) {
        int depth = 0;
        boolean quoted = false;
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                if (c == '\\') i++;
                else if (c == '"') quoted = false;
                if (!quoted && depth == 0) return i + 1;
            } else if (c == '"') {
                quoted = true;
            } else if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                if (depth == 0) return i;
                if (--depth == 0) return i + 1;
            } else if (depth == 0 && (c == ',' || c == ' ' || c == '\n' || c == '\r' || c == '\t')) {
                return i;
            }
        }
        return Math.min(i, s.length());
    }

    /** A JSON string's text; empty for anything else. */
    static String text(String raw) {
        if (raw == null || raw.length() < 2 || raw.charAt(0) != '"') return "";
        StringBuilder out = new StringBuilder();
        for (int i = 1; i < raw.length() - 1; i++) {
            char c = raw.charAt(i);
            if (c != '\\' || i + 1 >= raw.length() - 1) {
                out.append(c);
                continue;
            }
            char e = raw.charAt(++i);
            if (e == 'u' && i + 4 < raw.length()) {
                try {
                    out.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                } catch (NumberFormatException bad) {
                    out.append('?');
                }
                i += 4;
            } else {
                out.append(e == 'n' ? '\n' : e == 't' ? '\t' : e == 'r' ? '\r' : e == 'b' || e == 'f' ? ' ' : e);
            }
        }
        return out.toString();
    }

    private static long number(String raw) {
        try {
            return raw == null ? 0 : Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * The name the file gets in Download: the host's name without what a folder's name cannot hold, so that it
     * cannot leave the folder either. The ending stays: the app tells an archive's kind by it.
     */
    static String fileName(String name) {
        String s = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        while (s.startsWith(".")) s = s.substring(1);
        if (s.length() > 120) s = s.substring(0, 60) + s.substring(s.length() - 60);
        return s.isEmpty() ? "game" : s;
    }
}
