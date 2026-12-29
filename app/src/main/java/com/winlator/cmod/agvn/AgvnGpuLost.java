/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;

import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * A game that lost the GPU (VK_ERROR_DEVICE_LOST in DXVK's lines). Many do not close: no frame comes any more, and the
 * window stays black until the player leaves, so the problem "gpu-lost" is also found for a game that was left while it
 * stood so.
 * <p>On Adreno 6xx it is DXVK 2.x that may lose the GPU as a game starts, where DXVK 1.x runs (told of Adreno 619 and 640,
 * Mesa issue 16972). There, for a game that had not drawn anything yet, "Đổi DXVK" comes first, in the box at the library
 * and in the bar of a black screen. Other chips and games that had a picture keep the list's order.
 */
final class AgvnGpuLost {
    static final String PROBLEM = "gpu-lost", FIX = "dxvk-other", LINE = "VK_ERROR_DEVICE_LOST";
    /** Finding parameter: the game had not drawn anything. It travels with the finding to the library. */
    static final String BLANK = "gpuBlank";
    private static final Pattern CHIPS = Pattern.compile("Adreno\\D*6\\d\\d(?!\\d)", Pattern.CASE_INSENSITIVE);

    private AgvnGpuLost() {}

    /** Pure: DXVK said that the GPU is lost. */
    static boolean said(List<String> lines) {
        for (String line : lines) if (line.contains(LINE)) return true;
        return false;
    }

    /**
     * Pure, the condition "gpu-stopped": the game ended by itself, or the player left it when it drew no more. Not one
     * left while it played on, nor one whose frames the app does not see.
     */
    static boolean stopped(AgvnEvidence ev) {
        if (ev.crashed || ev.endedByGame) return true;
        return ev.playerQuit && ev.killedReason < 0 && !ev.unseen && ev.seconds >= AgvnEvidence.QUIT_AFTER_S
                && (ev.stayedBlack || !ev.started || ev.frozenS >= AgvnEvidence.FROZEN_S);
    }

    /** Pure: the GPU was lost before the game drew anything: a start that failed. */
    static boolean atStart(AgvnEvidence ev) {
        return ev.runner.isEmpty() && !ev.unseen && (ev.stayedBlack || !ev.started) && stopped(ev) && said(ev.lines);
    }

    static void into(AgvnEvidence ev, boolean stayedBlack) {
        ev.stayedBlack = stayedBlack;
        if (atStart(ev)) ev.params.put(BLANK, "1");
    }

    /** The fixes of {@code f}, {@code ids}, in the order this phone and this game try them. */
    static List<String> order(Context ctx, Shortcut s, AgvnProblemCatalog.Finding f, List<String> ids) {
        return PROBLEM.equals(f.id()) && f.params.containsKey(BLANK)
                ? order(ids, AgvnDeviceFacts.gpu(ctx), AgvnFixes.dxvkVersion(s)) : ids;
    }

    /** Pure: {@link #FIX} first on Adreno 6xx for a game on DXVK 2.x ({@code dxvk}: its version). */
    static List<String> order(List<String> ids, String gpu, String dxvk) {
        if (!on(gpu) || dxvk != null && dxvk.startsWith("1.") || !ids.contains(FIX)) return ids;
        List<String> order = new ArrayList<>(ids);
        order.remove(FIX);
        order.add(0, FIX);
        return order;
    }

    static boolean on(String gpu) {
        return gpu != null && CHIPS.matcher(gpu).find();
    }

    /** For the bar of a black screen: the older DXVK, when it was not tried yet; else null, and the bar's own offers come. */
    static AgvnFixes.Fix blackFix(Activity a, Shortcut s, Properties state, boolean lost) {
        if (!lost || !on(AgvnDeviceFacts.gpu(a)) || AgvnFixes.dxvkVersion(s).startsWith("1.")
                || AgvnGoodConfig.tried(state).contains(FIX)) return null;
        return AgvnFailedFix.untried(state, AgvnFixes.make(a, s, null, state, FIX), AgvnUpdater.installedCode(a));
    }
}
