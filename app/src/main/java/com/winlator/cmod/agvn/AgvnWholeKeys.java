/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The key sets in a copy of the whole library ({@link AgvnWholeCopy}). On another phone a set gets another number, so the
 * games are given theirs by what {@link #put} says. Pure Java.
 */
final class AgvnWholeKeys {
    static final String OWN = "own-";

    private AgvnWholeKeys() {}

    /** The sets in {@code dir} by number, but for the app's own layouts, which every phone has. */
    static Map<String, String> of(File dir) {
        Map<String, String> out = new LinkedHashMap<>();
        for (AgvnKeySets.Entry set : AgvnKeySets.list(dir)) {
            String json = AgvnControlsFork.isReservedId(set.id) ? null : AgvnKeySets.json(dir, set.id);
            if (json != null) out.put(String.valueOf(set.id), json);
        }
        return out;
    }

    /** The number {@code dir} has for the set {@code json}, which is added as {@code name} unless it is there; -1: no set. */
    static int put(File dir, String json, String name) {
        JsonObject set = plain(json);
        if (set == null) return -1;
        for (AgvnKeySets.Entry there : AgvnKeySets.list(dir))
            if (set.equals(plain(AgvnKeySets.json(dir, there.id)))) return there.id;
        return AgvnKeySets.save(dir, json, name, -1);
    }

    /** The name a set has in its file, or "". */
    static String name(String json) {
        try {
            return JsonParser.parseString(json).getAsJsonObject().get("name").getAsString().trim();
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** What a set is but for its number and its name; null when it is none. */
    private static JsonObject plain(String json) {
        String set = json != null ? AgvnKeySets.profileJson(json, 0, "") : null;
        return set != null ? JsonParser.parseString(set).getAsJsonObject() : null;
    }
}
