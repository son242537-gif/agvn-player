/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Which game on a new phone is the one of the copy: the same wherever it is now, and never another one unasked. */
public class AgvnWholeMatchTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static AgvnWholeGame game(String id, String name, String folder, String exe, String engine) {
        AgvnWholeGame g = new AgvnWholeGame();
        g.id = id;
        g.name = name;
        g.folder = folder;
        g.exe = exe;
        g.engine = engine;
        return g;
    }

    /** {@code card}: the id of its card, null for a folder that is not in the library. */
    private AgvnWholeMatch.Place place(String card, String name, String dir, String exe, String engine) throws Exception {
        File folder = new File(tmp.getRoot(), dir), file = new File(folder, exe);
        file.getParentFile().mkdirs();
        if (!exe.isEmpty()) file.createNewFile();
        return new AgvnWholeMatch.Place(card, name, folder, exe.isEmpty() ? null : file, engine, name);
    }

    private static List<AgvnWholeMatch> of(AgvnWholeGame game, AgvnWholeMatch.Place... places) {
        return AgvnWholeMatch.of(Collections.singletonList(game), Arrays.asList(places));
    }

    @Test
    public void theSameFolderAndProgramInAnotherPlace() throws Exception {
        AgvnWholeMatch.Place there = place(null, "Toeha", "Download/TOEHA", "bin/game.exe", "WOLFRPG");
        AgvnWholeMatch m = of(game("old", "Tồ Hà", "Toeha", "bin/Game.exe", "WOLFRPG"), place(null, "Momo", "Momo", "Game.exe", "WOLFRPG"), there).get(0);
        assertSame(there, m.place);
        assertTrue(m.maybe.isEmpty());
        // a copy made for phones, without the program
        AgvnWholeMatch.Place light = place(null, "Toeha", "AGVN/Toeha", "", "RENPY");
        assertSame(light, of(game("", "Toeha", "Toeha", "Toeha.exe", "RENPY"), light).get(0).place);
        assertNull(of(game("", "Toeha", "Toeha", "Toeha.exe", "UNITY"), light).get(0).place);
    }

    /** Every other RPG Maker game is "Game.exe" in a folder "Game": it is asked, not taken. */
    @Test
    public void aFolderOfManyGamesTellsNothing() throws Exception {
        AgvnWholeMatch.Place there = place(null, "Game", "AGVN/Game", "Game.exe", "RPGMAKER");
        AgvnWholeMatch m = of(game("", "Kana", "Game", "Game.exe", "RPGMAKER"), there).get(0);
        assertNull(m.place);
        assertEquals(Collections.singletonList(there), m.maybe);
        assertTrue(of(game("", "Kana", "Kana", "Game.exe", "RPGMAKER"), there).get(0).maybe.isEmpty());
    }

    @Test
    public void anotherVersionAndTwoOfOneNameAreAsked() throws Exception {
        AgvnWholeMatch.Place newer = place(null, "Kana v1.3", "Kana v1.3", "Kana.exe", "UNITY");
        AgvnWholeMatch m = of(game("", "Kana v1.2", "Kana v1.2", "Kana.exe", "UNITY"), newer).get(0);
        assertNull(m.place);
        assertEquals(Collections.singletonList(newer), m.maybe);

        AgvnWholeMatch.Place a = place(null, "Kana", "a/Kana", "Kana.exe", "UNITY"), b = place(null, "Kana", "b/Kana", "Kana.exe", "UNITY");
        m = of(game("", "Kana", "Kana", "Kana.exe", "UNITY"), a, b).get(0);
        assertNull(m.place);
        assertEquals(Arrays.asList(a, b), m.maybe);
        AgvnWholeMatch.Place card = place("new", "Kana", "c/Kana", "Kana.exe", "UNITY");
        assertSame("the one the player added", card, of(game("", "Kana", "Kana", "Kana.exe", "UNITY"), a, card, b).get(0).place);
    }

    /** On the phone the copy was made on, and with two cards of one folder. */
    @Test
    public void aCardIsItselfAndNoPlaceIsTwoGames() throws Exception {
        AgvnWholeMatch.Place one = place("1", "Kana", "Kana", "Kana.exe", "UNITY"), two = place("2", "Kana (2)", "Kana", "Kana.exe", "UNITY");
        List<AgvnWholeGame> games = Arrays.asList(game("2", "Kana (2)", "Kana", "Kana.exe", "UNITY"), game("1", "Đổi tên", "Kana", "Kana.exe", "UNITY"));
        List<AgvnWholeMatch> found = AgvnWholeMatch.of(games, Arrays.asList(one, two));
        assertSame(two, found.get(0).place);
        assertSame(one, found.get(1).place);

        AgvnWholeMatch.Place folder = place(null, "Kana", "Kana", "Kana.exe", "UNITY");
        found = AgvnWholeMatch.of(games, Collections.singletonList(folder));
        assertSame(folder, found.get(0).place);
        assertNull(found.get(1).place);
        assertTrue(found.get(1).maybe.isEmpty());
    }

    @Test
    public void whatThePlayerTells() throws Exception {
        AgvnWholeMatch.Place there = place(null, "Game", "AGVN/Game", "Game.exe", "RPGMAKER");
        List<AgvnWholeMatch> all = new ArrayList<>(AgvnWholeMatch.of(Arrays.asList(game("", "A", "Game", "Game.exe", "RPGMAKER"),
                game("", "B", "Game", "Game.exe", "RPGMAKER")), Collections.singletonList(there)));
        assertEquals(1, all.get(1).maybe.size());
        all.get(0).tell(there, all);
        assertSame(there, all.get(0).place);
        assertTrue("it is no other game's then", all.get(1).maybe.isEmpty());
        assertNull(all.get(1).place);
    }
}
