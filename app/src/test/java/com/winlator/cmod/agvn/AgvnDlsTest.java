/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.WineRegistryEditor;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;

/**
 * DirectMusic's MIDI music had no instruments (01/12/2026): the app's SF2 sound font goes to Wine as a DLS
 * collection. What Wine's reader needs of the file is checked here; that it sounds, by scripts/agvn/directmusic.
 */
public class AgvnDlsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final File FONT = new File("src/main/assets/soundfonts/wt_210k_G.sf2");

    @Test
    public void theAppsSoundFontBecomesACollectionWineReads() throws Exception {
        AgvnSf2 sf2 = AgvnSf2.read(ByteBuffer.wrap(Files.readAllBytes(FONT.toPath())));
        assertEquals("128 instruments and the drum kits", 132, sf2.presets.size());
        File out = tmp.newFile("gm.dls");
        assertEquals(132, AgvnDls.write(sf2, "test", AgvnMidiBank.CREDIT, out));
        String text = new String(Files.readAllBytes(out.toPath()), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertTrue("the makers stay named in what is made from their work", text.contains("Sonic Network, Inc."));
        AgvnDlsFile dls = new AgvnDlsFile(Files.readAllBytes(out.toPath()));
        assertEquals("the RIFF size is the file's", out.length() - 8, dls.riffSize);
        assertEquals(132, dls.instruments.size());
        assertEquals(dls.instruments.size(), dls.count);
        boolean[] melodic = new boolean[128];
        int drumKits = 0;
        for (AgvnDlsFile.Instrument i : dls.instruments) {
            if (i.bank == 0x80000000) drumKits++;
            else if (i.bank == 0) melodic[i.program] = true;
            assertEquals(i.name, i.regions.size(), i.regionCount);
            assertFalse(i.name, i.regions.isEmpty());
            for (AgvnDlsFile.Region r : i.regions) {
                assertEquals("rgnh as DLS level 1 has it", 12, r.headerSize);
                assertTrue(i.name, r.keyLo <= r.keyHi && r.keyHi <= 127 && r.velLo <= r.velHi && r.velHi <= 127);
                assertTrue(i.name, r.unityNote >= 0 && r.unityNote <= 127 && Math.abs(r.fineTune) <= 50);
                int[] wave = dls.waves.get(r.wave);
                assertTrue(i.name + ": the loop lies in the wave", r.loopStart + r.loopLength <= wave[1]);
                assertTrue(i.name, wave[0] >= 8000 && wave[0] <= 48000 && wave[1] >= 8);
            }
        }
        for (int p = 0; p < 128; p++) assertTrue("General MIDI program " + p, melodic[p]);
        assertTrue(drumKits >= 1);
        assertEquals("every sample is written once", sf2.samples.length, dls.waves.size());
    }

    @Test
    public void aZoneKeepsItsPitchThroughUnityNoteAndFineTune() {
        AgvnSf2.Zone z = new AgvnSf2.Zone();
        z.gen = new int[AgvnSf2.GENS];
        z.gen[AgvnSf2.SCALE_TUNING] = 100;
        z.gen[AgvnSf2.ROOT_KEY] = -1;
        AgvnSf2.Sample s = new AgvnSf2.Sample();
        s.key = 60;
        assertArrayEquals(new int[]{60, 0}, AgvnDlsArt.tuning(z, s, 72));
        z.gen[AgvnSf2.ROOT_KEY] = 64;
        z.gen[AgvnSf2.COARSE_TUNE] = 12;
        z.gen[AgvnSf2.FINE_TUNE] = -30;
        s.correction = 5;
        assertArrayEquals("an octave up, a quarter tone down", new int[]{52, -25}, AgvnDlsArt.tuning(z, s, 72));
        z.gen[AgvnSf2.COARSE_TUNE] = 0;
        z.gen[AgvnSf2.FINE_TUNE] = 70;
        s.correction = 0;
        assertArrayEquals("the nearest key takes it", new int[]{63, -30}, AgvnDlsArt.tuning(z, s, 72));
        // a drum that sounds the same on every key: each key gets the unity note that leaves it where it is
        z.gen[AgvnSf2.FINE_TUNE] = 0;
        z.gen[AgvnSf2.SCALE_TUNING] = 0;
        assertArrayEquals(new int[]{70, 0}, AgvnDlsArt.tuning(z, s, 70));
        assertArrayEquals(new int[]{50, 0}, AgvnDlsArt.tuning(z, s, 50));
        z.gen[AgvnSf2.SCALE_TUNING] = 50;
        assertArrayEquals("half a semitone a key: 6 keys up is 3 semitones", new int[]{67, 0},
                AgvnDlsArt.tuning(z, s, 70));
        z.gen[AgvnSf2.SCALE_TUNING] = 100;
        z.gen[AgvnSf2.ROOT_KEY] = 2;
        z.gen[AgvnSf2.COARSE_TUNE] = 5;
        assertArrayEquals("no key below 0: the rest is fine tune", new int[]{0, 300}, AgvnDlsArt.tuning(z, s, 60));
    }

    @Test
    public void aFileThatIsNoSoundFontIsRefused() {
        byte[] wav = "RIFF\4\0\0\0WAVE".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        File dls = new File(tmp.getRoot(), "usr/share/agvn/" + AgvnMidiBank.FILE);
        assertFalse(AgvnMidiBank.make(ByteBuffer.wrap(wav), "x.sf2", "", dls));
        assertFalse("nothing half-made is left", dls.exists() || new File(dls.getPath() + ".part").exists());
        byte[] cut = java.util.Arrays.copyOf(readFont(), 400_000);
        assertFalse(AgvnMidiBank.make(ByteBuffer.wrap(cut), "cut.sf2", "", dls));
        assertFalse(dls.exists());
    }

    @Test
    public void theCollectionIsMadeAndAnEarlierOneGoes() throws Exception {
        File dir = new File(tmp.getRoot(), AgvnMidiBank.DIR);
        File dls = new File(dir, AgvnMidiBank.FILE), older = new File(dir, "gm-0.dls");
        assertTrue(dir.mkdirs() && older.createNewFile());
        assertTrue(AgvnMidiBank.make(ByteBuffer.wrap(readFont()), "wt_210k_G.sf2", AgvnMidiBank.CREDIT, dls));
        assertTrue(dls.length() > 1_000_000);
        assertFalse("an earlier version's file goes", older.exists());
        assertEquals("Z:\\usr\\share\\agvn\\" + AgvnMidiBank.FILE, AgvnMidiBank.path());
    }

    @Test
    public void theCollectionIsNamedToWineOnce() throws Exception {
        // WineRegistryEditor saves by renaming over system.reg, which a Windows PC's file system refuses
        Assume.assumeTrue("rename-over needs a POSIX file system", File.separatorChar == '/');
        File reg = tmp.newFile("system.reg");
        String empty = "WINE REGISTRY Version 2\n;; All keys relative to \\\\Machine\n\n#arch=win64\n";
        Files.write(reg.toPath(), empty.getBytes());
        assertTrue(AgvnMidiBank.register(reg, AgvnMidiBank.path()));
        assertFalse("named already: system.reg is left alone", AgvnMidiBank.register(reg, AgvnMidiBank.path()));
        try (WineRegistryEditor editor = new WineRegistryEditor(reg)) {
            for (String key : AgvnMidiBank.KEYS) {
                assertEquals(key, AgvnMidiBank.path(), editor.getStringValue(key, AgvnMidiBank.VALUE));
            }
            // an earlier version of the app's own collection gives way; a collection the player named stays
            editor.setStringValue(AgvnMidiBank.KEYS[0], AgvnMidiBank.VALUE, "Z:\\usr\\share\\agvn\\gm-0.dls");
            editor.setStringValue(AgvnMidiBank.KEYS[1], AgvnMidiBank.VALUE, "C:\\music\\mine.dls");
        }
        assertTrue(AgvnMidiBank.register(reg, AgvnMidiBank.path()));
        try (WineRegistryEditor editor = new WineRegistryEditor(reg)) {
            assertEquals(AgvnMidiBank.path(), editor.getStringValue(AgvnMidiBank.KEYS[0], AgvnMidiBank.VALUE));
            assertEquals("C:\\music\\mine.dls", editor.getStringValue(AgvnMidiBank.KEYS[1], AgvnMidiBank.VALUE));
        }
    }

    private static byte[] readFont() {
        try {
            return Files.readAllBytes(FONT.toPath());
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }
}
