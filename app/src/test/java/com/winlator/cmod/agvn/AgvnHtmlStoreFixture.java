/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A phone with a page game, whose page keeps its saves in a storage of its own; html_store_sim.js has the page's side. */
public abstract class AgvnHtmlStoreFixture {
    private static final Pattern LINE = Pattern.compile("(?m)^(\"(?:[^\"\\\\]|\\\\.)*\"):(\"(?:[^\"\\\\]|\\\\.)*\"),?$");

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    File player, game, file, mark;
    /** What the app keeps in its settings: the time of the file it wrote last. */
    volatile long last = AgvnHtmlStoreFile.NONE;

    @Before
    public void aGame() throws Exception {
        player = tmp.newFolder("AGVN-Player");
        game = tmp.newFolder("Vn");
        file = new File(game, "agvn-page-save.json");
        mark = new File(game, "agvn-page-save.take");
    }

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    /** What the app writes for {@code entries} at {@code time}. */
    static String text(long time, String... entries) {
        return "{\"agvnPageSave\":1,\"time\":" + time + ",\"data\":{\n" + String.join(",\n", entries) + "\n}}\n";
    }

    static Map<String, String> data(String text) {
        Map<String, String> data = new TreeMap<>();
        for (Matcher m = LINE.matcher(text); m.find(); ) data.put(m.group(1), m.group(2));
        return data;
    }

    AgvnHtmlStore open(File gameDir) {
        return new AgvnHtmlStore(new AgvnHtmlStoreFile(gameDir, player, () -> last, time -> last = time));
    }

    static void end(AgvnHtmlStore store) throws Exception {
        store.close();
        assertTrue(store.written());
    }

    /** A start of the game in {@code gameDir}, whose page keeps {@code page}, and a save in it: {@code key}, {@code value}. */
    void play(File gameDir, Map<String, String> page, String key, String value) throws Exception {
        AgvnHtmlStore store = open(gameDir);
        String taken = store.read(page.isEmpty());
        if (taken != null) {
            page.clear();
            page.putAll(data(taken));
            store.taken(true);
        }
        page.put(key, value);
        store.begin();
        page.forEach(store::put);
        store.done(true);
        end(store);
    }

    String[] names() {
        String[] names = game.list();
        Arrays.sort(names);
        return names;
    }
}
