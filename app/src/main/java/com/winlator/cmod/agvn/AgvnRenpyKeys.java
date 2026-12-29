/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import org.renpy.android.PythonSDLActivity;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The {@link AgvnReadingKeys} of a Ren'Py game. A tap leaves an empty file beside the one of "Chữ và giọng đọc", named
 * after the key; app/src/main/renpy/agvn_reading.py takes it within a quarter of a second and does it as a button of
 * the game would. It answers by calling {@link #said} by name, on Ren'Py's thread.
 */
public final class AgvnRenpyKeys {
    private static final ExecutorService FILES = Executors.newSingleThreadExecutor();

    private AgvnRenpyKeys() {}

    /** {@code reading}: the file of "Chữ và giọng đọc" ({@link AgvnReading#send}). */
    static void press(File reading, String key) {
        FILES.execute(() -> {
            try {
                file(reading, key).createNewFile(); // there already: a tap Ren'Py has not taken yet
            } catch (IOException e) {
                Log.w("AGVN", key + ": the game cannot be told", e);
            }
        });
    }

    /** A tap the last run closed on is not done as the next one starts: "Tải" would load by itself. */
    static void forget(File reading) {
        for (String key : AgvnReadingKeys.KEYS) file(reading, key).delete();
    }

    private static File file(File reading, String key) {
        return new File(reading.getPath() + "." + key);
    }

    public static void said(String key, String word) {
        Activity activity = PythonSDLActivity.mActivity;
        if (!(activity instanceof AgvnRenpyActivity)) return;
        activity.runOnUiThread(() -> {
            AgvnLightTools tools = ((AgvnRenpyActivity) activity).tools;
            if (tools != null) tools.reading.said(key, word);
        });
    }
}
