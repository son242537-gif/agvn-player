/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.TreeMap;

/** What a page keeps, by key, out of the file of its saves ({@link AgvnHtmlStoreFile}), and as the file has it. */
final class AgvnPageData {
    private AgvnPageData() {}

    /** The keys and values of {@code file}; none for no file. */
    static Map<String, String> read(File file) throws IOException {
        Map<String, String> out = new TreeMap<>();
        if (!file.isFile()) return out;
        try {
            JsonObject data = JsonParser.parseString(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("data");
            for (Map.Entry<String, JsonElement> e : data.entrySet()) out.put(e.getKey(), e.getValue().getAsString());
            return out;
        } catch (RuntimeException e) {
            throw new IOException("no saves of a page: " + file, e);
        }
    }

    /** {@code values} as JSON texts, for {@link AgvnHtmlStoreFile}. */
    static Map<String, String> json(Map<String, String> values) {
        Map<String, String> out = new TreeMap<>();
        for (Map.Entry<String, String> e : values.entrySet()) out.put(json(e.getKey()), json(e.getValue()));
        return out;
    }

    private static String json(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16).append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < ' ' || Character.isSurrogate(c)) out.append(String.format("\\u%04x", (int) c)); // halves of letters are lost as text
            else out.append(c);
        }
        return out.append('"').toString();
    }
}
