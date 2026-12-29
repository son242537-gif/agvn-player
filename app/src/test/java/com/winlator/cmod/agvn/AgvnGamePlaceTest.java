/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnGamePlace.State.CARD_OUT;
import static com.winlator.cmod.agvn.AgvnGamePlace.State.FOLDER_GONE;
import static com.winlator.cmod.agvn.AgvnGamePlace.State.PROGRAM_GONE;
import static com.winlator.cmod.agvn.AgvnGamePlace.State.THERE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A game whose folder is gone, or whose memory card is out, is told apart at the tap on "Chơi". */
public class AgvnGamePlaceTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    static String read(String name) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void whatBecameOfAGamesFolder() throws Exception {
        File storage = tmp.newFolder("storage"), game = new File(storage, "emulated/0/AGVN/Rina");
        assertTrue(game.mkdirs());
        assertEquals("the folder is there, its program is not", PROGRAM_GONE, AgvnGamePlace.of(storage, game));
        assertTrue(game.renameTo(new File(game.getParentFile(), "Rina Viet")));
        assertEquals("renamed", FOLDER_GONE, AgvnGamePlace.of(storage, game));

        File card = new File(storage, "1A2B-3C4D"), onCard = new File(card, "Games/Rina");
        assertEquals("the card is out", CARD_OUT, AgvnGamePlace.of(storage, onCard));
        assertEquals("a game that is the whole card", CARD_OUT, AgvnGamePlace.of(storage, card));
        assertTrue(card.mkdirs());
        assertEquals("the card is in, without the game", FOLDER_GONE, AgvnGamePlace.of(storage, onCard));

        assertEquals("installed in Windows: as before", THERE, AgvnGamePlace.of(storage, new File(tmp.getRoot(), "drive_c/Game")));
        assertEquals(THERE, AgvnGamePlace.of(storage, new File(storage.getPath() + "2/Game")));
    }

    @Test
    public void everyStartIsLookedAt() throws Exception {
        String card = read("AgvnStartCard");
        assertTrue("from the library and the game's page", card.contains("return state == State.READY && AgvnGamePlace.ready(a, s);"));
        assertTrue("from a home-screen icon", card.contains("AgvnGamePlace.why(a, s)"));
        String place = read("AgvnGamePlace");
        assertTrue("the program that really starts: the 64-bit one, the one beside a launcher", place.contains("AgvnEngineLogs.exe(s).isFile()"));
        assertTrue("one the game's profile names since is no missing one", place.contains("|| profileStarts(s, dir) ? State.THERE"));
    }
}
