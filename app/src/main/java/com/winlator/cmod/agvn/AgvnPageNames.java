/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The names in a page game's package.json, by which its Windows version keeps its saves in the Windows user folder: NW.js
 * goes by "name", Electron by "productName", else "name". Games made with one tool may all have the tool's name, and then
 * they share one place there ({@link #others}).
 */
final class AgvnPageNames {
    private AgvnPageNames() {}

    /** package.json of the game in {@code gameDir}, also one the app unpacked ({@link AgvnWebPack}); "" for none. */
    static String json(File gameDir, boolean electron) {
        String json = electron ? AgvnElectronGame.packageJson(gameDir) : AgvnNwjsGame.read(new File(AgvnWebPack.filesOf(gameDir), AgvnNwjsGame.PACKAGE));
        return json != null ? json : "";
    }

    /** The names in {@code json} that can be a folder's, the one the game shows first. */
    static List<String> of(String json) {
        List<String> names = new ArrayList<>();
        for (String key : new String[]{"productName", "name"}) {
            String name = string(json, key);
            if (name != null && name.matches("[^/\\\\:*?\"<>|\\p{Cntrl}]*[^/\\\\:*?\"<>|\\p{Cntrl}. ]") && !names.contains(name)) names.add(name);
        }
        return names;
    }

    /**
     * The names, ignoring case, that the games in the folders {@code games} go by in the Windows user folder; but for the
     * game in {@code gameDir}, which may be in the library twice.
     */
    static Set<String> others(File gameDir, boolean electron, List<File> games) {
        Set<String> out = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        String own = AgvnGameScanner.canonical(gameDir);
        for (File game : games) {
            if (game == null || AgvnGameScanner.canonical(game).equals(own)) continue;
            String json = json(game, electron), name = string(json, "name");
            List<String> shown = of(json);
            if (electron && !shown.isEmpty()) name = shown.get(0);
            if (name != null) out.add(name);
        }
        return out;
    }

    private static String string(String json, String key) {
        try {
            JsonElement all = JsonParser.parseString(json);
            JsonElement e = all.isJsonObject() ? ((JsonObject) all).get(key) : null;
            return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
