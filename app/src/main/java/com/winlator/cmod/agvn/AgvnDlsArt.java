/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnSf2.*;

/**
 * How one SF2 zone sounds, said the way Wine's DirectMusic synthesizer reads a DLS region (dlls/dmsynth/synth.c, the
 * same in Proton 9 and 10): it hands a connection without source and transform straight to FluidSynth as the
 * generator of that name, in SF2's own units ("lScale / 65536"), so most values go over as they are. The two that do
 * not: a sustain level, which it reads as a percentage of full level, and the tuning, which it takes from the
 * region's unity note and fine tune only.
 *
 * <p>The low-pass filter is left open. A sound font sets it low and opens it with the note's velocity through
 * modulators of its own, which do not go over: GeneralUser GS's piano, filter kept, came out 25 dB down and dull
 * (measured through Proton 9's DLLs, 01/12/2026). Pure Java.
 */
final class AgvnDlsArt {
    private static final int LFO = 1, EG2 = 5, VIBRATO = 9;
    private static final int GAIN = 0x001, PITCH = 0x003, DLS_PAN = 0x004, DLS_CHORUS = 0x080, DLS_REVERB = 0x081,
            LFO_FREQUENCY = 0x104, LFO_DELAY = 0x105, VIB_FREQUENCY = 0x114, VIB_DELAY = 0x115,
            EG1_SUSTAIN = 0x20A, EG2_SUSTAIN = 0x30E;
    /** {destination, generator}: the times of the two envelopes, kept when longer than "at once". */
    private static final int[][] EG1 = {{0x20B, DELAY_VOL_ENV}, {0x206, ATTACK_VOL_ENV}, {0x20C, HOLD_VOL_ENV},
            {0x207, DECAY_VOL_ENV}, {0x209, RELEASE_VOL_ENV}};
    private static final int[][] EG2_TIMES = {{0x30F, DELAY_MOD_ENV}, {0x30A, ATTACK_MOD_ENV}, {0x310, HOLD_MOD_ENV},
            {0x30B, DECAY_MOD_ENV}, {0x30D, RELEASE_MOD_ENV}};
    /** SF2's "at once" for a time, in timecents. */
    private static final int AT_ONCE = -12000;
    /**
     * An SF2 attenuation counts for 0.4 of its number (the E-mu rule every SF2 player keeps); the synthesizer takes
     * the number as it is, 0.1 dB a unit (measured: 72 gave 7.2 dB, 180 gave 18).
     */
    private static final double ATTENUATION = 0.4;
    /**
     * Taken off every region's attenuation, in 0.1 dB. Wine leaves FluidSynth at its own gain of 0.2, which players
     * of SF2 music raise to 0.4 or more: without this the music sits well under a game's other sounds.
     */
    private static final int LOUDER = 60;

    private AgvnDlsArt() {}

    /** Writes the zone's "art1" chunk into {@code out}; nothing when the synthesizer's own defaults say it all. */
    static void write(AgvnRiffOut out, Zone z, boolean stereoSide) {
        int[] g = z.gen;
        AgvnRiffOut c = new AgvnRiffOut();
        int n = 0;
        for (int[] t : EG1) n += time(c, t[0], g[t[1]]);
        n += sustain(c, EG1_SUSTAIN, g[SUSTAIN_VOL_ENV]);
        n += plain(c, 0, GAIN, (int) Math.round(clamp(g[AgvnSf2.ATTENUATION], 0, 1440) * ATTENUATION) - LOUDER);
        // one side of a stereo pair: the other is not played (one region a note), so this one sits in the middle
        n += plain(c, 0, DLS_PAN, stereoSide ? 0 : clamp(g[PAN], -500, 500));
        n += plain(c, 0, DLS_REVERB, clamp(g[REVERB], 0, 1000));
        n += plain(c, 0, DLS_CHORUS, clamp(g[CHORUS], 0, 1000));
        if (g[MOD_LFO_TO_PITCH] != 0 || g[MOD_LFO_TO_VOLUME] != 0) {
            n += put(c, 0, LFO_FREQUENCY, clamp(g[FREQ_MOD_LFO], -16000, 4500));
            n += put(c, 0, LFO_DELAY, clamp(g[DELAY_MOD_LFO], AT_ONCE, 5000));
            n += plain(c, LFO, PITCH, clamp(g[MOD_LFO_TO_PITCH], -12000, 12000));
            n += plain(c, LFO, GAIN, clamp(g[MOD_LFO_TO_VOLUME], -960, 960));
        }
        if (g[VIB_LFO_TO_PITCH] != 0) {
            n += put(c, 0, VIB_FREQUENCY, clamp(g[FREQ_VIB_LFO], -16000, 4500));
            n += put(c, 0, VIB_DELAY, clamp(g[DELAY_VIB_LFO], AT_ONCE, 5000));
            n += put(c, VIBRATO, PITCH, clamp(g[VIB_LFO_TO_PITCH], -12000, 12000));
        }
        if (g[MOD_ENV_TO_PITCH] != 0) {
            for (int[] t : EG2_TIMES) n += time(c, t[0], g[t[1]]);
            n += sustain(c, EG2_SUSTAIN, g[SUSTAIN_MOD_ENV]);
            n += put(c, EG2, PITCH, clamp(g[MOD_ENV_TO_PITCH], -12000, 12000));
        }
        if (n == 0) return;
        out.list("lart").chunk("art1").i32(8).i32(n).add(c).end().end();
    }

    /**
     * {unity note, fine tune in cents} that give {@code key} the pitch SF2 gives it: (key - root) * scale tuning,
     * plus the zone's tuning and the sample's correction. The synthesizer plays (key - unity note) * 100 + fine tune.
     */
    static int[] tuning(Zone z, Sample s, int key) {
        int root = z.gen[ROOT_KEY] >= 0 && z.gen[ROOT_KEY] <= 127 ? z.gen[ROOT_KEY] : s.key <= 127 ? s.key : 60;
        int cents = z.gen[COARSE_TUNE] * 100 + z.gen[FINE_TUNE] + s.correction
                + (key - root) * (z.gen[SCALE_TUNING] - 100);
        int semitones = Math.round(cents / 100f);
        int unity = clamp(root - semitones, 0, 127);
        return new int[]{unity, cents - (root - unity) * 100};
    }

    /** A sustain level, SF2's "this much below the peak" (0.1 dB or 0.1 %), as the percentage the synthesizer reads. */
    private static int sustain(AgvnRiffOut c, int destination, int below) {
        int s = clamp(below, 0, 1000);
        if (s == 0) return 0;
        connection(c, 0, destination, (int) Math.round((1000 - s) * 6553.6));
        return 1;
    }

    private static int time(AgvnRiffOut c, int destination, int timecents) {
        return timecents > AT_ONCE ? put(c, 0, destination, clamp(timecents, AT_ONCE, 8000)) : 0;
    }

    /** A value that is nothing at 0. */
    private static int plain(AgvnRiffOut c, int source, int destination, int value) {
        return value != 0 ? put(c, source, destination, value) : 0;
    }

    private static int put(AgvnRiffOut c, int source, int destination, int value) {
        connection(c, source, destination, value << 16);
        return 1;
    }

    /** A CONNECTION: source, control, destination, transform, scale. */
    private static void connection(AgvnRiffOut c, int source, int destination, int scale) {
        c.i16(source).i16(0).i16(destination).i16(0).i32(scale);
    }

    static int clamp(int v, int low, int high) {
        return Math.max(low, Math.min(high, v));
    }
}
