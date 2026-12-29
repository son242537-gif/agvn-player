/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.winlator.cmod.R;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The words on AGVN's on-screen keys, in the app's six languages. */
public class AgvnKeyLabelsTest {
    private static final Pattern STRING = Pattern.compile("<string name=\"(\\w+)\">(.*?)</string>");

    /** The strings of {@code folder}, by their number in the app. */
    private static Map<Integer, String> strings(String folder) throws Exception {
        Map<Integer, String> out = new HashMap<>();
        for (String file : new String[]{"agvn_strings.xml", "agvn_ui_nc_phim_strings.xml"}) {
            Matcher m = STRING.matcher(new String(Files.readAllBytes(new File("src/main/res/" + folder, file).toPath()), StandardCharsets.UTF_8));
            while (m.find()) out.put(R.string.class.getField(m.group(1)).getInt(null), m.group(2));
        }
        return out;
    }

    private static Set<String> words() throws Exception {
        Set<String> words = new TreeSet<>();
        for (String kind : AgvnLayouts.KINDS) {
            String set = new String(Files.readAllBytes(new File("src/main/assets/" + AgvnLayouts.assetFor(kind)).toPath()), StandardCharsets.UTF_8);
            for (JsonElement key : JsonParser.parseString(set).getAsJsonObject().getAsJsonArray("elements")) {
                String text = key.getAsJsonObject().get("text").getAsString();
                if (text.chars().anyMatch(c -> c > 127) || text.equals("Tua")) words.add(text);
            }
        }
        return words;
    }

    @Test
    public void everyWordOfTheLayoutsIsThereInEveryLanguage() throws Exception {
        Set<String> words = words();
        assertEquals(words.toString(), 13, words.size());
        for (String folder : new String[]{"values-en", "values-in", "values-th", "values-tl", "values-zh-rCN"}) {
            Map<Integer, String> strings = strings(folder);
            for (String word : words) {
                String shown = strings.get(AgvnKeyLabels.res(word));
                assertNotNull(folder + " " + word, shown);
                assertFalse(folder + " " + word, shown.equals(word));
                assertTrue(folder + " " + shown + " is too long for a key", shown.codePointCount(0, shown.length()) <= 9);
            }
        }
        Map<Integer, String> vietnamese = strings("values");
        for (String word : words) assertEquals("as before in Vietnamese", word, vietnamese.get(AgvnKeyLabels.res(word)));
    }

    @Test
    public void whatThePlayerWroteStays() {
        Context english = new ContextWrapper(null);
        for (String text : new String[]{"", "Esc", "Menu\n(Esc)", "Đánh", "bắn", "Lưu"}) {
            assertEquals(0, AgvnKeyLabels.res(text));
            assertEquals(text, AgvnKeyLabels.shown(english, text));
            assertEquals("Skill 1", AgvnKeyLabels.kept(english, text, "Skill 1"));
        }
    }
}
