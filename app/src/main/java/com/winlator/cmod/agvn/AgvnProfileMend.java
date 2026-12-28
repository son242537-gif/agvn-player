/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A game's profile without what is wrong in it. One FPS out of range, a misspelt key layout or a space in a variable
 * refused the whole agvn-profile.json, and the game with it: it could not be added at all, and its player can do
 * nothing about a file the game's maker packed. Each entry is read and checked alone, by the app's own rules ({@link
 * AgvnProfileValidator#check}): a wrong one is left out and named (the preview of "Thêm game", and moi-truong.txt for a
 * file edited since), the others are used. Pure Java.
 */
final class AgvnProfileMend {
    private AgvnProfileMend() {}

    /**
     * The profile {@code json} of the game in {@code gameDir} (null: the files it names are not looked for). What is
     * left out goes to {@code wrong}: the entry ("env.A B"; the file's name when nothing in it can be read), and why.
     * Null when nothing is left.
     */
    static AgvnProfile read(String json, File gameDir, Map<String, String> wrong) {
        JsonObject left = new JsonObject();
        AgvnProfile p;
        try {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseString(json).getAsJsonObject().entrySet()) {
                JsonElement value = fit(Collections.singletonList(e.getKey()), e.getValue(), gameDir, wrong);
                if (value != null) left.add(e.getKey(), value);
            }
            if (left.size() == 0 && !wrong.isEmpty()) return null;
            p = AgvnProfile.parse(left.toString());
        } catch (AgvnProfileException | RuntimeException e) { // cut short, a comma too many: no entry can be told apart
            wrong.put(AgvnProfile.FILE_NAME, "Tệp " + AgvnProfile.FILE_NAME + " bị lỗi định dạng JSON.");
            return null;
        }
        if (p.schemaVersion > AgvnProfile.SCHEMA_VERSION)
            wrong.put("schemaVersion", "Phiên bản profile " + p.schemaVersion + " mới hơn app này.");
        p.schemaVersion = AgvnProfile.SCHEMA_VERSION; // what this app knows of it was checked above
        String name = AgvnProfile.cleanName(p.name);
        if (name.isEmpty() && gameDir != null) p.name = AgvnProfile.defaultFor(AgvnGameTitle.folderName(gameDir)).name;
        if (name.length() > 80) p.name = name.substring(0, 80).trim(); // the longest the rules take
        return p;
    }

    /** {@code value}, the entry at {@code path}, without what the rules refuse in it; null when nothing of it is left. */
    private static JsonElement fit(List<String> path, JsonElement value, File gameDir, Map<String, String> wrong) {
        String reason = refused(path, value, gameDir);
        if (reason == null) return value;
        Map<String, String> inside = new LinkedHashMap<>();
        JsonElement left = null;
        if (value.isJsonObject()) { // variables, settings, Engine.ini sections: the right ones stay
            JsonObject some = new JsonObject();
            for (Map.Entry<String, JsonElement> e : value.getAsJsonObject().entrySet()) {
                List<String> below = new ArrayList<>(path);
                below.add(e.getKey());
                JsonElement part = fit(below, e.getValue(), gameDir, inside);
                if (part != null) some.add(e.getKey(), part);
            }
            if (some.size() > 0) left = some;
        } else if (value.isJsonArray()) {
            JsonArray some = args(path, value.getAsJsonArray(), gameDir, inside);
            if (some.size() > 0) left = some;
        }
        if (left != null) wrong.putAll(inside);
        else wrong.put(String.join(".", path), reason);
        return left;
    }

    /** The arguments without a wrong one, nor the option it is the value of: "-logFile" would take the next for its own. */
    private static JsonArray args(List<String> path, JsonArray args, File gameDir, Map<String, String> wrong) {
        JsonArray left = new JsonArray();
        for (JsonElement arg : args) {
            JsonArray one = new JsonArray();
            one.add(arg);
            String reason = refused(path, one, gameDir), text = text(arg);
            if (reason == null) {
                left.add(arg);
                continue;
            }
            int last = left.size() - 1;
            boolean value = !text.startsWith("-") && last >= 0 && text(left.get(last)).startsWith("-");
            wrong.put(String.join(".", path) + " " + (value ? text(left.remove(last)) + " " : "") + text, reason);
        }
        return left;
    }

    private static String text(JsonElement e) {
        return e.isJsonPrimitive() ? e.getAsString() : e.toString();
    }

    /** Why the rules refuse a profile that holds only {@code value} at {@code path}; null when they take it. */
    private static String refused(List<String> path, JsonElement value, File gameDir) {
        JsonElement one = value;
        for (int i = path.size() - 1; i >= 0; i--) {
            JsonObject in = new JsonObject();
            in.add(path.get(i), one);
            one = in;
        }
        AgvnProfile p;
        try {
            p = AgvnProfile.parse(one.toString());
        } catch (AgvnProfileException | RuntimeException e) { // whole JSON here: a word where a number belongs, or the like
            return "Sai kiểu giá trị: " + String.join(".", path);
        }
        try {
            AgvnProfileValidator.check(p, gameDir);
            return null;
        } catch (AgvnProfileException e) {
            return e.getMessage();
        }
    }
}
