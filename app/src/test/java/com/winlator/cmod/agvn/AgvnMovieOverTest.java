/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** A movie that is over while the game still waits for it, told from its threads, the picture and the player's presses. */
public class AgvnMovieOverTest {
    private static final long A = 0x1234L, B = 0x5678L;
    private final AgvnMovieOver.Looks looks = new AgvnMovieOver.Looks();

    /** One poll, as AgvnMovieOver makes it: the picture is read only while the movie's threads rest. */
    private boolean poll(long second, int presses, long work, long picture) {
        long now = second * 1000;
        return !looks.quiet(now, presses) && looks.next(now, presses, work, looks.rests(work) ? picture : 0);
    }

    /** A line of /proc/PID/task/TID/stat, with {@code user} and {@code system} ticks. */
    private static String thread(String name, int user, int system) {
        return "22750 (" + name + ") S 22604 22604 0 0 -1 4194624 5 0 0 0 " + user + " " + system
                + " 0 0 20 0 41 0 801661200";
    }

    @Test
    public void aMoviesThreads() {
        assertEquals("no movie", -1,
                AgvnMovieOver.work(Arrays.asList(thread("amanatu.exe", 900, 80), thread("dxvk-submit", 5, 5))));
        assertEquals("a thread that has just ended", -1, AgvnMovieOver.work(Collections.singletonList("")));
        assertEquals("both streams and the decoder's own threads, nothing else of the game", 40 + 3 + 7 + 200,
                AgvnMovieOver.work(Arrays.asList(thread("amanatu.exe", 900, 80), thread("multiqueue0:src", 40, 3),
                        thread("multiqueue0:src", 7, 0), thread("av:wmv3:df0", 180, 20), "", thread("Main (1)", 50, 5))));
        assertEquals("open, and idle since it began", 0,
                AgvnMovieOver.work(Collections.singletonList(thread("multiqueue12:sr", 0, 0))));
        assertEquals("a decoder kept after the movie was closed", -1,
                AgvnMovieOver.work(Collections.singletonList(thread("av:wmv3:df0", 180, 20))));
    }

    /** The Artemis game of 26/12/2026: its movie over, the same picture 30 times a second, the player tapping. */
    @Test
    public void theGameWaitsForAMovieThatIsOver() {
        int presses = 12; // on the way to the movie
        assertFalse(poll(0, presses, 150, B)); // it plays
        assertFalse(poll(2, presses + 1, 390, B));
        assertFalse("its last second", poll(4, presses + 2, 480, A));
        assertFalse("its threads rest", poll(6, presses + 3, 480, A));
        for (int s = 8; s < 16; s += 2) assertFalse(s + " s", poll(s, presses + s, 480, A));
        assertTrue("10 s of taps that changed nothing", poll(16, presses + 16, 480, A));
    }

    @Test
    public void aMovieThatPlaysOrLoopsIsNotOver() {
        for (int s = 0; s < 600; s += 2) assertFalse(poll(s, s, 100 + s, A)); // a black scene of it, the player tapping
    }

    @Test
    public void aGameThatGoesOnIsNotAskedAbout() {
        // it keeps the movie open behind its menu: each press changes something in the picture
        for (int s = 0; s < 600; s += 2) assertFalse(poll(s, s, 480, s % 8 < 6 ? A : B));
    }

    @Test
    public void aPlayerWhoWaitsIsNotAsked() {
        assertFalse(poll(0, 3, 480, A));
        for (int s = 2; s < 600; s += 2) assertFalse("a still title screen, nobody pressing", poll(s, 3, 480, A));
        // then quick taps: the game gets its time to answer, counted from the first of them
        assertFalse(poll(600, 4, 480, A)); // the picture as it is now
        for (int s = 602; s < 610; s += 2) assertFalse(poll(s, 20, 480, A));
        assertTrue(poll(610, 20, 480, A));
    }

    @Test
    public void fewPressesAreNoSign() {
        for (int s = 0; s < 60; s += 2) assertFalse(poll(s, s == 0 ? 1 : AgvnMovieOver.PRESSES, 480, A));
    }

    @Test
    public void aPictureThatCannotBeReadTellsNothing() {
        for (int s = 0; s < 600; s += 2) assertFalse(poll(s, s, 480, 0));
    }

    /** ⏸, or the player left the app: the game was stopped, its picture could not change. */
    @Test
    public void timeInWhichTheGameIsStoppedDoesNotCount() {
        for (int s = 0; s <= 8; s += 2) assertFalse(poll(s, s, 480, A));
        looks.restart();
        assertFalse(poll(300, 9, 480, A));
        for (int s = 302; s < 312; s += 2) assertFalse(s + " s", poll(s, s, 480, A));
        assertTrue(poll(312, 312, 480, A));
    }

    /** Wine's lines on a movie start the looks, "Bỏ qua phim" goes by the picture, an undecoded movie is told of once. */
    @Test
    public void theWatchOnWinesOutputUsesIt() throws IOException {
        File file = new File("src/main/java/com/winlator/cmod/agvn/AgvnMovieWatch.java");
        String watch = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertTrue(watch.contains("if (AgvnMovieEnd.line(line, System.currentTimeMillis())) over.opened();"));
        assertTrue(watch.contains("() -> skip(s, over::stillWaits)"));
        assertTrue(watch.contains("ended && undecodedTold) return;"));
    }
}
