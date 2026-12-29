/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A page that sizes itself for the screen and asks to be shown smaller ({@code <meta name="viewport"
 * content="width=device-width, initial-scale=0.8">}, a React visual novel, POCO F8 Pro 2510×1156, 03/11/2026) was laid
 * out a quarter wider than the screen and not shown smaller: its title sat at x≈1570 instead of 1255, its long lines
 * ran off the right edge. Android's WebView does this without its "wide viewport": the layout takes the page's scale,
 * the display does not (Chromium's quirks for WebView). Such a page gets the wide viewport, as Chrome does; a page
 * that asks for no scale below 1 stays as it is. RPG Maker's page, which says nothing of its width, is given the
 * screen's ({@link #screenWide}). Pure Java (JVM-testable).
 */
final class AgvnHtmlViewport {
    /** How much of the page is read for its meta tags. */
    static final int HEAD = 64 * 1024;
    private static final Pattern META = Pattern.compile("<meta\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern VIEWPORT = Pattern.compile("name\\s*=\\s*[\"']?viewport", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTENT = Pattern.compile("content\\s*=\\s*(\"([^\"]*)\"|'([^']*)')", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCALE = Pattern.compile("initial-scale\\s*=\\s*([0-9]*\\.?[0-9]+)", Pattern.CASE_INSENSITIVE);
    /** For {@link #screenWide}: a comment, passed over, a meta tag, or the head (1). */
    private static final Pattern TAG = Pattern.compile("<!--.*?-->|<meta\\b[^>]*>|(<head(?:\\s[^>]*)?>)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern SIZED = Pattern.compile("\\b(?:width|initial-scale)\\s*=", Pattern.CASE_INSENSITIVE);

    private AgvnHtmlViewport() {}

    /** True when the page at {@code index} asks to be shown smaller than 1 (its viewport's initial-scale). */
    static boolean zoomsOut(File index) {
        Float scale = initialScale(head(index));
        return scale != null && scale > 0 && scale < 1;
    }

    /** The initial-scale of {@code html}'s viewport meta tag, or null when it sets none. */
    static Float initialScale(String html) {
        if (html == null) return null;
        Matcher meta = META.matcher(html);
        while (meta.find()) {
            String tag = meta.group();
            if (!VIEWPORT.matcher(tag).find()) continue;
            Matcher content = CONTENT.matcher(tag);
            if (!content.find()) continue;
            String value = content.group(2) != null ? content.group(2) : content.group(3);
            Matcher scale = SCALE.matcher(value);
            if (!scale.find()) return null;
            try {
                return Float.parseFloat(scale.group(1));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * The page {@code html} of the game in {@code root}, laid out as wide as the screen when the game is RPG Maker's and
     * its page names neither a width nor a scale. The engine's own page does not ({@code content="user-scalable=no"}),
     * and WebView then keeps a window 980 wide of which the screen shows its own width, 837 on a POCO F8 Pro
     * (11/12/2026): the game's picture sat right, but what a plugin puts at the window's right edge, a CHEAT button or a
     * fast-forward bar, was off the screen. On a PC the page is as wide as its window. The line is the one that was put
     * into such games one by one; here only the page as served changes, and one that says how wide it is does not.
     */
    static byte[] screenWide(File root, byte[] html) {
        if (AgvnHtmlFiles.resolve(root, "/js/rpg_core.js") == null && AgvnHtmlFiles.resolve(root, "/js/rmmz_core.js") == null)
            return html;
        String page = new String(html, StandardCharsets.ISO_8859_1); // byte for byte: these tags are ASCII
        String line = "<meta name=\"viewport\" content=\"width=device-width, user-scalable=no\">";
        int at = -1;
        Matcher tag = TAG.matcher(page);
        while (tag.find()) {
            if (tag.group(1) != null && at < 0) at = tag.end(); // a page with no viewport line gets one in its head
            if (tag.group().startsWith("<!") || !VIEWPORT.matcher(tag.group()).find()) continue;
            Matcher content = CONTENT.matcher(tag.group());
            if (!content.find() || SIZED.matcher(content.group(1)).find()) return html;
            at = tag.start() + content.start(1) + 1;
            line = content.group(1).length() > 2 ? "width=device-width, " : "width=device-width";
            break;
        }
        return at < 0 ? html : (page.substring(0, at) + line + page.substring(at)).getBytes(StandardCharsets.ISO_8859_1);
    }

    /** True when {@code html} says how wide it is, or how large it is shown. */
    static boolean sized(String html) {
        Matcher tag = TAG.matcher(html);
        while (tag.find()) {
            if (tag.group().startsWith("<!") || !VIEWPORT.matcher(tag.group()).find()) continue;
            Matcher content = CONTENT.matcher(tag.group());
            if (content.find() && SIZED.matcher(content.group(1)).find()) return true;
        }
        return false;
    }

    private static String head(File index) {
        if (index == null || !index.isFile()) return null;
        try (InputStream in = new FileInputStream(index)) {
            return head(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** The start of a page, as far as {@link #HEAD}. */
    static String head(InputStream in) throws IOException {
        byte[] buf = new byte[HEAD];
        int n = 0, r;
        while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
        return new String(buf, 0, n, StandardCharsets.UTF_8);
    }
}
