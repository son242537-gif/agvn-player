/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import com.winlator.cmod.box64.Box64Preset;
import com.winlator.cmod.box64.Box64PresetManager;
import com.winlator.cmod.core.DefaultVersion;
import com.winlator.cmod.core.EnvVars;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * What Box64's presets give a 32-bit game on the bundled WOWBox64 (wowbox64.dll 0.4.2, under an arm64ec Wine). It reads
 * every variable into one buffer and does not end the text (its GetEnvironmentVariableA, seen in the dll too), so a
 * value keeps the last digits of a longer one read before it. ptitSeb/box64 issue 4585: fixed on 22/10/2026, in no
 * release yet.
 */
public class AgvnBox64PresetTest {
    /** The numbers our presets set, in the order WOWBox64 0.4.2 reads them, each with its default and highest value. */
    private static final Object[][] NUMBERS = {{"DYNAREC_BIGBLOCK", 2, 3}, {"DYNAREC_CALLRET", 0, 2},
            {"DYNAREC_FASTROUND", 1, 2}, {"DYNAREC_FORWARD", 128, 1024}, {"DYNAREC_SAFEFLAGS", 1, 2},
            {"DYNAREC_STRONGMEM", 0, 4}, {"DYNAREC_X87DOUBLE", 0, 2}, {"AVX", 2, 2}};

    /** The numbers WOWBox64 0.4.2 takes from a preset; one out of range is its default. */
    private static Map<String, Integer> read(String preset) {
        EnvVars env = Box64PresetManager.getEnvVars("box64", null, preset);
        Map<String, Integer> taken = new HashMap<>();
        char[] buffer = new char[16];
        for (Object[] number : NUMBERS) {
            String value = env.get("BOX64_" + number[0]);
            value.getChars(0, value.length(), buffer, 0); // over the last one, no end written
            int n = 0;
            for (int i = 0; Character.isDigit(buffer[i]); i++) n = n * 10 + buffer[i] - '0';
            boolean kept = !value.isEmpty() && n <= (Integer) number[2];
            taken.put((String) number[0], kept ? n : (Integer) number[1]);
        }
        return taken;
    }

    private static void check(String preset, int safeFlags, int strongMem, int x87Double, int avx) {
        Map<String, Integer> taken = read(preset);
        assertEquals(preset, safeFlags, (int) taken.get("DYNAREC_SAFEFLAGS"));
        assertEquals(preset, strongMem, (int) taken.get("DYNAREC_STRONGMEM"));
        assertEquals(preset, x87Double, (int) taken.get("DYNAREC_X87DOUBLE"));
        assertEquals(preset, avx, (int) taken.get("AVX"));
    }

    @Test
    public void theStablePresetsStrictValuesReachA32BitGame() {
        check(Box64Preset.STABILITY, 2, 2, 1, 0); // it was 1, 0, 0, 2 as for the others: Box64's defaults
        assertEquals("as when it was sent", 128, (int) read(Box64Preset.STABILITY).get("DYNAREC_FORWARD"));
        assertEquals(0, (int) read(Box64Preset.STABILITY).get("DYNAREC_BIGBLOCK"));
    }

    /** WAIT=0 lets a thread go on in Box64's interpreter while code is translated: a 32-bit game died there, or hung. */
    @Test
    public void noPresetLeavesTheTranslatedCodeForTheInterpreter() {
        for (String preset : new String[]{Box64Preset.STABILITY, Box64Preset.COMPATIBILITY, Box64Preset.INTERMEDIATE,
                Box64Preset.PERFORMANCE})
            assertEquals(preset, "1", Box64PresetManager.getEnvVars("box64", null, preset).get("BOX64_DYNAREC_WAIT"));
    }

    @Test
    public void gamesOnTheOtherPresetsRunAsBefore() {
        for (String preset : new String[]{Box64Preset.COMPATIBILITY, Box64Preset.INTERMEDIATE, Box64Preset.PERFORMANCE})
            check(preset, 1, 0, 0, 2);
        assertEquals("a newer WOWBox64 may end its texts: Compatibility's and Intermediate's strict values then count, "
                + "and slow down games that run fast. Set them to what is checked above first.", "0.4.2", DefaultVersion.WOWBOX64);
    }
}
