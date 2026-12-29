/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.List;

/**
 * The last {@value #MOST} sentences a "Chạy nhẹ" game showed, for {@link AgvnReadFrame}: in the app's memory only, gone
 * with the game. A sentence that grew (Tyrano writes a page in pieces, Ren'Py's "extend" goes on with a line) takes the
 * place of what there was of it, unless the game closed its message window in between ({@link #over}: RPG Maker MV/MZ does
 * after each message). Pure Java, UI thread.
 */
final class AgvnLines {
    static final int MOST = 200, LONGEST = 4000;

    static final class Line {
        /** Who says it; "" for nobody known. */
        final String who, what;

        Line(String who, String what) {
            this.who = who;
            this.what = what;
        }

        @Override
        public String toString() {
            return who.isEmpty() ? what : who + ": " + what;
        }
    }

    private final List<Line> lines = new ArrayList<>();
    /** The next sentence is a new one, whatever it begins with. */
    private boolean over;

    /** The part of {@code what} that is new, to be read aloud; null when the game only showed the same again. */
    String add(String who, String what) {
        Line line = new Line(clean(who).replace('\n', ' '), clean(what)), last = last();
        if (line.what.isEmpty()) return null;
        boolean grows = !over;
        over = false;
        String fresh = line.what;
        if (grows && last != null && last.who.equals(line.who) && line.what.startsWith(last.what)) {
            fresh = line.what.substring(last.what.length()).trim();
            if (fresh.isEmpty()) return null;
            lines.remove(lines.size() - 1);
        }
        lines.add(line);
        if (lines.size() > MOST) lines.remove(0);
        return fresh;
    }

    /** The game closed its message window. */
    void over() {
        over = true;
    }

    /** The latest sentence; null before the first. */
    Line last() {
        return lines.isEmpty() ? null : lines.get(lines.size() - 1);
    }

    /** The oldest first. */
    List<Line> all() {
        return new ArrayList<>(lines);
    }

    /** Without the spaces around each line, the Japanese one too, and without empty lines. */
    private static String clean(String text) {
        if (text == null) return "";
        String s = text.replaceAll("[\\s\\u3000\\u00a0]*\\n[\\s\\u3000\\u00a0]*", "\n").replaceAll("^[\\s\\u3000\\u00a0]+|[\\s\\u3000\\u00a0]+$", "");
        return s.length() > LONGEST ? s.substring(0, LONGEST) : s;
    }
}
