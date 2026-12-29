/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.List;

/** The two ways a game's MIDI music ends in silence are told apart by the game's files. */
public class AgvnMidiFixTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File game(String... files) throws Exception {
        File dir = tmp.newFolder();
        for (String name : files) {
            File f = new File(dir, name);
            f.getParentFile().mkdirs();
            assertTrue(name, f.createNewFile());
        }
        return dir;
    }

    @Test
    public void midiFilesAreFoundWhereGamesKeepThem() throws Exception {
        assertTrue(AgvnMidiFix.hasMidi(game("Game.exe", "Audio/BGM/town.MID")));
        assertTrue(AgvnMidiFix.hasMidi(game("game.exe", "data/sound/bgm/a.midi")));
        assertTrue(AgvnMidiFix.hasMidi(game("title.mid")));
        assertFalse(AgvnMidiFix.hasMidi(game("Game.exe", "Audio/BGM/town.ogg", "middle.txt")));
        assertFalse("too deep to be the game's music", AgvnMidiFix.hasMidi(game("a/b/c/d/e.mid")));
        assertFalse(AgvnMidiFix.hasMidi(null));
        assertFalse(AgvnMidiFix.hasMidi(new File(tmp.getRoot(), "gone")));
    }

    @Test
    public void rpgMaker2000PlaysThroughWinmmWhichNoWineCures() throws Exception {
        assertFalse(AgvnMidiFix.needsNewerWine(game("RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Music/a.mid")));
        assertTrue("RPG Maker XP", AgvnMidiFix.needsNewerWine(game("Game.exe", "Game.rgssad", "Audio/BGM/a.mid")));
        assertFalse("no MIDI at all", AgvnMidiFix.needsNewerWine(game("Game.exe", "Game.rgssad", "Audio/BGM/a.ogg")));
    }

    @Test
    public void onlyOverSoundThePlayerReports() throws Exception {
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all())
            assertEquals(p.id, p.id.equals(AgvnWine11Fix.SOUND), p.fixes.contains(AgvnMidiFix.FIX));
        List<String> sound = AgvnDoctorTest.catalog.byId(AgvnWine11Fix.SOUND).fixes;
        assertTrue("the move to another Wine after what costs nothing", sound.indexOf("audio-other") < sound.indexOf(AgvnWine10Fix.ID));
        assertTrue("the settings bring it back", AgvnGoodConfig.KEYS.contains(AgvnMidiFix.EXTRA));
        assertFalse(AgvnAutoRules.FIXES.contains(AgvnMidiFix.FIX) || AgvnAutoRules.SLOWER.contains(AgvnMidiFix.FIX));
        assertFalse("mkxp-z and EasyRPG play MIDI by themselves", AgvnFixes.fits(AgvnMidiFix.FIX, AgvnHtmlGame.RUNNER_EASYRPG));
    }
}
