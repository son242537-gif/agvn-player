/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.DefaultVersion;
import com.winlator.cmod.core.EnvVars;

import java.util.regex.Pattern;

/**
 * Three faults of Turnip that only some Adreno chips have, and the fix of each, made on those chips alone:
 * <ul>
 *   <li>turnip-noearly: on Adreno 725 and 730 (Snapdragon 7+ Gen 2, 8 and 8+ Gen 1) the "early preamble" of a shader
 *   draws wrong pictures and can hang the GPU (Mesa issue 15568). IR3_SHADER_DEBUG=noearlypreamble leaves that step out
 *   at next to no cost, so game-problems.json has it first for wrong pictures and a GPU that was lost;</li>
 *   <li>turnip-flush: on Adreno 725, 730 and 750 a picture that breaks for a frame here and there went away only with
 *   TU_DEBUG=flushall (Mesa issue 15792). The driver then finishes each step before the next, and a game of 60 FPS ran
 *   at 15 to 18: nearly last in the list, and its words say what it costs;</li>
 *   <li>turnip-ubwchint: on Adreno 740 (Snapdragon 8 Gen 2) every driver in the phone must set one bit of the GPU
 *   (TP_UBWC_FLAG_HINT) alike. Turnip leaves it off, as the first drivers of that chip did; on a phone whose own driver
 *   sets it, the status and navigation bars flicker while a game draws. Nothing tells which phone that is (others who
 *   guessed it from the driver's version were wrong), so the player who sees it asks for it ({@link #BARS}, a problem
 *   offered on this chip alone). Only with the app's own Turnip: one that does not know the name ends the game.</li>
 * </ul>
 * None is on by itself. "Tự sửa lỗi" puts them back as any other fix (envVars).
 */
final class AgvnTurnipChips {
    static final String EARLY = "turnip-noearly", FLUSH = "turnip-flush", HINT = "turnip-ubwchint";
    /** The problem of game-problems.json that {@link #HINT} is for. */
    static final String BARS = "report-bars";
    static final String SHADER_DEBUG = "IR3_SHADER_DEBUG", NO_EARLY = "noearlypreamble", FLUSH_ALL = "flushall";
    /** Mesa's own switch for a chip's features: name=value, a colon between two. */
    static final String FEATURES = "FD_DEV_FEATURES", HINT_NAME = "enable_tp_ubwc_flag_hint", HINT_ON = HINT_NAME + "=1";
    private static final Pattern EARLY_CHIPS = Pattern.compile("Adreno\\D*7(25|30)(?!\\d)", Pattern.CASE_INSENSITIVE);
    private static final Pattern FLUSH_CHIPS = Pattern.compile("Adreno\\D*7(25|30|50)(?!\\d)", Pattern.CASE_INSENSITIVE);

    private static final Pattern HINT_CHIPS = Pattern.compile("Adreno\\D*740(?!\\d)", Pattern.CASE_INSENSITIVE);

    private AgvnTurnipChips() {}

    /** The fix {@code id} for {@code s}, or null when it is not one of these, for another chip, or on already. */
    static AgvnFixes.Fix make(Context a, Shortcut s, String id) {
        if (!EARLY.equals(id) && !FLUSH.equals(id) && !HINT.equals(id)) return null;
        if (!on(id, AgvnDeviceFacts.gpu(a)) || !AgvnFixes.turnip(a, s)) return null;
        if (HINT.equals(id)) return !DefaultVersion.WRAPPER_ADRENO.equals(AgvnOpenGlCheck.driver(a, s))
                || hinted(own(s.getExtra("envVars"), FEATURES, inherited(s, FEATURES))) ? null
                : new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_turnip_hint), HINT_ON);
        if (EARLY.equals(id)) return shaderFlags(s.getExtra("envVars"), inherited(s)).contains(NO_EARLY) ? null
                : new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_turnip_noearly), NO_EARLY);
        return AgvnFixEdits.renderFlags(s.getExtra("envVars"), AgvnFixes.inheritedTuDebug(s)).contains(FLUSH_ALL) ? null
                : new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_turnip_flush), FLUSH_ALL);
    }

    /** Does {@code fix} on the game's environment; false when it is not one of these. The caller saves. */
    static boolean apply(Shortcut s, AgvnFixes.Fix fix) {
        String env = s.getExtra("envVars");
        if (EARLY.equals(fix.id)) s.putExtra("envVars", withShaderFlag(env, inherited(s), fix.to));
        else if (FLUSH.equals(fix.id)) s.putExtra("envVars", AgvnRepairFixes.withTuFlag(env, AgvnFixes.inheritedTuDebug(s), fix.to));
        else if (HINT.equals(fix.id)) s.putExtra("envVars", withHint(env, inherited(s, FEATURES)));
        else return false;
        return true;
    }

    /** Pure: {@code problem} is one that a player with {@code gpu} can report: {@link #BARS} is of one chip. */
    static boolean reported(AgvnProblemCatalog.Problem problem, String gpu) {
        return problem.when != null && problem.when.contains("reported") && (!BARS.equals(problem.id) || on(HINT, gpu));
    }

    /** Pure: chip {@code gpu} has the fault that {@code id} mends. */
    static boolean on(String id, String gpu) {
        return gpu != null
                && (EARLY.equals(id) ? EARLY_CHIPS : HINT.equals(id) ? HINT_CHIPS : FLUSH_CHIPS).matcher(gpu).find();
    }

    /** Pure: {@code env} with {@code flag} on in IR3_SHADER_DEBUG, its other flags (else its container's) kept. */
    static String withShaderFlag(String env, String inherited, String flag) {
        String flags = shaderFlags(env, inherited);
        return AgvnLockFixes.withVar(env, SHADER_DEBUG, flags.isEmpty() ? flag : flags + "," + flag);
    }

    /** Pure: {@code env} with the hint on in FD_DEV_FEATURES, the other features set there (else its container's) kept. */
    static String withHint(String env, String inherited) {
        StringBuilder features = new StringBuilder();
        for (String feature : own(env, FEATURES, inherited).split(":"))
            if (!feature.isEmpty() && !feature.startsWith(HINT_NAME + "=")) features.append(feature).append(':');
        return AgvnLockFixes.withVar(env, FEATURES, features + HINT_ON);
    }

    private static boolean hinted(String features) {
        return java.util.Arrays.asList(features.split(":")).contains(HINT_ON);
    }

    private static String shaderFlags(String env, String inherited) {
        return own(env, SHADER_DEBUG, inherited);
    }

    private static String own(String env, String name, String inherited) {
        EnvVars own = new EnvVars(env);
        return own.has(name) ? own.get(name) : inherited;
    }

    private static String inherited(Shortcut s) {
        return inherited(s, SHADER_DEBUG);
    }

    private static String inherited(Shortcut s, String name) {
        return new EnvVars(s.container.getEnvVars()).get(name);
    }
}
