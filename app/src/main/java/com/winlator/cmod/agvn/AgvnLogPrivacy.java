/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * What a log package never holds: every file goes through {@link #copy} on its way into one, whoever wrote it (the
 * app, Wine, a game, the PC the game was made on). Left out: e-mail addresses, the phone's account names, IP and MAC
 * addresses, the sign-in part and the tokens of web addresses, and whose home folder a path is in. What repairs a game
 * stays: paths inside the game, versions ("31.0.15.123" is no address), error codes, the ports of the phone itself.
 *
 * Works on the bytes, whatever the text's encoding: the patterns are ASCII and name no class (\w, \s) that Android and
 * the JVM read differently above it. Pure Java.
 */
final class AgvnLogPrivacy {
    private static final int BLOCK = 256 << 10;
    private static final String NOT_IN_A_WORD = "(?<![A-Za-z0-9_.-])";
    private static final String OCTET = "(?:25[0-5]|2[0-4][0-9]|1[0-9][0-9]|[1-9]?[0-9])";
    private static final String IPV4 = "(?!127\\.|0\\.0\\.0\\.0|255\\.255\\.)" + OCTET + "(?:\\." + OCTET + "){3}";
    private static final String IPV4_END = "(?!\\.?[A-Za-z0-9_])";
    /** Users of Wine's and Windows' own: nobody's name. */
    private static final String NOBODY = "(?!(?:xuser[0-9-]*|steamuser|Public|Default(?: User)?|All Users)(?:[^A-Za-z0-9_-]|$))";
    private static final String FOLDER = "[^\\\\/:*?\"<>|\\r\\n\\t]{1,128}(?=[\\\\/])";

    private static final class Rule {
        /** Asked first: false for a line the pattern cannot match, which is nearly every line and saves nearly all the time. */
        final Predicate<String> may;
        final Pattern pattern;
        final String with;

        Rule(Predicate<String> may, String pattern, String with) {
            this.may = may;
            this.pattern = Pattern.compile("(?i)" + pattern);
            this.with = with;
        }

        String on(String line) {
            return may.test(line) ? pattern.matcher(line).replaceAll(with) : line;
        }
    }

    private static final Rule[] RULES = {
            // Android's own words for an account: a phone number, a name or an e-mail address
            new Rule(l -> l.contains("Account {"), "(Account \\{name=)[^,}\\r\\n]+", "$1<account>"),
            new Rule(l -> l.contains("://") && has(l, '@', 1), "(://)[^/@ \\t\\r\\n\"'<>]+@", "$1<login>@"),
            // not "button@2x.png", "loadPlugin@rmmz_core.js:12", "graphics.mapper@4.0-impl.so" nor a class of a program
            new Rule(l -> has(l, '@', 1) || l.contains("%40"), "[A-Za-z0-9_.+%-]{1,64}(?:@|%40)(?!(?:com|org|net|android|java)\\.)"
                    + "(?:[A-Za-z0-9-]{1,63}\\.){1,8}(?!(?:png|jpe?g|webp|gif|bmp|svg|js|mjs|json|css|html?|dll|exe|so|ogg|m4a|mp3"
                    + "|wav|mp4|webm|txt|log|xml|cs|cpp|cc?|hh?|py|rpyc?|rb|java|kt|lua)(?![A-Za-z0-9-]))"
                    + "[A-Za-z]{2,24}(?![A-Za-z0-9$-]|\\.[A-Za-z0-9])", "<email>"),
            new Rule(l -> has(l, '=', 1), "([?&#;](?:[A-Za-z0-9_.-]{0,40}(?:token|secret|signature|password|passwd|api[_-]?key"
                    + "|session|auth(?!or))[A-Za-z0-9_.-]{0,20}|key|sig|pwd|pass|sid)=)[^&#; \\t\\r\\n\"'<>]+", "$1<token>"),
            new Rule(l -> l.contains("code="), "([?&#;]code=)[^&#; \\t\\r\\n\"'<>]{12,}", "$1<token>"), // not "code=404"
            new Rule(l -> has(l, ':', 5), "(?<![A-Za-z0-9_:-])[0-9a-f]{2}(?::[0-9a-f]{2}){5}(?![A-Za-z0-9_:-])", "<mac>"),
            new Rule(l -> has(l, '-', 5), "(?<![A-Za-z0-9_:-])(?=[0-9-]*[a-f])[0-9a-f]{2}(?:-[0-9a-f]{2}){5}(?![A-Za-z0-9_:-])",
                    "<mac>"),
            // a network's or the phone's own IPv6 address, in full or with "::"
            new Rule(l -> l.contains("::") || has(l, ':', 7), "(?<![A-Za-z0-9_:.])(?=(?:[0-9a-f]{1,4}:){1,7}:|(?:[0-9a-f]{1,4}:){7})"
                    + "(?:fe[89ab][0-9a-f]|f[cd][0-9a-f]{2}|[23][0-9a-f]{3})(?:::?[0-9a-f]{1,4}){2,7}(?:::)?(?![A-Za-z0-9_:])", "<ip>"),
            // four numbers are most often a version: an address is one of a home network, one that has a port, or one a
            // word or a web address's start tells
            new Rule(AgvnLogPrivacy::fourNumbers, NOT_IN_A_WORD + "(?=192\\.168\\.|169\\.254\\.|172\\.(?:1[6-9]|2[0-9]|3[01])\\.)"
                    + IPV4 + IPV4_END, "<ip>"),
            new Rule(AgvnLogPrivacy::fourNumbers, NOT_IN_A_WORD + IPV4 + "(?=:[0-9]{2,5}(?![0-9A-Za-z]))", "<ip>"),
            new Rule(AgvnLogPrivacy::fourNumbers, "(//|@|(?<![A-Za-z])(?:ip|ipv4|inet|addr|address|host|hostname|peer|dns|gateway"
                    + "|proxy|connect(?:ed|ing)?(?: to| from)?)[ =:/\"'(\\[]{1,3})" + IPV4 + IPV4_END, "$1<ip>"),
            new Rule(l -> l.contains("sers") || l.contains("SERS") || l.contains("ettings"), "((?<![A-Za-z0-9])[A-Z]:[\\\\/]{1,4}"
                    + "(?:Users|Documents and Settings)[\\\\/]{1,4})" + NOBODY + "(?:" + FOLDER
                    + "|[^\\\\/:*?\"<>| ,;')\\]\\r\\n\\t]{1,128})", "$1<user>"),
            new Rule(l -> l.contains("/home/") || l.contains("/Users/"), "((?:(?<![A-Za-z0-9_.%/\\\\-])|(?<=file://))/(?:home|Users)/)"
                    + NOBODY + FOLDER, "$1<user>"),
    };

    private AgvnLogPrivacy() {}

    /** True when {@code line} has {@code c} at least {@code times} times. */
    private static boolean has(String line, char c, int times) {
        for (int at = line.indexOf(c); at >= 0; at = line.indexOf(c, at + 1)) if (--times == 0) return true;
        return false;
    }

    /** True when {@code line} has numbers with three dots between them. */
    private static boolean fourNumbers(String line) {
        int dots = 0;
        for (int at = line.indexOf('.'), last = at; at >= 0; last = at, at = line.indexOf('.', at + 1)) {
            boolean joined = at - last <= 4;
            for (int i = last + 1; joined && i < at; i++) joined = line.charAt(i) >= '0' && line.charAt(i) <= '9';
            dots = joined && at > last ? dots + 1 : 1;
            if (dots == 3) return true;
        }
        return false;
    }

    /** The whole of {@code in} to {@code out}, without what is the player's own; closes neither. */
    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[BLOCK];
        int have = 0;
        boolean first = true, wide = false;
        for (boolean end = false; !end; ) {
            int n = in.read(buf, have, buf.length - have);
            end = n < 0;
            if (!end) have += n;
            if (!end && have < buf.length) continue;
            if (first) wide = have > 1 && buf[0] == (byte) 0xFF && buf[1] == (byte) 0xFE; // UTF-16, as some Windows games write
            first = false;
            int cut = have;
            if (!end) while (cut > 0 && buf[cut - 1] != '\n') cut--;
            if (cut == 0) cut = have; // no line ends in the whole block
            // UTF-16 both ways to pair the bytes: a block, or a log shortened in its middle, may begin with half a character
            byte[] text = Arrays.copyOf(buf, cut);
            if (wide) out.write(wide(wide(text, 0), 1));
            else out.write(of(new String(text, StandardCharsets.ISO_8859_1)).getBytes(StandardCharsets.ISO_8859_1));
            System.arraycopy(buf, cut, buf, 0, have - cut);
            have -= cut;
        }
    }

    /** {@link #of} for UTF-16 whose characters begin at byte {@code from}; the bytes left over stay. */
    private static byte[] wide(byte[] data, int from) {
        char[] text = new char[Math.max(0, data.length - from) / 2];
        for (int i = 0; i < text.length; i++) text[i] = (char) (data[from + 2 * i] & 0xFF | data[from + 2 * i + 1] << 8);
        String clean = of(new String(text));
        int rest = Math.min(data.length, from) + 2 * text.length;
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        out.write(data, 0, Math.min(data.length, from));
        for (int i = 0; i < clean.length(); i++) {
            out.write(clean.charAt(i));
            out.write(clean.charAt(i) >> 8);
        }
        out.write(data, rest, data.length - rest);
        return out.toByteArray();
    }

    /** {@code text}, any number of lines, without what is the player's own. */
    static String of(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int at = 0; at < text.length(); ) {
            int end = text.indexOf('\n', at) + 1;
            if (end == 0) end = text.length();
            String line = text.substring(at, end);
            for (Rule r : RULES) line = r.on(line);
            out.append(line);
            at = end;
        }
        return out.toString();
    }
}
