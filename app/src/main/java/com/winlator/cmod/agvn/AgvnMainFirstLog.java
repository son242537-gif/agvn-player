/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What {@link AgvnMainFirst} did, for the session's events: one line for each stretch played with the switch on or off,
 * so that the same scene played both ways gives two lines to compare (phieu-thu-may.md). A session that never had it on
 * gets none. Pure Java.
 */
final class AgvnMainFirstLog {
    /** Fields of /proc/PID/task/TID/stat, counted from 1 as in proc(5): the priority, and the core it last ran on. */
    static final int NICE = 19, CORE = 39;
    static final int UNKNOWN = Integer.MIN_VALUE;
    /** A stretch counts by its last 3 minutes: what came before may be the menu or the loading. */
    static final int KEEP = 180 / (int) AgvnSlowWatch.POLL_S;

    private final List<double[]> looks = new ArrayList<>(); // fps, main, core, nice
    private boolean on, used;

    /** One poll: the line of the stretch before it when the switch changed since, else null. */
    String add(boolean nowOn, float fps, double main, int core, int nice) {
        used |= nowOn;
        String before = nowOn != on ? line() : null;
        if (nowOn != on) looks.clear();
        on = nowOn;
        looks.add(new double[] {fps, main, core, nice});
        if (looks.size() > KEEP) looks.remove(0);
        return before;
    }

    /** The line of the last stretch, or null when the switch was never on. */
    String end() {
        return used ? line() : null;
    }

    private String line() {
        if (looks.isEmpty()) return null;
        Map<Integer, Integer> cores = new TreeMap<>();
        int raised = 0;
        for (double[] look : looks) {
            cores.merge((int) look[2], 1, Integer::sum);
            if (look[3] <= AgvnMainFirst.NICE) raised++;
        }
        StringBuilder s = new StringBuilder("Ưu tiên luồng chính của game ").append(on ? "BẬT" : "TẮT").append(", ")
                .append(looks.size()).append(" lần đo cuối: FPS ").append(middle(0, 1)).append("; luồng chính ")
                .append(middle(1, 100)).append("% một nhân; chạy trên nhân");
        for (Map.Entry<Integer, Integer> core : cores.entrySet())
            s.append(' ').append(core.getKey()).append(" (").append(core.getValue() * 100 / looks.size()).append("%)");
        return s.append("; mức ưu tiên cao ").append(raised).append('/').append(looks.size()).append(" lần").toString();
    }

    /** The median of one value over the stretch, or "?" when the phone told none. */
    private String middle(int what, int times) {
        List<Double> values = new ArrayList<>();
        for (double[] look : looks) if (look[what] >= 0) values.add(look[what]);
        if (values.isEmpty()) return "?";
        Collections.sort(values);
        return String.valueOf(Math.round(values.get(values.size() / 2) * times));
    }

    /** Field {@code number} of a /proc stat line (the name in parentheses may hold spaces), or {@link #UNKNOWN}. */
    static int field(String stat, int number) {
        int at = stat.lastIndexOf(')');
        String[] rest = at < 0 ? new String[0] : stat.substring(at + 1).trim().split("\\s+"); // from field 3 on
        try {
            return number - 3 < rest.length ? Integer.parseInt(rest[number - 3]) : UNKNOWN;
        } catch (NumberFormatException e) {
            return UNKNOWN;
        }
    }
}
