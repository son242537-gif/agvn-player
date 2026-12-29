/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * "Kiểu phóng to hình" in the menu of an RPG Maker XP/VX/VX Ace game on "Chạy nhẹ": how mkxp-z enlarges the game's
 * picture, 640x480 or smaller, to the phone's screen (its smoothScaling). A game keeps the soft way it always had until
 * its player picks another, which shows at once (agvn_scaling.rb) and is kept for that game
 * ({@link AgvnLightPrefs#scaling}). For each point of the screen the sharp ones read 14 to 36 points of the picture
 * where the soft one reads 4: more than a weak phone may have to spare, so the app never turns one on by itself.
 */
final class AgvnRgssScaling {
    /** mkxp-z's numbers: 0 nearest neighbour, 1 bilinear, 2 bicubic, 3 Lanczos, 4 xBRZ. */
    static final int SOFT = 1;
    /** As listed: the app's own, the sharp ones, then the picture's own points as squares. */
    static final int[] MODES = {SOFT, 2, 3, 4, 0};
    /** The variable that tells agvn_scaling.rb its file. */
    static final String ENV = "AGVN_RGSS_SCALING_FILE";
    private static final int[] LABELS = {R.string.agvn_nc_scaling_soft, R.string.agvn_nc_scaling_sharp,
            R.string.agvn_nc_scaling_sharper, R.string.agvn_nc_scaling_outlines, R.string.agvn_nc_scaling_squares};

    private AgvnRgssScaling() {}

    /** The way {@code kept} names; {@link #SOFT} for a game without one, or with one mkxp-z does not have. */
    static int of(String kept) {
        for (int mode : MODES) if (String.valueOf(mode).equals(kept)) return mode;
        return SOFT;
    }

    /** What agvn_scaling.rb reads from the length of its file: 0 is a way too, and an empty file says nothing. */
    static byte[] flag(int mode) {
        return new byte[mode + 1];
    }

    /** The list, over the game, which goes on behind it. {@code file}: the one agvn_scaling.rb looks at. UI thread. */
    static void choose(Activity a, AgvnLightPrefs prefs, String game, File file) {
        CharSequence[] labels = new CharSequence[MODES.length];
        int now = prefs.scaling(game), checked = 0;
        for (int i = 0; i < MODES.length; i++) {
            labels[i] = a.getString(LABELS[i]);
            if (MODES[i] == now) checked = i;
        }
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_scaling_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    d.dismiss(); // the whole picture is seen again, the new way
                    prefs.setScaling(game, MODES[which]);
                    if (!FileUtils.write(file, flag(MODES[which]))) Log.w("AGVN", "the scaling waits for the next start");
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }
}
