/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A library of 100 games opens: what is read, how often, and that none of it waits on the screen's thread. */
public class AgvnLibraryLoadTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private final ArrayDeque<Runnable> reader = new ArrayDeque<>(), screen = new ArrayDeque<>();
    private final List<List<String>> shownGames = new ArrayList<>();
    private List<String> shown;
    private int filesRead;

    private AgvnLibraryLoad<String, String> library(File desktop) {
        return new AgvnLibraryLoad<>(reader::add, screen::add, () -> {
            List<String> games = new ArrayList<>();
            for (File card : desktop.listFiles()) {
                filesRead++;
                games.add(card.getName() + AgvnLibraryFile.lines(card).size());
            }
            return games;
        }, games -> {
            List<String> items = new ArrayList<>();
            for (String game : games) items.add("item " + game);
            return items;
        }, (games, items) -> {
            shownGames.add(games);
            shown = items;
        });
    }

    private static void run(ArrayDeque<Runnable> thread) {
        while (!thread.isEmpty()) thread.poll().run();
    }

    private File cards(int count) throws IOException {
        File desktop = folder.newFolder();
        for (int i = 0; i < count; i++) Files.write(new File(desktop, "Game " + i + ".desktop").toPath(),
                "[Desktop Entry]\nExec=wine D:\\\\game.exe\n\n[Extra Data]\nuuid=1\n".getBytes(StandardCharsets.UTF_8));
        return desktop;
    }

    @Test
    public void aHundredGamesAreReadOnceForAllThatAskedAndNotByWhoAsked() throws Exception {
        AgvnLibraryLoad<String, String> library = library(cards(100));
        library.games(); // the library opens,
        library.games(); // and something in it changed
        library.pictures(); // before the first reading began
        assertEquals("nothing is read by the thread that asked", 0, filesRead);
        run(reader);
        assertEquals(100, filesRead);
        assertNull("shown by the screen's thread only", shown);
        run(screen);
        assertEquals(100, shown.size());
        assertEquals("the last one asked for pictures: the games are given all the same", 100, shownGames.get(0).size());
        assertEquals(1, shownGames.size());
    }

    @Test
    public void aCoverThatIsReadyReadsNoGameAgain() throws Exception {
        AgvnLibraryLoad<String, String> library = library(cards(3));
        library.games();
        run(reader);
        library.pictures();
        run(reader);
        run(screen);
        assertEquals(3, filesRead);
        assertNull("the games in hand stay", shownGames.get(1));
        library.games();
        run(reader);
        assertEquals(6, filesRead);
    }

    /** 600x900 on a card 68 dp high at 2.75 px each; and a picture smaller than its place is never made smaller. */
    @Test
    public void aCoverIsDecodedAtTheSizeOfItsPlace() {
        assertEquals(2, AgvnArtwork.sample(600, 900, 187, 187));
        assertEquals(4, AgvnArtwork.sample(1280, 720, 176, 176));
        assertEquals(1, AgvnArtwork.sample(1280, 720, 1080, 2400));
        assertEquals(1, AgvnArtwork.sample(64, 64, 176, 176));
        assertEquals("no picture", 1, AgvnArtwork.sample(-1, -1, 176, 176));
        for (int[] place : new int[][]{{605, 253}, {660, 918}, {131, 131}}) {
            int sample = AgvnArtwork.sample(1280, 720, place[0], place[1]);
            assertTrue(Arrays.toString(place), sample == 1 || (1280 / sample >= place[0] && 720 / sample >= place[1]));
        }
    }

    /** A tablet of 800 dp at 1.25 px each with "Ô lớn": two covers of 381 dp, which half of 600x900 does not fill. */
    @Test
    public void aLargeCardGetsACoverAsWide() throws IOException {
        assertEquals("the size of a phone's card", 2, AgvnArtwork.sample(600, 900, 300, 417));
        assertEquals(1, AgvnArtwork.sample(600, 900, 476, 661));
        String cards = read("ui/library/BitmapComposeCompat.kt");
        assertTrue(cards.substring(cards.indexOf("fun CoverArtworkCard(")).contains("Modifier.fillMaxSize(), maxWidth, maxHeight)"));
    }

    @Test
    public void theLibraryAndAGamesPageReadNothingWhole() throws Exception {
        String library = read("ShortcutsFragment.java"), page = read("GameDetailFragment.java"), card = read("container/Shortcut.java");
        assertEquals("only in readShortcuts", 2, library.split("\\.loadShortcuts\\(\\)", -1).length);
        assertFalse("one game is asked for", page.contains("loadShortcuts"));
        assertFalse(card.contains("icon = BitmapFactory"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
