/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Blocks and stripes on Adreno 710, 720 and 722 (Snapdragon 6 Gen 1, 7s Gen 2, 7 Gen 3, 7 Gen 4), a fault of Turnip: it
 * draws the picture tile by tile in the GPU's own memory, and on these chips a pass that something else interrupted goes
 * on without some of its settings, so old tiles stay in the picture. Mesa mended it in December 2026 (commit 65dba12a,
 * "tu: Skip the BV bin preamble on A710, A720 and A722").
 * <p>"render-sysmem" draws without tiles. On these chips "Tự sửa lỗi" tries it first for such a picture, not after the
 * others, each of which costs the player a start of the game. It is not on by itself: it can cost frames, and no
 * report has been proven to be this fault.
 * <p>This class can go once the Turnip in assets/graphics_driver has that commit: 26.2.0 (70ec0ba213) is older. The one
 * to download has it ({@link AgvnDriverParts#TURNIP}): a game on that keeps the usual order.
 */
final class AgvnTurnipTiles {
    private static final Pattern CHIPS = Pattern.compile("Adreno\\D*7(10|20|22)(?!\\d)", Pattern.CASE_INSENSITIVE);
    private static final String PROBLEM = "report-artifacts", FIX = "render-sysmem";

    private AgvnTurnipTiles() {}

    /** The fixes of {@code f} in the order this phone tries them. */
    static List<String> order(Context ctx, Shortcut s, AgvnProblemCatalog.Finding f) {
        return !PROBLEM.equals(f.id()) || AgvnDriverFix.on(ctx, s) != null ? f.fixes()
                : order(f.fixes(), AgvnDeviceFacts.gpu(ctx), s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s));
    }

    /**
     * {@code fixes} with {@link #FIX} first on these chips. Not for a game whose drawing mode the player chose (gmem, or
     * Turnip's autotuner): that stays until the fix's usual turn. {@code env}, {@code inherited}: see
     * {@link AgvnFixEdits#renderFlags}. Pure Java.
     */
    static List<String> order(List<String> fixes, String gpu, String env, String inherited) {
        boolean chosen = AgvnFixEdits.renderFlags(env, inherited).contains("gmem")
                || new EnvVars(env).has("TU_AUTOTUNE_ALGO");
        if (chosen || gpu == null || !CHIPS.matcher(gpu).find() || !fixes.contains(FIX)) return fixes;
        List<String> order = new ArrayList<>(fixes);
        order.remove(FIX);
        order.add(0, FIX);
        return order;
    }
}
