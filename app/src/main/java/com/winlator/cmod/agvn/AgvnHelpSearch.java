/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds a problem, a setting or a guide topic by what a player types: accents or none ("khong co tieng"), the words in
 * any order, a word half typed. A rare word counts for more than one half the texts have ("game"), a title for more
 * than its text. Chinese and Thai write without spaces: there two (three) letters in a row stand for a word.
 */
final class AgvnHelpSearch {
    static final class Entry {
        final String id, title, text;
        private final Field name, head, body;

        /** {@code words}: how else players say it; they count as its title does and are never shown. */
        Entry(String id, String title, String text, String words) {
            this.id = id;
            this.title = title;
            this.text = text;
            name = new Field(title);
            head = new Field(title + " , " + words);
            body = new Field(text);
        }
    }

    /** A text, as its words with and without accents. */
    private static final class Field {
        final String plain;
        final Set<String> words = new HashSet<>();
        final int count;

        Field(String text) {
            String t = lower(text);
            List<String> all = words(AgvnGameTitle.searchKey(t));
            plain = " " + String.join(" ", all) + " ";
            int n = 0;
            for (String word : all) n += piece(word) > 0 ? word.length() : 1;
            count = Math.max(1, n);
            words.addAll(words(t));
        }

        /** How well {@code w} is in here: 1, less for the start of a word or other accents ("chậm" for "chạm"), or 0. */
        double match(Word w) {
            if (w.run) return plain.contains(w.plain) ? 1 : 0;
            boolean typed = !w.exact.equals(w.plain.trim()); // with accents
            if (plain.contains(w.plain + " ")) return !typed || words.contains(w.exact) ? 1 : 0.1;
            if (!w.prefix || !plain.contains(w.plain)) return 0;
            if (typed && words.stream().noneMatch(word -> word.startsWith(w.exact))) return 0.05;
            return 0.5;
        }
    }

    /** One word of the query; {@code run}: a piece of a script without spaces, looked for anywhere. */
    private static final class Word {
        final String exact, plain;
        final boolean run, prefix;

        Word(String exact, boolean run, boolean prefix) {
            this.exact = exact;
            this.run = run;
            this.prefix = prefix;
            plain = (run ? "" : " ") + AgvnGameTitle.searchKey(exact);
        }
    }

    private static final int MOST = 20;

    private final List<Entry> entries;
    /** What a question holds that says nothing of its matter ("vậy", "tại sao"). */
    private final String[] idle;

    AgvnHelpSearch(List<Entry> entries, String idle) {
        this.entries = entries;
        this.idle = lower(idle).split(", *");
    }

    List<Entry> all() {
        return entries;
    }

    /** The entries for {@code asking}, the best first; none when nothing fits most of its words. */
    List<Entry> find(String asking) {
        String query = " " + String.join(" ", words(lower(asking))) + " ";
        for (String s : idle) query = query.replace(" " + s + " ", " ");
        List<Word> words = split(query);
        double[] rare = new double[words.size()];
        double asked = 0;
        for (int i = 0; i < rare.length; i++) {
            double with = 0, best = 0;
            for (Entry e : entries) {
                double match = Math.max(e.head.match(words.get(i)), e.body.match(words.get(i)));
                with += match;
                best = Math.max(best, match);
            }
            if (with == 0) continue; // a game's name, a slip
            rare[i] = Math.max(0.05, Math.log(entries.size() / with));
            asked += rare[i] * best;
        }
        String whole = " " + String.join(" ", words(AgvnGameTitle.searchKey(query))) + " ";
        Map<Entry, Double> found = new LinkedHashMap<>();
        for (Entry e : entries) {
            double score = 0, met = 0, title = 0, titled = 0;
            for (int i = 0; i < rare.length; i++) {
                double head = e.head.match(words.get(i)), body = e.body.match(words.get(i));
                score += rare[i] * (3 * head + body);
                met += rare[i] * Math.max(head, body);
                double name = e.name.match(words.get(i));
                title += name;
                titled += rare[i] * name;
                if (i == 0 || words.get(i).run) continue;
                String pair = words.get(i - 1).plain + words.get(i).plain + " "; // most words of Vietnamese are two
                score += (rare[i - 1] + rare[i]) * (e.head.plain.contains(pair) ? 2 : e.body.plain.contains(pair) ? 0.5 : 0);
            }
            if (met == 0 || met < asked * 0.5) continue;
            if (e.head.plain.contains(whole)) score += asked * 2;
            // the more of its title is asked for: "Độ phân giải" before "Độ phân giải tùy chỉnh"
            found.put(e, score + 3 * titled * title / e.name.count);
        }
        List<Entry> out = new ArrayList<>(found.keySet());
        Collections.sort(out, (a, b) -> Double.compare(found.get(b), found.get(a)));
        return out.size() > MOST ? out.subList(0, MOST) : out;
    }

    private static List<Word> split(String query) {
        List<Word> out = new ArrayList<>();
        List<String> words = words(query);
        for (int i = 0; i < words.size(); i++) {
            String w = words.get(i);
            if (piece(w) == 3) w = AgvnGameTitle.searchKey(w); // the marks are no letters
            int piece = piece(w);
            if (piece == 0) out.add(new Word(w, false, w.length() > 3 || i == words.size() - 1));
            else for (int at = 0; at == 0 || at + piece <= w.length(); at++)
                out.add(new Word(w.substring(at, Math.min(w.length(), at + piece)), true, false));
        }
        return out;
    }

    /** How many letters stand for a word, in a script that has no spaces; else 0. */
    private static int piece(String word) {
        Character.UnicodeScript script = Character.UnicodeScript.of(word.codePointAt(0));
        return script == Character.UnicodeScript.HAN ? 2 : script == Character.UnicodeScript.THAI ? 3 : 0;
    }

    /** The runs of letters, their marks and digits in {@code text}; one of a script without spaces for itself. */
    private static List<String> words(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        for (int i = 0, c; i < text.length(); i += Character.charCount(c)) {
            c = text.codePointAt(i);
            String letter = new String(Character.toChars(c));
            boolean mark = Character.getType(c) == Character.NON_SPACING_MARK;
            boolean goesOn = mark || Character.isLetterOrDigit(c);
            if (run.length() > 0 && (!goesOn || !mark && piece(letter) != piece(run.toString()))) {
                out.add(run.toString());
                run.setLength(0);
            }
            if (goesOn) run.append(letter);
        }
        if (run.length() > 0) out.add(run.toString());
        return out;
    }

    private static String lower(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }
}
