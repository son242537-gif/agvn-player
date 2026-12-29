/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The window of a PC that an NW.js or Electron game was made for, when its page does not say how wide it is: the game's
 * package.json names it ("window"), or its main script does (new BrowserWindow({width: 1280, height: 720})). On a phone
 * such a page can be laid out in that window (assets/agvn/html-window.js). A page with a viewport of its own fits itself
 * to the screen and is not touched. Pure Java (JVM-testable).
 */
final class AgvnHtmlPcWindow {
    static final String SCRIPT = "agvn/html-window.js";
    /** A window outside these is no game's: a splash, or a number that means something else. */
    private static final int LEAST = 320, MOST = 4096;
    private static final Pattern OPENED = Pattern.compile("new\\s+(?:[\\w$]+\\.)*BrowserWindow\\s*\\(\\s*\\{");

    private AgvnHtmlPcWindow() {}

    /** {width, height} for the game that starts at {@code index}, in {@code asar} or, when null, in a folder; or null. */
    static int[] of(File index, AgvnHtmlAsar asar) {
        try (InputStream page = asar != null ? asar.open("/" + index.getName().replace("%", "%25")) : new FileInputStream(index)) {
            if (AgvnHtmlViewport.sized(AgvnHtmlViewport.head(page))) return null;
        } catch (IOException e) {
            return null;
        }
        File electron = AgvnElectronGame.gameDirOf(index);
        if (electron != null) return electron(AgvnElectronGame.mainScript(electron));
        File root = index.getParentFile(), above = AgvnNwjsGame.appDir(root);
        String json = AgvnNwjsGame.read(new File(above != null ? above : root, AgvnNwjsGame.PACKAGE));
        return json != null ? nwjs(json) : null;
    }

    /** From package.json's "window". */
    static int[] nwjs(String json) {
        try {
            JsonObject window = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("window");
            return window == null ? null : size(window.get("width").getAsInt(), window.get("height").getAsInt());
        } catch (RuntimeException e) { // no such object, no numbers
            return null;
        }
    }

    /** The largest window the main script {@code js} opens with both numbers written in it: a splash is smaller. */
    static int[] electron(String js) {
        int[] largest = null;
        Matcher opened = OPENED.matcher(js != null ? js : "");
        while (opened.find()) {
            String options = own(js, opened.end());
            int[] size = size(number(options, "width"), number(options, "height"));
            if (size != null && (largest == null || size[0] * size[1] > largest[0] * largest[1])) largest = size;
        }
        return largest;
    }

    /** The options from {@code at} to their "}", without those of an object inside them. */
    private static String own(String js, int at) {
        StringBuilder out = new StringBuilder(",");
        for (int depth = 1; at < js.length() && depth > 0; at++) {
            char c = js.charAt(at);
            if (c == '{') depth++;
            else if (c == '}') depth--;
            else if (depth == 1) out.append(c);
        }
        return out.append(',').toString();
    }

    private static int number(String options, String name) {
        Matcher m = Pattern.compile("[,\\s]" + name + "\\s*:\\s*([0-9]{3,4})\\s*(?:,|/[/*])").matcher(options.replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private static int[] size(int width, int height) {
        return width < LEAST || height < LEAST * 9 / 16 || width > MOST || height > MOST ? null : new int[]{width, height};
    }
}
