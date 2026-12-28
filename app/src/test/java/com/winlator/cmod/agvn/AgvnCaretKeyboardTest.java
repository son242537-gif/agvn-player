/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AgvnCaretKeyboardTest {
    /** The game's screen: whether it has a picture, the keyboard, and what the game keeps. */
    private static final class Game implements AgvnCaretKeyboard.Screen {
        boolean blank, up;
        int shows, kept = -1;
        Runnable later;

        @Override public boolean keyboardUp() { return up; }
        @Override public boolean blank() { return blank; }
        @Override public void show() { up = true; shows++; }
        @Override public void hide() { up = false; }
        @Override public void later(Runnable look) { later = look; }
        @Override public void keep(int unused) { kept = unused; }

        void lookAgain() {
            Runnable look = later;
            later = null;
            look.run();
        }
    }

    private static void open(AgvnCaretKeyboard keyboard) {
        keyboard.changed(AgvnMouseLook.TYPING);
    }

    private static void close(AgvnCaretKeyboard keyboard) {
        keyboard.changed(0);
    }

    @Test
    public void aFieldBeforeTheFirstPictureWaitsForIt() {
        Game game = new Game();
        game.blank = true;
        AgvnCaretKeyboard keyboard = new AgvnCaretKeyboard(game, 0);
        open(keyboard);
        game.lookAgain();
        assertEquals("still black", 0, game.shows);
        game.blank = false;
        game.lookAgain();
        assertEquals("a name box that was there all along", 1, game.shows);
        assertEquals(null, game.later);
    }

    @Test
    public void aFieldGoneBeforeThePictureOpensNothing() {
        Game game = new Game();
        game.blank = true;
        AgvnCaretKeyboard keyboard = new AgvnCaretKeyboard(game, 0);
        open(keyboard);
        close(keyboard);
        game.blank = false;
        game.lookAgain();
        assertEquals(0, game.shows);
        keyboard.changed(AgvnMouseLook.TEXT);
        assertEquals("a field of Windows", 1, game.shows);
    }

    @Test
    public void unusedTwiceItStaysDownTheNextTimesTheGameIsPlayed() {
        Game game = new Game();
        AgvnCaretKeyboard keyboard = new AgvnCaretKeyboard(game, 0);
        open(keyboard);
        close(keyboard);
        assertFalse(game.up);
        open(keyboard);
        close(keyboard);
        assertEquals(2, game.shows);

        keyboard = new AgvnCaretKeyboard(game, game.kept);
        open(keyboard);
        assertEquals("played again", 2, game.shows);
        keyboard.used(); // the player opened it with the bar's button and typed into that field
        close(keyboard);
        open(keyboard);
        assertEquals("a real field after all", 3, game.shows);
    }

    @Test
    public void aFieldThatIsTypedIntoAlwaysGetsIt() {
        Game game = new Game();
        AgvnCaretKeyboard keyboard = new AgvnCaretKeyboard(game, 0);
        for (int i = 1; i <= 5; i++) {
            open(keyboard);
            assertEquals(i, game.shows);
            keyboard.used();
            assertEquals(0, game.kept);
            close(keyboard);
        }
    }

    @Test
    public void theCountKeptWithAGame() {
        assertEquals(0, AgvnCaretKeyboard.count(""));
        assertEquals(2, AgvnCaretKeyboard.count("2"));
        assertEquals(0, AgvnCaretKeyboard.count("x"));
    }

    @Test
    public void aFieldBringsTheKeyboardUpUnlessItIsUp() {
        assertTrue(AgvnCaretKeyboard.raises(AgvnMouseLook.TEXT, false, 0));
        assertTrue("a field the game draws", AgvnCaretKeyboard.raises(AgvnMouseLook.TYPING, false, 0));
        assertFalse(AgvnCaretKeyboard.raises(AgvnMouseLook.TYPING, true, 0));
        assertFalse("no field", AgvnCaretKeyboard.raises(0, false, 0));
    }

    @Test
    public void theGamesOwnFieldsStopGettingItOnceItDidNotHelp() {
        assertTrue(AgvnCaretKeyboard.raises(AgvnMouseLook.TYPING, false, AgvnCaretKeyboard.UNUSED - 1));
        assertFalse(AgvnCaretKeyboard.raises(AgvnMouseLook.TYPING, false, AgvnCaretKeyboard.UNUSED));
        assertTrue("a caret of Windows is a field for sure",
                AgvnCaretKeyboard.raises(AgvnMouseLook.TEXT | AgvnMouseLook.TYPING, false, AgvnCaretKeyboard.UNUSED));
    }

    @Test
    public void theTypingBitReachesTheKeyboardAsTheCaretDoes() {
        AgvnMouseLook look = new AgvnMouseLook(() -> false, () -> 0L);
        List<Integer> told = new ArrayList<>();
        look.setOnText(told::add);
        look.reported(AgvnMouseLook.TYPING);
        look.reported(AgvnMouseLook.TYPING); // sent again a second later
        look.reported(AgvnMouseLook.TYPING | AgvnMouseLook.LOCKED);
        look.reported(0);
        assertEquals(Arrays.asList(AgvnMouseLook.TYPING, 0), told);
    }
}
