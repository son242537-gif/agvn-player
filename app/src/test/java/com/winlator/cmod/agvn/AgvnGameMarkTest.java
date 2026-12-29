/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnGameMark.Match.OTHER;
import static com.winlator.cmod.agvn.AgvnGameMark.Match.SAME;
import static com.winlator.cmod.agvn.AgvnGameMark.Match.UNSURE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;

/** The game of a card is known again in another folder, and another game is not taken for it. */
public class AgvnGameMarkTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    /** A game folder: "Game.exe:100" is a file of 100 bytes. */
    private File game(String folder, String... files) throws Exception {
        File dir = new File(tmp.getRoot(), folder);
        for (String file : files) {
            int colon = file.indexOf(':');
            File f = new File(dir, file.substring(0, colon));
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), new byte[Integer.parseInt(file.substring(colon + 1))]);
        }
        return dir;
    }

    private static AgvnGameMark.Match compare(File was, File now, String exe, boolean light) {
        return AgvnGameMark.compare(AgvnGameMark.of(was, exe), AgvnGameMark.of(now, exe), exe, light);
    }

    @Test
    public void theFolderMovedOrRenamedIsTheSameGame() throws Exception {
        File old = game("AGVN/Rina", "Game.exe:100", "Game.rgss3a:900", "Fonts/a.ttf:50");
        assertEquals(SAME, compare(old, game("Download/Rina Viet", "Game.exe:100", "Game.rgss3a:900", "Fonts/a.ttf:50"), "Game.exe", false));
        File unity = game("Thorn", "Thorn.exe:640", "UnityPlayer.dll:9000", "Thorn_Data/resources.assets:800", "Thorn_Data/sharedassets0.assets:300");
        assertEquals("the largest file of data, in a folder below", "640|resources.assets:800", AgvnGameMark.of(unity, "Thorn.exe"));
    }

    /** Every RPG Maker VX Ace game has the same Game.exe: by it alone two games would share one card and its saves. */
    @Test
    public void aGameWithTheSameProgramIsNotTakenForIt() throws Exception {
        File rina = game("Rina", "Game.exe:100", "Game.rgss3a:900");
        assertEquals(UNSURE, compare(rina, game("Other", "Game.exe:100", "Game.rgss3a:700"), "Game.exe", false));
        assertEquals("the game unpacked", UNSURE, compare(rina, game("Plain", "Game.exe:100", "Data/System.rvdata2:20"), "Game.exe", false));
        assertEquals("nothing of it", OTHER, compare(rina, game("Unity", "Game.exe:101", "Game_Data/globalgamemanagers:5"), "Game.exe", false));
        File mv = game("Mv", "Game.exe:100", "icudtl.dat:9999", "nw.pak:9999", "www/data/System.json:40", "www/js/rpg_core.js:500");
        assertEquals("the files of NW.js are in every one", "100|system.json:40", AgvnGameMark.of(mv, "Game.exe"));
    }

    @Test
    public void aProgramOfItsOwnNameIsEnoughWithoutKnownData() throws Exception {
        File old = game("A", "Rina.exe:100", "fmod.dll:7");
        assertEquals(SAME, compare(old, game("B", "Rina.exe:100", "fmod.dll:7"), "Rina.exe", false));
        assertEquals(OTHER, compare(old, game("C", "Rina.exe:101"), "Rina.exe", false));
        assertEquals("many games have one of this name", UNSURE,
                compare(game("D", "bin/Game.exe:100"), game("E", "bin/Game.exe:100"), "bin/Game.exe", false));
    }

    /** A copy made for phones often has no .exe: "Chạy nhẹ" runs it by its data. */
    @Test
    public void onLightRunTheDataIsEnough() throws Exception {
        File old = game("A", "RPG_RT.exe:100", "RPG_RT.ldb:300");
        File phone = game("B", "RPG_RT.ldb:300");
        assertEquals(SAME, compare(old, phone, "RPG_RT.exe", true));
        assertEquals(SAME, compare(phone, old, "RPG_RT.exe", true));
        assertEquals("Windows needs the program", UNSURE, compare(old, phone, "RPG_RT.exe", false));
        assertEquals(OTHER, compare(phone, game("C", "RPG_RT.ldb:301"), "RPG_RT.exe", true));
    }

    @Test
    public void aGameNeverNotedIsAskedAbout() throws Exception {
        File dir = game("A", "Rina.exe:100");
        assertEquals(UNSURE, AgvnGameMark.compare("", AgvnGameMark.of(dir, "Rina.exe"), "Rina.exe", false));
        assertEquals("|", AgvnGameMark.of(new File(tmp.getRoot(), "gone"), "Rina.exe"));
        assertEquals("nothing known was noted", UNSURE, AgvnGameMark.compare("|", "|", "Game.exe", true));
    }

    @Test
    public void theGameIsNotedWhenItIsAddedAndWhenItStarts() throws Exception {
        assertTrue(AgvnGamePlaceTest.read("AgvnGameImporter").contains("AgvnGameMark.note(ctx, shortcut);"));
        assertTrue(AgvnGamePlaceTest.read("AgvnGamePlace").contains("AgvnGameMark.note(a.getApplicationContext(), s)"));
    }
}
