/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The builds of a newer Wine, Proton 10 ({@link AgvnWine10}) or 11 ({@link AgvnWine11}). A container's wineVersion ends
 * in its package's versionCode, "Proton-10.0-4-arm64ec-9"; the app knew one name of each, so a game on another build
 * counted as one on Proton 9. A phone may now have an older build and the one offered now side by side, each in its own
 * container. A game on the older one stays there until its player takes the newer one ({@link #offer}), and goes back
 * to where it came from when that one fails ({@link #back}). Pure Java but for these two.
 */
final class AgvnWineBuild {
    /** The fixes that are another Wine, and those the newer build comes before: a larger download, and the last ones. */
    private static final List<String> OTHER_WINE = Arrays.asList(AgvnWine10Fix.ID, AgvnWine11Fix.ID, "wine-old"),
            BEFORE = Arrays.asList(AgvnWine11Fix.ID, "reset", "run-windows", "send-logs");
    /** The first build the app offered, and the one it offers now. */
    final int first, now;
    private final String prefix;

    AgvnWineBuild(String prefix, int first, int now) {
        this.prefix = prefix;
        this.first = first;
        this.now = now;
    }

    /** The wineVersion of the build offered now. */
    String identifier() {
        return prefix + now;
    }

    /** The build {@code wineVersion} names; 0 for another Wine. */
    int of(String wineVersion) {
        String build = wineVersion != null && wineVersion.startsWith(prefix) ? wineVersion.substring(prefix.length()) : "";
        return build.matches("\\d{1,9}") ? Integer.parseInt(build) : 0;
    }

    /** What a game that went back from {@code wineVersion} keeps: "1" for the first build, as before there were others. */
    String failedOn(String wineVersion) {
        return String.valueOf(of(wineVersion) > first ? of(wineVersion) : 1);
    }

    /** True when a game that keeps {@code mark} ({@link #failedOn}, "" for none) went back from the build offered now. */
    boolean failed(String mark) {
        return mark.matches("\\d{1,9}") && Math.max(first, Integer.parseInt(mark)) >= now;
    }

    /**
     * True when a game of container {@code own}, on this Wine, goes back to container {@code id}: the one it came from,
     * {@code from}, unless that is its own by now or runs the build offered now as well.
     */
    boolean goesBack(int id, String wineVersion, String from, int own) {
        return id != own && String.valueOf(id).equals(from) && of(wineVersion) < now;
    }

    /** Where a game of {@code own}, on this Wine, goes back to ({@link #goesBack}); else Proton 9's container, or null. */
    Container back(List<Container> containers, String from, Container own) {
        for (Container c : containers) if (goesBack(c.id, c.getWineVersion(), from, own.id)) return c;
        return AgvnWine10.find(containers, false);
    }

    /**
     * Whether a game on {@code wineVersion} gets the newer build for {@code problem}, which has {@code fixes}: a game on an
     * older one that did not come back from the newer ({@code mark}), and a problem another Wine may cure.
     */
    boolean offered(String wineVersion, String mark, String problem, List<String> fixes) {
        if (of(wineVersion) == 0 || of(wineVersion) >= now || failed(mark)) return false;
        return AgvnWine11Fix.TEXT.equals(problem) ? AgvnWine10.ignoresLanguage(wineVersion)
                : !Collections.disjoint(fixes, OTHER_WINE);
    }

    /**
     * Adds the newer build of the game's own Wine to the {@code fixes} of {@code finding}, where it may help. No question
     * of "tried": a game that took it runs on it, or has {@link #failedOn} from it.
     */
    static void offer(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, List<AgvnFixes.Fix> fixes) {
        boolean eleven = AgvnWine11.runs(s.container);
        AgvnWineBuild builds = eleven ? AgvnWine11.BUILDS : AgvnWine10.BUILDS;
        String mark = s.getExtra(eleven ? AgvnWine11.EXTRA_NOT : AgvnGameMove.EXTRA_NOT_TEN);
        if (!builds.offered(s.container.getWineVersion(), mark, finding.id(), finding.fixes())
                || AgvnWineMono.staysOnNine(s)) return;
        fixes.add(place(fixes), new AgvnFixes.Fix(eleven ? AgvnWine11Fix.ID : AgvnWine10Fix.ID,
                a.getString(R.string.agvn_nc_fix_wine_newer, eleven ? "Proton 11" : "Proton 10"), null));
    }

    /** Where the newer build goes among {@code fixes}: it is a download, so after those that cost nothing. */
    static int place(List<AgvnFixes.Fix> fixes) {
        for (int i = 0; i < fixes.size(); i++) if (BEFORE.contains(fixes.get(i).id)) return i;
        return fixes.size();
    }
}
