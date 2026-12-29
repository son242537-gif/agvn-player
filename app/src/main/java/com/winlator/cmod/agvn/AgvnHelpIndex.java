/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** What {@link AgvnHelpSearch} looks through, all of it already in the app and in its language: nothing is sent. */
final class AgvnHelpIndex {
    /** An entry's id: a problem a player reports in "Tự sửa lỗi", one the app tells of itself, a setting, a topic. */
    static final String REPORTED = "reported:", PROBLEM = "problem:", SETTING = "setting:", TOPIC = "topic:";

    private static AgvnHelpSearch last;
    private static String language;

    private AgvnHelpIndex() {}

    /** Reads files: off the UI thread. */
    static synchronized AgvnHelpSearch of(Context ctx) {
        String lang = AgvnLanguage.textLanguage(ctx);
        if (last != null && lang.equals(language)) return last;
        List<String[]> topics = new ArrayList<>();
        for (AgvnGuideTopic t : AgvnGuideContent.INSTANCE.getALL()) {
            topics.add(new String[]{t.getId(), ctx.getString(t.getTitle()),
                    ctx.getString(t.getSummary()) + "\n" + String.join("\n", ctx.getResources().getStringArray(t.getSteps()))});
        }
        List<AgvnProblemCatalog.Problem> problems = new ArrayList<>(AgvnDoctor.catalog(ctx).all());
        String gpu = AgvnDeviceFacts.gpu(ctx);
        problems.removeIf(p -> AgvnTurnipChips.BARS.equals(p.id) && !AgvnTurnipChips.reported(p, gpu)); // "Tự sửa lỗi" lacks it here
        last = build(problems, AgvnSettingHelp.all(ctx), topics,
                ctx.getResources().getStringArray(R.array.agvn_nc_search_words));
        language = lang;
        return last;
    }

    /** {@code topics}: id, title, text. {@code words}: "id|how players say it, …", of a problem or a topic; "-" for what to pass over. */
    static AgvnHelpSearch build(List<AgvnProblemCatalog.Problem> problems, Map<String, AgvnSettingHelp.Entry> settings,
                                List<String[]> topics, String[] words) {
        Map<String, String> said = new HashMap<>();
        for (String line : words) said.put(line.substring(0, line.indexOf('|')), line.substring(line.indexOf('|') + 1));
        List<AgvnHelpSearch.Entry> told = new ArrayList<>(), out = new ArrayList<>();
        Set<String> titles = new HashSet<>(), texts = new HashSet<>();
        for (AgvnProblemCatalog.Problem p : problems) {
            boolean reported = p.when != null && p.when.contains("reported");
            String title = text(p.title);
            if (!reported && !titles.add(title)) continue; // the same problem, found in another way
            (reported ? out : told).add(new AgvnHelpSearch.Entry((reported ? REPORTED : PROBLEM) + p.id, title,
                    text(p.cause), said.getOrDefault(p.id, "")));
        }
        for (String[] t : topics) out.add(new AgvnHelpSearch.Entry(TOPIC + t[0], t[1], t[2], said.getOrDefault(t[0], "")));
        for (Map.Entry<String, AgvnSettingHelp.Entry> s : new TreeMap<>(settings).entrySet()) {
            AgvnSettingHelp.Entry e = s.getValue();
            if (texts.add(e.what + e.why)) // one setting has two names on two screens
                out.add(new AgvnHelpSearch.Entry(SETTING + s.getKey(), s.getKey(), e.what + "\n" + e.why + "\n" + e.how, ""));
        }
        out.addAll(told);
        return new AgvnHelpSearch(out, said.getOrDefault("-", ""));
    }

    /** A problem's text without the values only a log fills in. */
    private static String text(String s) {
        return s == null ? "" : s.replace("{speed}", "").replaceAll("\\{\\w+\\}", "…");
    }
}
