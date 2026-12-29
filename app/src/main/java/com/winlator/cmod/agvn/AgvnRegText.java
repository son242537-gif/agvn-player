/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.Locale;

/**
 * Text of a Wine registry file (system.reg, user.reg) as Wine itself writes it: dump_strW in its server/unicode.c. A
 * character past ASCII is an escape there ({@code \x30bb}). A key the app wrote with the character itself stood beside
 * Wine's own key of that name, and was not found again to change or remove it.
 */
public final class AgvnRegText {
    /** From 1601, where the times in the registry start, to 1970. */
    static final long TO_1970_MS = 11_644_473_600_000L;

    private AgvnRegText() {}

    /** The line that says a key was written at {@code ms}: counted from 1601, in steps of 100 ns. */
    public static String time(long ms) {
        return "#time=" + Long.toHexString((ms + TO_1970_MS) * 10_000);
    }

    /** {@code key} (Software\Studio\Game) as it stands between its brackets. */
    public static String key(String key) {
        return ascii(key.replaceAll("[\\\\\\[\\]]", "\\\\$0"));
    }

    /** {@code text} with escapes past ASCII: of four digits where the next character would be read as one more. */
    public static String ascii(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i), next = i + 1 < text.length() ? text.charAt(i + 1) : ' ';
            boolean digit = next < 128 && Character.digit(next, 16) >= 0;
            if (c < 128) out.append(c);
            else out.append(String.format(Locale.ROOT, digit ? "\\x%04x" : "\\x%x", (int) c));
        }
        return out.toString();
    }

    /** The other way round, for a value: without the escapes of quotes, backslashes and characters past ASCII. */
    public static String plain(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i), next = i + 1 < text.length() ? text.charAt(i + 1) : ' ';
            int end = i + 2;
            while (next == 'x' && end < text.length() && end < i + 6 && Character.digit(text.charAt(end), 16) >= 0) end++;
            if (c != '\\' || next != '\\' && next != '"' && end == i + 2) {
                out.append(c);
                continue;
            }
            out.append(next == 'x' ? (char) Integer.parseInt(text.substring(i + 2, end), 16) : next);
            i = end - 1;
        }
        return out.toString();
    }
}
