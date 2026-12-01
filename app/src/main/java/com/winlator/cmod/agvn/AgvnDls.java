/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes an SF2 sound font as a DLS collection for Wine's DirectMusic, which plays a game's MIDI music from one: its
 * "default GM collection". Wine has none of its own, so that music was silent, and it does not sound an SF2 it is
 * given (tried with Proton 9's and Proton 10's own DLLs, 01/12/2026: docs/agvn/nhac-midi.md).
 *
 * <p>What Wine reads is DLS level 1 ("rgn ", "art1"), and for a note it plays one region only, the first whose keys
 * and velocities hold the note. So the zones of a preset go over in their order, those that could never sound left
 * out, and where SF2 layers two samples on a note the first is heard. Pure Java.
 */
final class AgvnDls {
    /** Raised when the file this writes changes: {@link AgvnMidiBank} then makes it again. */
    static final int VERSION = 1;
    private static final int DRUM_BANK = 128, DRUMS = 0x80000000, LOOP_FORWARD = 0, LOOP_UNTIL_RELEASE = 1;
    /** The shortest sample worth a region, in samples. */
    private static final int SHORTEST = 8;
    /** The bytes of a wave in the pool before its samples: the LIST, "fmt " and the head of "data". */
    private static final int WAVE_HEAD = 12 + 8 + 18 + 8;

    private final AgvnSf2 sf2;
    private final AgvnRiffOut instruments = new AgvnRiffOut();
    /** The waves of the pool, each {start, end, rate} in the sound font's data, and where each one is in it. */
    private final List<int[]> pool = new ArrayList<>();
    private final Map<Long, Integer> waves = new HashMap<>();
    private int count;

    private AgvnDls(AgvnSf2 sf2) {
        this.sf2 = sf2;
    }

    /** Writes {@code sf2} to {@code out} under its makers' {@code credit}; returns how many instruments it holds. */
    static int write(AgvnSf2 sf2, String name, String credit, File out) throws IOException {
        AgvnDls dls = new AgvnDls(sf2);
        for (AgvnSf2.Preset preset : sf2.presets) dls.instrument(preset);
        if (dls.count == 0) throw new IOException("no instrument could be converted");
        AgvnRiffOut head = new AgvnRiffOut(), table = new AgvnRiffOut(), info = new AgvnRiffOut();
        head.tag("DLS ").chunk("colh").i32(dls.count).end();
        table.chunk("ptbl").i32(8).i32(dls.pool.size());
        long waveBytes = 0;
        for (int[] w : dls.pool) {
            table.i32((int) waveBytes);
            waveBytes += WAVE_HEAD + (w[1] - w[0]) * 2L;
        }
        table.end();
        info.list("INFO").text("INAM", name).text("ICOP", credit).text("ISFT", "AGVN Player").end();
        long total = head.size() + 12L + dls.instruments.size() + table.size() + 12 + waveBytes + info.size();
        if (total > Integer.MAX_VALUE) throw new IOException("sound font too large");
        try (OutputStream o = new BufferedOutputStream(new FileOutputStream(out), 1 << 16)) {
            AgvnRiffOut riff = new AgvnRiffOut();
            riff.tag("RIFF").i32((int) total);
            riff.writeTo(o);
            head.writeTo(o);
            new AgvnRiffOut().tag("LIST").i32(4 + dls.instruments.size()).tag("lins").writeTo(o);
            dls.instruments.writeTo(o);
            table.writeTo(o);
            new AgvnRiffOut().tag("LIST").i32((int) (4 + waveBytes)).tag("wvpl").writeTo(o);
            byte[] copy = new byte[1 << 16];
            for (int[] w : dls.pool) dls.wave(o, w[0], w[1], w[2], copy);
            info.writeTo(o);
        }
        return dls.count;
    }

    private void instrument(AgvnSf2.Preset preset) {
        AgvnRiffOut regions = new AgvnRiffOut();
        boolean[] taken = new boolean[128 * 128];
        int n = 0;
        for (AgvnSf2.Zone z : preset.zones) {
            AgvnSf2.Sample s = sf2.samples[z.sample];
            if (z.gen[AgvnSf2.SCALE_TUNING] == 100) {
                n += region(regions, z, s, z.keyLo, z.keyHi, taken);
            } else {
                // the synthesizer has one scale, 100 cents a key: a key of its own gets each the pitch it should have
                for (int key = z.keyLo; key <= z.keyHi; key++) n += region(regions, z, s, key, key, taken);
            }
        }
        if (n == 0) return;
        boolean drums = preset.bank == DRUM_BANK;
        instruments.list("ins ").chunk("insh").i32(n).i32(drums ? DRUMS : (preset.bank & 0x7f) << 8)
                .i32(preset.program & 0x7f).end();
        instruments.list("lrgn").add(regions).end();
        instruments.list("INFO").text("INAM", preset.name.isEmpty() ? "Preset" : preset.name).end().end();
        count++;
    }

    /** One region for keys [keyLo, keyHi] of the zone; 0 when every note of it already has one, or it has no sound. */
    private int region(AgvnRiffOut out, AgvnSf2.Zone z, AgvnSf2.Sample s, int keyLo, int keyHi, boolean[] taken) {
        int[] g = z.gen;
        int frames = sf2.pcm.limit() / 2;
        int start = AgvnDlsArt.clamp(s.start + g[AgvnSf2.START_OFS] + g[AgvnSf2.START_COARSE] * 32768, 0, frames);
        int end = AgvnDlsArt.clamp(s.end + g[AgvnSf2.END_OFS] + g[AgvnSf2.END_COARSE] * 32768, 0, frames);
        if (end - start < SHORTEST) return 0;
        boolean fresh = false;
        for (int key = keyLo; key <= keyHi; key++) {
            for (int vel = z.velLo; vel <= z.velHi; vel++) {
                fresh |= !taken[key * 128 + vel];
                taken[key * 128 + vel] = true;
            }
        }
        if (!fresh) return 0;
        Integer wave = waves.get((long) start << 32 | end);
        if (wave == null) {
            waves.put((long) start << 32 | end, wave = pool.size());
            pool.add(new int[]{start, end, s.rate});
        }
        int loopStart = s.loopStart + g[AgvnSf2.LOOP_START_OFS] + g[AgvnSf2.LOOP_START_COARSE] * 32768 - start;
        int loopEnd = s.loopEnd + g[AgvnSf2.LOOP_END_OFS] + g[AgvnSf2.LOOP_END_COARSE] * 32768 - start;
        int mode = g[AgvnSf2.SAMPLE_MODES] & 3;
        boolean loop = (mode == 1 || mode == 3) && loopStart >= 0 && loopEnd > loopStart && loopEnd <= end - start;
        int[] tuning = AgvnDlsArt.tuning(z, s, keyLo);
        out.list("rgn ");
        out.chunk("rgnh").i16(keyLo).i16(keyHi).i16(z.velLo).i16(z.velHi).i16(0)
                .i16(AgvnDlsArt.clamp(g[AgvnSf2.EXCLUSIVE_CLASS], 0, 0xffff)).end();
        out.chunk("wsmp").i32(20).i16(tuning[0]).i16(tuning[1]).i32(0).i32(0).i32(loop ? 1 : 0);
        int type = mode == 3 ? LOOP_UNTIL_RELEASE : LOOP_FORWARD;
        if (loop) out.i32(16).i32(type).i32(loopStart).i32(loopEnd - loopStart);
        out.end();
        out.chunk("wlnk").i16(0).i16(0).i32(1).i32(wave).end();
        AgvnDlsArt.write(out, z, s.linked);
        out.end();
        return 1;
    }

    /** One wave of the pool: mono, 16 bits, at the sample's own rate. */
    private void wave(OutputStream o, int start, int end, int rate, byte[] copy) throws IOException {
        int bytes = (end - start) * 2;
        AgvnRiffOut h = new AgvnRiffOut();
        h.tag("LIST").i32(WAVE_HEAD - 8 + bytes).tag("wave");
        h.chunk("fmt ").i16(1).i16(1).i32(rate).i32(rate * 2).i16(2).i16(16).i16(0).end();
        h.tag("data").i32(bytes);
        h.writeTo(o);
        ByteBuffer pcm = sf2.pcm.duplicate();
        pcm.limit(end * 2).position(start * 2);
        while (pcm.hasRemaining()) {
            int n = Math.min(copy.length, pcm.remaining());
            pcm.get(copy, 0, n);
            o.write(copy, 0, n);
        }
    }
}
