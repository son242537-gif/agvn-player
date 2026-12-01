/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Reads a DLS file back the way Wine's dmusic walks it (collection.c, instrument.c, wave.c). */
final class AgvnDlsFile {
    static final class Region {
        int headerSize, keyLo, keyHi, velLo, velHi, unityNote, fineTune, loopStart, loopLength, wave;
    }

    static final class Instrument {
        String name = "";
        int regionCount, bank, program;
        final List<Region> regions = new ArrayList<>();
    }

    final ByteBuffer b;
    final long riffSize;
    int count;
    final List<Instrument> instruments = new ArrayList<>();
    /** {rate, samples} of each wave, by its place in the pool table. */
    final List<int[]> waves = new ArrayList<>();

    AgvnDlsFile(byte[] file) {
        b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals("RIFF", id(0));
        assertEquals("DLS ", id(8));
        riffSize = b.getInt(4) & 0xffffffffL;
        int[] cues = null;
        int pool = -1;
        for (int at = 12; at + 8 <= file.length; at += 8 + size(at) + (size(at) & 1)) {
            String id = id(at);
            if (id.equals("colh")) count = b.getInt(at + 8);
            if (id.equals("ptbl")) {
                assertEquals(8, b.getInt(at + 8));
                cues = new int[b.getInt(at + 12)];
                assertEquals("ptbl holds its cues and no more", 8 + 4 * cues.length, size(at));
                for (int i = 0; i < cues.length; i++) cues[i] = b.getInt(at + 16 + 4 * i);
            }
            if (id.equals("LIST") && id(at + 8).equals("lins")) {
                for (int i = at + 12; i < at + 8 + size(at); i += 8 + size(i) + (size(i) & 1)) instrument(i);
            }
            if (id.equals("LIST") && id(at + 8).equals("wvpl")) pool = at + 12;
        }
        for (int cue : cues) {
            int at = pool + cue;
            assertEquals("a cue is where a wave starts", "LISTwave", id(at) + id(at + 8));
            assertEquals("fmt ", id(at + 12));
            assertEquals("WAVEFORMATEX, which Wine copies whole", 18, size(at + 12));
            assertEquals("PCM, mono", 0x00010001, b.getInt(at + 20));
            assertEquals("data", id(at + 12 + 8 + 18));
            waves.add(new int[]{b.getInt(at + 24), size(at + 12 + 8 + 18) / 2});
        }
    }

    private void instrument(int at) {
        assertEquals("LISTins ", id(at) + id(at + 8));
        Instrument ins = new Instrument();
        for (int c = at + 12; c < at + 8 + size(at); c += 8 + size(c) + (size(c) & 1)) {
            if (id(c).equals("insh")) {
                ins.regionCount = b.getInt(c + 8);
                ins.bank = b.getInt(c + 12);
                ins.program = b.getInt(c + 16);
            } else if (id(c + 8).equals("lrgn")) {
                for (int r = c + 12; r < c + 8 + size(c); r += 8 + size(r) + (size(r) & 1)) ins.regions.add(region(r));
            } else if (id(c + 8).equals("INFO")) {
                for (int n = c + 20; b.get(n) != 0; n++) ins.name += (char) b.get(n);
            }
        }
        instruments.add(ins);
    }

    private Region region(int at) {
        assertEquals("LISTrgn ", id(at) + id(at + 8));
        Region r = new Region();
        for (int c = at + 12; c < at + 8 + size(at); c += 8 + size(c) + (size(c) & 1)) {
            if (id(c).equals("rgnh")) {
                r.headerSize = size(c);
                r.keyLo = b.getShort(c + 8);
                r.keyHi = b.getShort(c + 10);
                r.velLo = b.getShort(c + 12);
                r.velHi = b.getShort(c + 14);
            } else if (id(c).equals("wsmp")) {
                int loops = b.getInt(c + 24);
                assertEquals("wsmp is its head and its loops", 20 + 16 * loops, size(c));
                r.unityNote = b.getShort(c + 12);
                r.fineTune = b.getShort(c + 14);
                if (loops == 1) {
                    r.loopStart = b.getInt(c + 36);
                    r.loopLength = b.getInt(c + 40);
                }
            } else if (id(c).equals("wlnk")) {
                assertEquals(12, size(c));
                r.wave = b.getInt(c + 16);
            } else {
                assertEquals("LISTlart", id(c) + id(c + 8));
                assertEquals("art1", id(c + 12));
                assertEquals("art1 is its head and its connections", 8 + 12 * b.getInt(c + 24), size(c + 12));
            }
        }
        return r;
    }

    private String id(int at) {
        return new String(b.array(), at, 4, StandardCharsets.ISO_8859_1);
    }

    private int size(int at) {
        return b.getInt(at + 4);
    }
}
