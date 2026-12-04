/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The parts of an SF2 sound font that {@link AgvnDls} turns into a DLS collection: the presets, each with its zones
 * as a player sounds them (the generators of the preset and of the instrument already combined, SoundFont 2.04
 * section 9.4), and the samples. Modulators are not read: the synthesizer that plays the result has its own. Pure
 * Java.
 */
final class AgvnSf2 {
    /** Generator numbers (SoundFont 2.04, section 8.1.3). */
    static final int START_OFS = 0, END_OFS = 1, LOOP_START_OFS = 2, LOOP_END_OFS = 3, START_COARSE = 4,
            MOD_LFO_TO_PITCH = 5, VIB_LFO_TO_PITCH = 6, MOD_ENV_TO_PITCH = 7, FILTER_FC = 8, FILTER_Q = 9,
            MOD_LFO_TO_FILTER = 10, MOD_ENV_TO_FILTER = 11, END_COARSE = 12, MOD_LFO_TO_VOLUME = 13, CHORUS = 15,
            REVERB = 16, PAN = 17, DELAY_MOD_LFO = 21, FREQ_MOD_LFO = 22, DELAY_VIB_LFO = 23, FREQ_VIB_LFO = 24,
            DELAY_MOD_ENV = 25, ATTACK_MOD_ENV = 26, HOLD_MOD_ENV = 27, DECAY_MOD_ENV = 28, SUSTAIN_MOD_ENV = 29,
            RELEASE_MOD_ENV = 30, DELAY_VOL_ENV = 33, ATTACK_VOL_ENV = 34, HOLD_VOL_ENV = 35, DECAY_VOL_ENV = 36,
            SUSTAIN_VOL_ENV = 37, RELEASE_VOL_ENV = 38, INSTRUMENT = 41, KEY_RANGE = 43, VEL_RANGE = 44,
            LOOP_START_COARSE = 45, KEYNUM = 46, VELOCITY = 47, ATTENUATION = 48, LOOP_END_COARSE = 50,
            COARSE_TUNE = 51, FINE_TUNE = 52, SAMPLE_ID = 53, SAMPLE_MODES = 54, SCALE_TUNING = 56,
            EXCLUSIVE_CLASS = 57, ROOT_KEY = 58, GENS = 61;
    /** A key or velocity range as the file keeps it, low in the low byte: this one is "all". */
    private static final int ALL = 127 << 8;
    /** Generators a preset zone cannot change (section 8.1.2), the ranges, and the two that only link. */
    private static final int[] INSTRUMENT_ONLY = {START_OFS, END_OFS, LOOP_START_OFS, LOOP_END_OFS, START_COARSE,
            END_COARSE, LOOP_START_COARSE, LOOP_END_COARSE, KEYNUM, VELOCITY, SAMPLE_MODES, EXCLUSIVE_CLASS, ROOT_KEY,
            KEY_RANGE, VEL_RANGE, INSTRUMENT, SAMPLE_ID};
    /** The times that are "at once" (-12000 timecents) where a font says nothing. */
    private static final int[] AT_ONCE = {DELAY_MOD_LFO, DELAY_VIB_LFO, DELAY_MOD_ENV, ATTACK_MOD_ENV, HOLD_MOD_ENV,
            DECAY_MOD_ENV, RELEASE_MOD_ENV, DELAY_VOL_ENV, ATTACK_VOL_ENV, HOLD_VOL_ENV, DECAY_VOL_ENV,
            RELEASE_VOL_ENV};
    private static final int ROM_SAMPLE = 0x8000, LINKED = 2 | 4;

    static final class Sample {
        /** Positions in {@link #pcm}, in samples: the data is [start, end), the loop [loopStart, loopEnd). */
        int start, end, loopStart, loopEnd, rate, key, correction;
        /** One side of a stereo pair. */
        boolean linked;
    }

    static final class Zone {
        int keyLo, keyHi, velLo, velHi, sample;
        int[] gen;
    }

    static final class Preset {
        String name;
        int bank, program;
        final List<Zone> zones = new ArrayList<>();
    }

    final List<Preset> presets = new ArrayList<>();
    Sample[] samples;
    /** The sample data: 16-bit little-endian, mono. */
    ByteBuffer pcm;
    private ByteBuffer pbag, pgen, inst, ibag, igen;

    private AgvnSf2() {}

    static AgvnSf2 read(ByteBuffer file) throws IOException {
        ByteBuffer b = file.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        boolean sf2 = b.limit() >= 12 && "RIFF".equals(text(b, 0, 4)) && "sfbk".equals(text(b, 8, 4));
        if (!sf2) throw new IOException("not an SF2 sound font");
        Map<String, ByteBuffer> chunks = new HashMap<>();
        collect(b, 12, Math.min(b.limit(), 8 + (b.getInt(4) & 0xffffffffL)), chunks);
        AgvnSf2 sf = new AgvnSf2();
        ByteBuffer phdr = need(chunks, "phdr", 38), shdr = need(chunks, "shdr", 46);
        sf.pbag = need(chunks, "pbag", 4);
        sf.pgen = need(chunks, "pgen", 4);
        sf.inst = need(chunks, "inst", 22);
        sf.ibag = need(chunks, "ibag", 4);
        sf.igen = need(chunks, "igen", 4);
        sf.pcm = need(chunks, "smpl", 2); // a font with 24-bit samples keeps the low bytes apart, in "sm24"
        sf.samples = new Sample[shdr.limit() / 46 - 1];
        for (int i = 0; i < sf.samples.length; i++) sf.samples[i] = sample(shdr, i * 46, sf.pcm.limit() / 2);
        for (int p = 0; p + 1 < phdr.limit() / 38; p++) {
            Preset preset = new Preset();
            preset.name = text(phdr, p * 38, 20).trim();
            preset.program = u16(phdr, p * 38 + 20);
            preset.bank = u16(phdr, p * 38 + 22);
            sf.zones(preset, u16(phdr, p * 38 + 24), u16(phdr, p * 38 + 38 + 24));
            if (!preset.zones.isEmpty()) sf.presets.add(preset);
        }
        return sf;
    }

    /** The preset's zones in bags [from, to): each with an instrument, over the first one when it has none. */
    private void zones(Preset preset, int from, int to) {
        int[] global = new int[GENS];
        global[KEY_RANGE] = global[VEL_RANGE] = ALL;
        for (int bag = from; bag < to && bag + 1 < pbag.limit() / 4; bag++) {
            int[] zone = global.clone();
            if (gens(pbag, pgen, bag, zone) != INSTRUMENT) {
                if (bag == from) global = zone;
                continue;
            }
            int i = zone[INSTRUMENT];
            if (i < 0 || i + 1 >= inst.limit() / 22) continue;
            instrument(preset, zone, u16(inst, i * 22 + 20), u16(inst, i * 22 + 22 + 20));
        }
    }

    private void instrument(Preset preset, int[] presetZone, int from, int to) {
        int[] global = new int[GENS];
        global[KEY_RANGE] = global[VEL_RANGE] = ALL;
        global[FILTER_FC] = 13500;
        global[SCALE_TUNING] = 100;
        global[KEYNUM] = global[VELOCITY] = global[ROOT_KEY] = -1;
        for (int g : AT_ONCE) global[g] = -12000;
        for (int bag = from; bag < to && bag + 1 < ibag.limit() / 4; bag++) {
            int[] gen = global.clone();
            if (gens(ibag, igen, bag, gen) != SAMPLE_ID) {
                if (bag == from) global = gen;
                continue;
            }
            Zone z = new Zone();
            z.sample = gen[SAMPLE_ID];
            z.keyLo = Math.max(gen[KEY_RANGE] & 0xff, presetZone[KEY_RANGE] & 0xff);
            z.keyHi = Math.min(Math.min(gen[KEY_RANGE] >> 8, presetZone[KEY_RANGE] >> 8), 127);
            z.velLo = Math.max(gen[VEL_RANGE] & 0xff, presetZone[VEL_RANGE] & 0xff);
            z.velHi = Math.min(Math.min(gen[VEL_RANGE] >> 8, presetZone[VEL_RANGE] >> 8), 127);
            boolean none = z.sample < 0 || z.sample >= samples.length || samples[z.sample] == null;
            if (none || z.keyLo > z.keyHi || z.velLo > z.velHi) continue;
            for (int g = 0; g < GENS; g++) gen[g] += presetZone[g];
            for (int g : INSTRUMENT_ONLY) gen[g] -= presetZone[g];
            z.gen = gen;
            preset.zones.add(z);
        }
    }

    /** Reads the generators of {@code bag} over {@code into}; the last one's number, -1 for none. */
    private static int gens(ByteBuffer bags, ByteBuffer gens, int bag, int[] into) {
        int last = -1;
        for (int g = u16(bags, bag * 4); g < u16(bags, bag * 4 + 4) && g < gens.limit() / 4; g++) {
            last = u16(gens, g * 4);
            if (last >= GENS) continue;
            boolean unsigned = last == KEY_RANGE || last == VEL_RANGE || last == INSTRUMENT || last == SAMPLE_ID;
            into[last] = unsigned ? u16(gens, g * 4 + 2) : gens.getShort(g * 4 + 2);
        }
        return last;
    }

    /** The sample header at {@code o}; null for one that cannot be played (in ROM, or outside the data). */
    private static Sample sample(ByteBuffer shdr, int o, int frames) {
        Sample s = new Sample();
        s.start = shdr.getInt(o + 20);
        s.end = shdr.getInt(o + 24);
        s.loopStart = shdr.getInt(o + 28);
        s.loopEnd = shdr.getInt(o + 32);
        s.rate = shdr.getInt(o + 36);
        s.key = shdr.get(o + 40) & 0xff;
        s.correction = shdr.get(o + 41);
        s.linked = (u16(shdr, o + 44) & LINKED) != 0;
        boolean rom = (u16(shdr, o + 44) & ROM_SAMPLE) != 0;
        return rom || s.start < 0 || s.start >= s.end || s.end > frames || s.rate <= 0 ? null : s;
    }

    /** The chunks from {@code at} to {@code end} by id, those inside a LIST too. */
    private static void collect(ByteBuffer b, long at, long end, Map<String, ByteBuffer> into) throws IOException {
        while (at + 8 <= end) {
            String id = text(b, (int) at, 4);
            long size = b.getInt((int) at + 4) & 0xffffffffL;
            if (at + 8 + size > end) throw new IOException("SF2 chunk " + id + " runs past the end of the file");
            if (id.equals("LIST")) {
                collect(b, at + 12, at + 8 + size, into);
            } else {
                ByteBuffer d = b.duplicate();
                d.limit((int) (at + 8 + size)).position((int) at + 8);
                into.put(id, d.slice().order(ByteOrder.LITTLE_ENDIAN));
            }
            at += 8 + size + (size & 1);
        }
    }

    private static ByteBuffer need(Map<String, ByteBuffer> chunks, String id, int record) throws IOException {
        ByteBuffer b = chunks.get(id);
        if (b == null || b.limit() < record) throw new IOException("SF2 without " + id);
        return b;
    }

    private static int u16(ByteBuffer b, int at) {
        return b.getShort(at) & 0xffff;
    }

    /** A name of up to {@code max} characters, zero-terminated. */
    private static String text(ByteBuffer b, int at, int max) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < max && b.get(at + i) != 0; i++) s.append((char) (b.get(at + i) & 0x7f));
        return s.toString();
    }
}
