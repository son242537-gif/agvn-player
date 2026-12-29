/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.widget.Switch;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Chữ và giọng đọc" of a Ren'Py game ({@link AgvnReading}), opened from its "Chạy nhẹ" menu: every tap shows in the
 * game at once, beside the panel ({@link AgvnReadingRows}). It is a view in the game's own window, not a dialog: Ren'Py
 * stops drawing while a dialog has the focus. Ren'Py keeps what is set, with the game. UI thread.
 */
final class AgvnReadingPanel {
    /** As {@link AgvnReading#FONTS}. */
    private static final int[] FONTS = {R.string.agvn_nc_reading_font_game, R.string.agvn_nc_reading_font_clear, R.string.agvn_nc_reading_font_dyslexic};
    private static final ExecutorService FILES = Executors.newSingleThreadExecutor();

    private final Activity a;
    private final File request;
    private final AgvnReadingRows rows;
    private final Runnable tell = () -> send("");
    /** How the player has it; null until the game answered. */
    private AgvnReading now;
    /** A change waits for {@link #tell}, so quick taps on + reach the game as one. */
    private boolean untold;
    private boolean closed;

    /** Shows the panel; {@code request} is the file the game looks for ({@link AgvnReading#send}). */
    AgvnReadingPanel(Activity a, File request) {
        this.a = a;
        this.request = request;
        rows = new AgvnReadingRows(a, this::close);
        show();
        FILES.execute(() -> {
            AgvnReading answer = null;
            try {
                answer = AgvnReading.ask(request, 3000);
            } catch (IOException | InterruptedException e) {
                Log.w("AGVN", "text and voice: the game cannot be asked", e);
            }
            AgvnReading got = answer;
            a.runOnUiThread(() -> answered(got));
        });
    }

    private void answered(AgvnReading answer) {
        if (closed) return;
        now = answer;
        if (answer != null) {
            show();
        } else {
            AppUtils.showToast(a, R.string.agvn_nc_reading_busy);
            close();
        }
    }

    boolean isClosed() {
        return closed;
    }

    void close() {
        if (closed) return;
        closed = true;
        if (untold) send("");
        rows.remove();
    }

    private void show() {
        rows.start(R.string.agvn_nc_reading_title, R.string.agvn_nc_reading_hint);
        if (now == null) return;
        rows.row(R.string.agvn_html_keep_playing, "", this::close);
        rows.steps(R.string.agvn_nc_reading_size, now.size, up -> change(() -> now.size = AgvnReading.step(now.size, up)));
        rows.steps(R.string.agvn_nc_reading_spacing, now.spacing, up -> change(() -> now.spacing = AgvnReading.step(now.spacing, up)));
        rows.row(R.string.agvn_nc_reading_font, a.getString(FONTS[Math.max(0, AgvnReading.FONTS.indexOf(now.font))]),
                () -> change(() -> now.font = now.nextFont()));
        Switch voice = new Switch(new ContextThemeWrapper(a, android.R.style.Theme_DeviceDefault)); // as the menu's
        voice.setChecked(now.voice);
        voice.setOnCheckedChangeListener((b, on) -> change(() -> now.voice = on));
        rows.row(R.string.agvn_nc_reading_voice, "", voice::toggle).addView(voice);
        if (now.voice) rows.row(R.string.agvn_nc_reading_voice_pick, "", () -> phoneVoices(a));
        if (!now.languages.isEmpty()) rows.row(R.string.agvn_nc_reading_language, name(now.language), this::pickLanguage);
        rows.row(R.string.agvn_nc_reading_reset, "", () -> change(now::resetText));
        rows.row(R.string.agvn_nc_reading_own_screen, "", () -> {
            send("screen=1\n");
            close();
        });
    }

    private void change(Runnable action) {
        action.run();
        show();
        untold = true;
        rows.root.removeCallbacks(tell);
        rows.root.postDelayed(tell, 250);
    }

    private void send(String more) {
        untold = false;
        rows.root.removeCallbacks(tell);
        String lines = now.lines() + more;
        FILES.execute(() -> {
            try {
                AgvnReading.send(request, lines);
            } catch (IOException e) {
                Log.w("AGVN", "text and voice: the game cannot be told", e);
            }
        });
    }

    private String name(String language) {
        return language.isEmpty() ? a.getString(R.string.agvn_nc_reading_language_own) : AgvnReading.label(language);
    }

    private void pickLanguage() {
        List<String> all = now.choices();
        String[] names = new String[all.size()];
        for (int i = 0; i < names.length; i++) names[i] = name(all.get(i));
        new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_reading_language)
                .setSingleChoiceItems(names, all.indexOf(now.language), (d, which) -> {
                    d.dismiss();
                    if (!closed) change(() -> now.language = all.get(which));
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }

    /** Android's own screen of voices, where the player gets one or picks another. */
    static void phoneVoices(Activity a) {
        try {
            a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));
        } catch (ActivityNotFoundException | SecurityException e) {
            a.startActivity(new Intent(Settings.ACTION_SETTINGS)); // a phone that keeps it elsewhere
        }
    }
}
