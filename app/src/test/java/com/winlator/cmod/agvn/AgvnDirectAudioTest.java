/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.container.Container;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** The direct sound path of the Proton 10 and 11 packages: only where all of it is there, and only as a fix. */
public class AgvnDirectAudioTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void onlyAWineThatHasAllOfIt() throws IOException {
        File wine = tmp.newFolder("proton"), root = tmp.newFolder("home");
        String[] files = {wine + "/lib/wine/aarch64-unix/winedirectaudio.so",
                root + "/.wine/drive_c/windows/system32/winedirectaudio.drv",
                root + "/.wine/drive_c/windows/syswow64/winedirectaudio.drv"};
        for (String file : files) {
            assertFalse("before " + file, AgvnDirectAudio.there(wine, root));
            File f = new File(file);
            assertTrue(f.getParentFile().mkdirs() && f.createNewFile());
        }
        assertTrue(AgvnDirectAudio.there(wine, root));
        assertFalse("Wine is not on the phone", AgvnDirectAudio.there(null, root));
        assertFalse("Proton 9", AgvnDirectAudio.there(tmp.newFolder("proton9"), root));
    }

    @Test
    public void aGameBackOnProton9PlaysThroughPulseAudio() throws IOException {
        File home = tmp.newFolder("home");
        assertEquals(Container.DEFAULT_AUDIO_DRIVER, AgvnDirectAudio.atLaunch("directaudio", tmp.getRoot().getPath(), home));
        for (String other : Arrays.asList("alsa", "pulseaudio", "pulse-audio-gn"))
            assertEquals(other, AgvnDirectAudio.atLaunch(other, tmp.getRoot().getPath(), home));
    }

    @Test
    public void afterTheTwoTheAppAlwaysHasAndInNoList() throws IOException {
        AgvnDoctorTest.load();
        assertEquals(Arrays.asList(AgvnMidiFix.FIX, "audio-other", AgvnDirectAudio.FIX),
                AgvnDoctorTest.catalog.byId("report-sound").fixes.subList(1, 4));
        assertFalse("not a Chạy nhẹ game, which has no Wine", AgvnFixes.fits(AgvnDirectAudio.FIX, AgvnHtmlGame.RUNNER_RGSS));
        assertEquals("a second try goes back to a known way", "alsa", AgvnRepairFixes.otherAudio(AgvnDirectAudio.DRIVER));
        String choices = new String(Files.readAllBytes(new File("src/main/res/values/arrays.xml").toPath()), StandardCharsets.UTF_8);
        assertFalse(choices.contains("DirectAudio"));
    }
}
