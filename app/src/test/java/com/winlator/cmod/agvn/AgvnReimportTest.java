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
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** A game added again keeps what the player set (maintainer's report, 01/12/2026). */
public class AgvnReimportTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** A former entry: the player's driver options, screen, Đồ họa, keys, an added argument; DXVK as the profile gave. */
    private File entry() throws Exception {
        File f = tmp.newFile("Kameko.desktop");
        Files.write(f.toPath(), ("[Desktop Entry]\nName=Kameko\nExec=env WINEPREFIX=x wine \"y\"\nType=Application\n\n"
                + "[Extra Data]\nscreenSize=1600x900\ngraphicsDriverConfig=version=turnip26.2.0;disablePresentWait=1\n"
                + "dxwrapperConfig=version=2.3.1,async=0\naudioDriver=pulseaudio\nagvnQuality=HIGH\ncontrolsProfile=7\n"
                + "execArgs=-screen-fullscreen 0 -popupwindow\nagvnProfileArgs=-screen-fullscreen 0\n"
                + "nativeFpsLimit=30\nagvnEngine=UNITY\nagvnGameDir=/storage/emulated/0/AGVN/KAMEKO\n"
                + "uuid=abc\n").getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void theEntrysExtrasAsWritten() throws Exception {
        Map<String, String> old = AgvnReimport.extras(entry());
        assertEquals("version=turnip26.2.0;disablePresentWait=1", old.get("graphicsDriverConfig"));
        assertEquals("-screen-fullscreen 0 -popupwindow", old.get("execArgs"));
        assertFalse("the [Desktop Entry] lines are not extras", old.containsKey("Name"));
        assertTrue(AgvnReimport.extras(new File(tmp.getRoot(), "none.desktop")).isEmpty());
    }

    @Test
    public void thePlayersSettingsStay() throws Exception {
        Map<String, String> gave = new HashMap<>();
        gave.put("dxwrapperConfig", "version=2.3.1,async=0");
        gave.put("audioDriver", "alsa");
        Map<String, String> kept = AgvnReimport.kept(AgvnReimport.extras(entry()), gave);
        assertEquals("1600x900", kept.get("screenSize"));
        assertEquals("version=turnip26.2.0;disablePresentWait=1", kept.get("graphicsDriverConfig"));
        assertEquals("HIGH", kept.get(AgvnQuality.EXTRA_QUALITY));
        assertEquals("7", kept.get("controlsProfile"));
        assertEquals("30", kept.get("nativeFpsLimit"));
        assertEquals("with what the profile gave them, so a profile edited since is followed at the next start",
                "-screen-fullscreen 0", kept.get(AgvnProfileArgs.EXTRA));
        assertEquals("the player changed it from the profile's: theirs", "pulseaudio", kept.get("audioDriver"));
        assertFalse("as the profile gave it: the new profile's value stands", kept.containsKey("dxwrapperConfig"));
        assertFalse("the folder's facts are found again", kept.containsKey(AgvnGameImporter.EXTRA_ENGINE));
        assertFalse(kept.containsKey(AgvnGameImporter.EXTRA_GAME_DIR));
        assertFalse("kept as before, by the importer", kept.containsKey("uuid"));
        assertTrue("a new game: nothing", AgvnReimport.kept(Collections.emptyMap(), gave).isEmpty());
    }

    @Test
    public void savedForWhenTheGameIsAddedAgain() throws Exception {
        File root = tmp.newFolder("game-configs"), game = tmp.newFolder("KAMEKO");
        Map<String, String> extras = AgvnReimport.extras(entry());
        assertTrue(AgvnSavedConfig.save(root, k -> extras.getOrDefault(k, ""), game, "Kameko.exe"));
        Map<String, String> back = AgvnSavedConfig.load(root, game, "kameko.EXE");
        assertEquals("1600x900", back.get("screenSize"));
        assertEquals("version=turnip26.2.0;disablePresentWait=1", back.get("graphicsDriverConfig"));
        assertFalse("only settings", back.containsKey("uuid") || back.containsKey(AgvnGameImporter.EXTRA_ENGINE));
        assertTrue("another game in that folder now", AgvnSavedConfig.load(root, game, "Other.exe").isEmpty());
        assertTrue("another folder", AgvnSavedConfig.load(root, tmp.newFolder("OTHER"), "Kameko.exe").isEmpty());
    }

    @Test
    public void argumentsNoLongerComeTwiceAfterTheProfileIsSaved() {
        // the profile gave "-screen-fullscreen 0", the player added "-popupwindow" and saved the profile
        String args = "-screen-fullscreen 0 -popupwindow";
        assertEquals("before: the record still said what the old profile gave", "-screen-fullscreen 0 -popupwindow"
                + " -popupwindow", AgvnProfileArgs.apply(args, "-screen-fullscreen 0", args));
        assertEquals("now the record is what the saved profile gives", args, AgvnProfileArgs.apply(args, args, args));
    }
}
