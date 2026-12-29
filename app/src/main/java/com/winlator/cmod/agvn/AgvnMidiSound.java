/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;
import java.util.Locale;

/**
 * "Nhạc MIDI hay hơn" in the menu of an RPG Maker 2000 to VX Ace game on "Chạy nhẹ": GeneralUser GS 2.0.3 by S.
 * Christian Collins (32 MB) in place of the 1.3 MB set of instruments in the APK. It is a part the app downloads
 * ({@link AgvnParts}) only when the player asks here, for all such games from their next start; asked again, it goes,
 * and the small set plays as before. It needs about 30 MB more RAM. Nothing is offered while the part is not published
 * ({@link AgvnParts.Part#published}), nor in a game without MIDI music.
 */
final class AgvnMidiSound {
    /**
     * Not published yet: docs/agvn/thanh-phan-tai-khi-can.md has the file's address and the two values missing here, to
     * be written once {@link AgvnParts#TAG} holds it.
     */
    static final AgvnParts.Part PART = new AgvnParts.Part(R.string.agvn_nc_midi_part, "GeneralUser-GS-2.0.3.sf2", 0, "");

    private AgvnMidiSound() {}

    /** The menu's row; {@code gameDir} is the game's folder, {@code runner} its engine. */
    static boolean offered(String runner, String gameDir) {
        return PART.published() && gameDir != null && playsMidi(runner, new File(gameDir));
    }

    /** RPG Maker 2000, 2003 and XP came with MIDI music, in their RTP too; a VX or VX Ace game brings its own or none. */
    static boolean playsMidi(String runner, File gameDir) {
        if (AgvnHtmlGame.RUNNER_EASYRPG.equals(runner)) return true;
        if (!AgvnHtmlGame.RUNNER_RGSS.equals(runner)) return false;
        if (AgvnRgssGame.rgssVersion(gameDir) == 1) return true;
        File audio = AgvnRgssGame.child(gameDir, "Audio");
        for (String folder : new String[]{"BGM", "ME"}) {
            File dir = audio != null ? AgvnRgssGame.child(audio, folder) : null;
            if (dir != null) for (File f : AgvnRgssGame.list(dir)) {
                String name = f.getName().toLowerCase(Locale.ROOT);
                if (name.endsWith(".mid") || name.endsWith(".midi")) return true;
            }
        }
        return false;
    }

    /** What an engine starting now plays MIDI with: the player's download when it is whole, else {@code own}. */
    static File font(Context ctx, File own) {
        return font(PART, AgvnParts.file(ctx, PART), own);
    }

    static File font(AgvnParts.Part part, File downloaded, File own) {
        return part.published() && downloaded.length() == part.size ? downloaded : own;
    }

    /** The row's tap, on the main thread: brings the part, or asks whether to let it go. */
    static void choose(Activity a) {
        File file = AgvnParts.file(a, PART);
        if (file.length() != PART.size) {
            new Thread(() -> {
                if (!AgvnPartDialog.await(a, PART, 0)) return;
                a.runOnUiThread(() -> Toast.makeText(a, R.string.agvn_nc_midi_next, Toast.LENGTH_LONG).show());
            }, "agvn-midi").start();
            return;
        }
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_midi_title)
                .setMessage(a.getString(R.string.agvn_nc_midi_remove, Formatter.formatShortFileSize(a, PART.size)))
                .setPositiveButton(R.string.agvn_nc_midi_remove_yes, (d, which) -> {
                    if (!file.delete()) Log.w("AGVN", file + " not deleted");
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }
}
