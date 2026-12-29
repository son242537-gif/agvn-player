/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.util.Locale;

/**
 * Reads a Ren'Py game aloud with the phone's voices, for "Đọc thoại bằng giọng máy" ({@link AgvnReadingPanel});
 * app/src/main/renpy/agvn_reading.py calls it by name in the place of Ren'Py's own speaker, on Ren'Py's thread. That
 * one never says which language a text is in, so the phone's default voice reads them all: an English voice, on the
 * many Vietnamese phones kept in English. Here the voice follows the text ({@link AgvnTextLanguage}); on a phone
 * without a voice for it the player is told once where to get one, and the default voice reads on. The phone's speech
 * service starts with the first text read, not with every game. "Khung đọc" ({@link AgvnReadFrame}) reads with it too, in
 * web games as well.
 */
public final class AgvnRenpyVoice {
    /** The game's screen ({@link AgvnRenpyActivity}), set as its engine starts. */
    static Activity screen;
    private static TextToSpeech speech;
    /** {@link #failed}: the phone's speech service did not start; asked again at the next text. */
    private static boolean ready, failed, told;
    /** The text to read, until it is; the translation it comes from; the last text's language; the voice set now. */
    private static String waiting, translation, language, voice;
    /** How fast the text is to be read, and how fast the last one was: 1 is the speed set on the phone. */
    private static float speed, spoken = 1;
    /** The games that ended: a speech service asked for by one of them answers for nobody. */
    private static int ended;

    private AgvnRenpyVoice() {}

    /**
     * Reads {@code text} instead of what is being read; {@code code}: the game's translation ("vi"), "" for none;
     * {@code rate}: the speed picked in Ren'Py 8.6's own screen, 1 for the phone's.
     */
    public static synchronized void speak(String text, String code, float rate) {
        Activity activity = screen;
        if (activity == null) return;
        waiting = text;
        translation = code != null ? code : "";
        speed = rate;
        if (speech == null || failed) {
            failed = false;
            int game = ended;
            speech = new TextToSpeech(activity.getApplicationContext(), status -> started(activity, game, status == TextToSpeech.SUCCESS));
        } else if (ready) {
            read(activity);
        }
    }

    public static synchronized void stop() {
        waiting = null;
        if (ready) speech.stop();
    }

    /** The game ended, and the app goes on without its screen: the phone's speech service is let go. */
    static synchronized void close() {
        if (speech != null) speech.shutdown();
        speech = null;
        screen = null;
        waiting = translation = language = voice = null;
        ready = failed = told = false;
        spoken = 1;
        ended++;
    }

    /** True while a text is read: Ren'Py 8.6 waits for its end before the game goes on by itself. */
    public static synchronized boolean speaking() {
        return ready && speech.isSpeaking();
    }

    /** The phone's speech service is up, or there is none: Android then says so before {@link #speech} is even set. */
    private static synchronized void started(Activity activity, int game, boolean up) {
        if (game != ended) return; // closed since
        ready = up;
        failed = !up;
        if (up) read(activity);
        else if (waiting != null) noVoice(activity, AgvnTextLanguage.of(waiting, translation, null));
    }

    private static void read(Activity activity) {
        if (waiting == null) return; // stopped before the service was up
        language = AgvnTextLanguage.of(waiting, translation, language);
        if (!language.equals(voice)) {
            // asked again at the next text when the phone has none: the player may be back from getting it
            boolean has = speech.setLanguage(Locale.forLanguageTag(language.replace('_', '-'))) >= TextToSpeech.LANG_AVAILABLE;
            voice = has ? language : null;
            Log.i("AGVN", "reading aloud: " + language + (has ? "" : ", no voice for it on this phone"));
            if (!has) noVoice(activity, language);
        }
        if (speed != spoken) speech.setSpeechRate(spoken = speed); // else the speed set on the phone stays
        speech.speak(waiting, TextToSpeech.QUEUE_FLUSH, null, "agvn");
        waiting = null;
    }

    private static void noVoice(Activity activity, String code) {
        if (told) return;
        told = true;
        Locale shown = activity.getResources().getConfiguration().getLocales().get(0);
        String name = Locale.forLanguageTag(code.replace('_', '-')).getDisplayLanguage(shown);
        String text = activity.getString(R.string.agvn_nc_reading_voice_missing, name);
        activity.runOnUiThread(() -> Toast.makeText(activity, text, Toast.LENGTH_LONG).show());
    }
}
