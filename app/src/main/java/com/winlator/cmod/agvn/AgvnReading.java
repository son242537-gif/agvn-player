/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * "Chữ và giọng đọc" of a Ren'Py game ({@link AgvnReadingPanel}): the size, line spacing and font of its text, whether
 * it is read aloud, and its language. The app and the game (app/src/main/renpy/agvn_reading.py) talk through two
 * files: the app writes all it wants, a line each, and the game takes the file; the game writes how things are beside
 * it. A second request written over one not taken yet loses nothing, as each holds everything. Pure Java; {@link #ask}
 * and {@link #send} work with files and stay off the main thread.
 */
final class AgvnReading {
    /** Percent, as far as the bars of Ren'Py's own screen go; one tap on − or +. */
    static final int MIN = 50, MAX = 150, STEP = 10;
    /** Ren'Py's fonts: the game's own, one that is easy to read, one for readers with dyslexia. */
    static final List<String> FONTS = Collections.unmodifiableList(Arrays.asList("", "dejavusans", "opendyslexic"));

    int size = 100, spacing = 100;
    String font = "";
    boolean voice;
    /** The translation the game shows, one of {@link #languages}; "" for the language it was written in. */
    String language = "";
    /** The game's translations, by the names its maker gave them; empty for a game in one language. */
    List<String> languages = Collections.emptyList();

    /** What the game answered. */
    static AgvnReading parse(String text) {
        AgvnReading r = new AgvnReading();
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String value = line.substring(eq + 1).trim();
            switch (line.substring(0, eq).trim()) {
                case "size": r.size = percent(value); break;
                case "spacing": r.spacing = percent(value); break;
                case "font": r.font = value; break;
                case "voice": r.voice = value.equals("1"); break;
                case "language": r.language = value; break;
                case "languages": r.languages = value.isEmpty() ? Collections.emptyList() : Arrays.asList(value.split(",")); break;
                default: break;
            }
        }
        return r;
    }

    private static int percent(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 100;
        }
    }

    /** All of it, as the game reads it. */
    String lines() {
        return "size=" + size + "\nspacing=" + spacing + "\nfont=" + font + "\nvoice=" + (voice ? 1 : 0)
                + "\nlanguage=" + language + "\n";
    }

    /** {@code percent} one step up or down, on the steps' own marks, within what Ren'Py takes. */
    static int step(int percent, boolean up) {
        int next = up ? (percent / STEP + 1) * STEP : ((percent + STEP - 1) / STEP - 1) * STEP;
        return Math.max(MIN, Math.min(MAX, next));
    }

    /** The font after this one, round and round. */
    String nextFont() {
        return FONTS.get((FONTS.indexOf(font) + 1) % FONTS.size());
    }

    /** The text as the game's maker meant it; the voice and the language stay. */
    void resetText() {
        size = spacing = 100;
        font = "";
    }

    /** The choices of language: the one the game was written in (""), then its translations. */
    List<String> choices() {
        List<String> all = new ArrayList<>(languages);
        all.add(0, "");
        return all;
    }

    /** "simplified_chinese" as a player reads it: "Simplified chinese". */
    static String label(String language) {
        String text = language.replace('_', ' ').trim();
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** Where the game leaves its answers to {@code request}. */
    static File answers(File request) {
        return new File(request.getPath() + ".state");
    }

    /** Leaves {@code lines} for the game, whole or not at all: it may look at any moment. */
    static void send(File request, String lines) throws IOException {
        File fresh = new File(request.getPath() + ".tmp");
        Files.write(fresh.toPath(), lines.getBytes(StandardCharsets.UTF_8));
        Files.move(fresh.toPath(), request.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** Asks the game how things are; null when it did not answer in {@code waitMs}: it is loading, or stopped. */
    static AgvnReading ask(File request, long waitMs) throws IOException, InterruptedException {
        File answers = answers(request);
        Files.deleteIfExists(answers.toPath());
        send(request, "");
        for (long waited = 0; waited < waitMs; waited += 50) {
            Thread.sleep(50);
            if (answers.isFile()) return parse(new String(Files.readAllBytes(answers.toPath()), StandardCharsets.UTF_8));
        }
        Files.deleteIfExists(request.toPath()); // not answered minutes later, over what the player did since
        return null;
    }
}
