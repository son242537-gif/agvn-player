/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package android.speech.tts;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In the place of Android's in the unit tests, for AgvnRenpyVoiceTest: a phone without a speech service, which says so
 * inside the constructor as Android does, or one whose service answers later ({@link #listener}).
 */
public class TextToSpeech {
    public interface OnInitListener {
        void onInit(int status);
    }

    public static final int SUCCESS = 0, ERROR = -1, QUEUE_FLUSH = 0, LANG_AVAILABLE = 0;
    public static final List<TextToSpeech> MADE = new ArrayList<>();
    public static boolean none;
    public final OnInitListener listener;
    public final List<String> said = new ArrayList<>();

    public TextToSpeech(Context context, OnInitListener listener) {
        this.listener = listener;
        MADE.add(this);
        if (none) listener.onInit(ERROR);
    }

    public int setLanguage(Locale locale) {
        return LANG_AVAILABLE;
    }

    public int setSpeechRate(float rate) {
        return SUCCESS;
    }

    public int speak(CharSequence text, int queueMode, android.os.Bundle params, String id) {
        said.add(text.toString());
        return SUCCESS;
    }

    public int stop() {
        return SUCCESS;
    }

    public boolean isSpeaking() {
        return !said.isEmpty();
    }

    public void shutdown() {}
}
