/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** The larger set of MIDI instruments: which games are offered it, and what plays before and after its download. */
public class AgvnMidiSoundTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String name, String library, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        Files.write(new File(dir, "Game.ini").toPath(),
                ("[Game]\r\nLibrary=" + library + "\r\nTitle=x\r\n").getBytes(StandardCharsets.UTF_8));
        for (String f : files) {
            File file = new File(dir, f);
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), new byte[]{1});
        }
        return dir;
    }

    @Test
    public void onlyAGameWithMidiMusicIsAsked() throws Exception {
        String rgss = AgvnHtmlGame.RUNNER_RGSS;
        assertTrue("its RTP is MIDI", AgvnMidiSound.playsMidi(rgss, game("xp", "RGSS104E.dll")));
        assertFalse(AgvnMidiSound.playsMidi(rgss, game("ace", "System\\RGSS301.dll", "Audio/BGM/a.ogg")));
        assertFalse(AgvnMidiSound.playsMidi(rgss, game("none", "System\\RGSS301.dll")));
        assertTrue(AgvnMidiSound.playsMidi(rgss, game("own", "System\\RGSS301.dll", "audio/me/Fanfare.MID")));
        assertTrue(AgvnMidiSound.playsMidi(AgvnHtmlGame.RUNNER_EASYRPG, tmp.newFolder("2000")));
        assertFalse(AgvnMidiSound.playsMidi(AgvnHtmlGame.RUNNER_RENPY, tmp.newFolder("renpy")));
    }

    @Test
    public void theSmallSetPlaysUntilTheLargeOneIsWhole() throws Exception {
        AgvnParts.Part part = new AgvnParts.Part("x", "large.sf2", 4, "", true);
        File own = new File(tmp.getRoot(), "own.sf2"), large = new File(tmp.getRoot(), "large.sf2");
        assertEquals(own, AgvnMidiSound.font(part, large, own));
        Files.write(large.toPath(), new byte[3]);
        assertEquals("another file", own, AgvnMidiSound.font(part, large, own));
        Files.write(large.toPath(), new byte[4]);
        assertEquals(large, AgvnMidiSound.font(part, large, own));
        AgvnParts.Part unpublished = new AgvnParts.Part("x", "large.sf2", 0, "", true);
        assertEquals("a missing file is as long as an unpublished one", own,
                AgvnMidiSound.font(unpublished, new File(tmp.getRoot(), "none"), own));
    }

    @Test
    public void nothingIsOfferedBeforeItIsPublished() throws Exception {
        AgvnParts.Part part = AgvnMidiSound.PART;
        assertEquals("the two values are written together", part.published(), part.sha256.matches("[0-9a-f]{64}"));
        assertEquals(part.published(), AgvnMidiSound.offered(AgvnHtmlGame.RUNNER_EASYRPG, tmp.getRoot().getPath()));
        assertTrue("its download is not swept away", Arrays.asList(AgvnParts.ALL).contains(part) && part.kept);
    }
}
