/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.res.Resources;
import android.speech.tts.TextToSpeech;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

/** Reading aloud ({@link AgvnRenpyVoice}) on a phone without a speech service, and on one that is slow to start it. */
public class AgvnRenpyVoiceTest {
    /** {@link AgvnRenpyVoice} looks here for the name of the language, as it is about to say that a voice is missing. */
    private int told;
    private final Activity game = new Activity() {
        @Override
        public Resources getResources() {
            told++;
            throw new IllegalStateException("told");
        }
    };

    @Before
    @After
    public void newPhone() {
        AgvnRenpyVoice.close();
        TextToSpeech.MADE.clear();
        TextToSpeech.none = false;
        AgvnRenpyVoice.screen = game;
    }

    private void speak(String text) {
        try {
            AgvnRenpyVoice.speak(text, "vi", 1);
        } catch (IllegalStateException e) {
            assertEquals("told", e.getMessage());
        }
    }

    @Test
    public void aPhoneWithoutOneIsToldAndAskedAgain() {
        TextToSpeech.none = true;
        speak("Một.");
        assertEquals("the first text says where to get a voice", 1, told);
        AgvnRenpyVoice.speak("Hai.", "vi", 1);
        assertEquals("said once", 1, told);
        TextToSpeech.none = false; // the player got one, with the game open
        AgvnRenpyVoice.speak("Ba.", "vi", 1);
        TextToSpeech now = last();
        now.listener.onInit(TextToSpeech.SUCCESS);
        assertEquals(Collections.singletonList("Ba."), now.said);
    }

    @Test
    public void oneThatAnswersAfterTheGameEndedIsNotUsed() {
        AgvnRenpyVoice.speak("Một.", "vi", 1);
        TextToSpeech late = last();
        AgvnRenpyVoice.close();
        late.listener.onInit(TextToSpeech.SUCCESS);
        assertFalse(AgvnRenpyVoice.speaking());
        AgvnRenpyVoice.screen = game; // the next game
        AgvnRenpyVoice.speak("Hai.", "vi", 1);
        TextToSpeech now = last();
        late.listener.onInit(TextToSpeech.SUCCESS);
        assertFalse("its own is not up yet", AgvnRenpyVoice.speaking());
        now.listener.onInit(TextToSpeech.SUCCESS);
        assertTrue(AgvnRenpyVoice.speaking());
        assertEquals(Collections.singletonList("Hai."), now.said);
    }

    private static TextToSpeech last() {
        List<TextToSpeech> made = TextToSpeech.MADE;
        return made.get(made.size() - 1);
    }
}
