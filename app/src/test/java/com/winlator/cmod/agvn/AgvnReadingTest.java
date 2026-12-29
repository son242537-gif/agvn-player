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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** "Chữ và giọng đọc" of a Ren'Py game: what the app and the game (agvn_reading.py) write to each other. */
public class AgvnReadingTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    /** As agvn_reading.py writes it (test_renpy_reading.py). */
    private static final String STATE = "font=dejavusans\nlanguage=vietnamese\nlanguages=russian,vietnamese\n"
            + "size=110\nspacing=100\nvoice=1\n";

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void theGamesAnswerIsRead() {
        AgvnReading r = AgvnReading.parse(STATE);
        assertEquals(110, r.size);
        assertEquals(100, r.spacing);
        assertEquals("dejavusans", r.font);
        assertTrue(r.voice);
        assertEquals("vietnamese", r.language);
        assertEquals(Arrays.asList("russian", "vietnamese"), r.languages);
        assertEquals(Arrays.asList("", "russian", "vietnamese"), r.choices());

        AgvnReading plain = AgvnReading.parse("font=\nlanguage=\nlanguages=\nsize=?\nspacing=100\nvoice=0\nnew=1\nx\n");
        assertEquals("not a number", 100, plain.size);
        assertEquals("", plain.font);
        assertFalse(plain.voice);
        assertEquals("a game in one language", Collections.emptyList(), plain.languages);
    }

    /** The game may be handed a second request before it took the first: every request holds all of it. */
    @Test
    public void aRequestHoldsEverything() {
        AgvnReading r = AgvnReading.parse(STATE);
        r.size = AgvnReading.step(r.size, true);
        assertEquals("size=120\nspacing=100\nfont=dejavusans\nvoice=1\nlanguage=vietnamese\n", r.lines());
        r.voice = false;
        r.language = "";
        r.resetText();
        assertEquals("size=100\nspacing=100\nfont=\nvoice=0\nlanguage=\n", r.lines());
    }

    @Test
    public void aTapGoesOneStepAndStopsWhereRenpyDoes() {
        assertEquals(110, AgvnReading.step(100, true));
        assertEquals(90, AgvnReading.step(100, false));
        assertEquals("between two marks, set on Ren'Py's own screen", 110, AgvnReading.step(104, true));
        assertEquals(100, AgvnReading.step(104, false));
        assertEquals(AgvnReading.MAX, AgvnReading.step(AgvnReading.MAX, true));
        assertEquals(AgvnReading.MIN, AgvnReading.step(AgvnReading.MIN, false));
    }

    @Test
    public void theFontsComeRoundAgain() {
        AgvnReading r = new AgvnReading();
        for (String next : new String[]{"dejavusans", "opendyslexic", ""}) {
            r.font = r.nextFont();
            assertEquals(next, r.font);
        }
        r.font = "one the app does not know";
        assertEquals("", r.nextFont());
    }

    @Test
    public void aTranslationsNameIsReadable() {
        assertEquals("Vietnamese", AgvnReading.label("vietnamese"));
        assertEquals("Chinese simplified", AgvnReading.label("chinese_simplified"));
        assertEquals("", AgvnReading.label(""));
    }

    @Test
    public void theGameIsAskedAndToldThroughFiles() throws Exception {
        File request = new File(tmp.getRoot(), "agvn-renpy-reading8");
        AgvnReading.send(request, "size=120\n");
        AgvnReading.send(request, "size=130\n");
        assertEquals("one not taken yet is written over", "size=130\n", read(request));

        File answers = AgvnReading.answers(request);
        Files.write(answers.toPath(), "size=50\n".getBytes(StandardCharsets.UTF_8)); // of the game before
        assertTrue(request.delete());
        Thread game = new Thread(() -> {
            try {
                while (!request.exists()) Thread.sleep(5);
                assertTrue(request.delete());
                Files.write(answers.toPath(), STATE.getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });
        game.start();
        AgvnReading r = AgvnReading.ask(request, 5000);
        game.join();
        assertEquals("the answer to this question", 110, r.size);
    }

    @Test
    public void aGameThatDoesNotAnswerIsNotWaitedForNorAskedLater() throws Exception {
        File request = new File(tmp.getRoot(), "agvn-renpy-reading7");
        assertNull(AgvnReading.ask(request, 100));
        assertFalse(request.exists());
    }
}
