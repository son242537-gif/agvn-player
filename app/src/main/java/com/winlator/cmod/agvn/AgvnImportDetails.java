/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.function.Consumer;

/**
 * "Chi tiết" of a game being added, and its picture. The preview was one block of levels, frame rates, resolutions and
 * key sets, which said nothing to most players; it now has what they decide by, and these settings, with the ways to
 * change them ("Đổi mức", "Đổi file chạy"), are one tap behind it. The preview stays open below them.
 */
final class AgvnImportDetails {
    private static final int PICTURE_PX = 192;

    private AgvnImportDetails() {}

    /**
     * {@code preview}'s "Chi tiết" shows {@code text}; {@code level} and {@code exe} (null: the app's own choice) preview
     * the game anew with what the player picked there.
     */
    static void offer(MainActivity a, AgvnGameImporter.Candidate c, AlertDialog preview, String text, DeviceTier tier,
                      Consumer<DeviceTier> level, Consumer<String> exe) {
        // set here, not in the builder: a button of the builder closes its box
        preview.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            AlertDialog details = new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_nc_preview_details)
                    .setMessage(text)
                    .setPositiveButton(R.string.agvn_close, null)
                    .setNeutralButton(a.getString(R.string.agvn_import_change_tier, DeviceTierManager.label(a, tier)), (d, w) ->
                            AgvnTierDialog.choose(a, a.getString(R.string.agvn_tier_for_game), tier.ordinal() + 1, chosen -> {
                                preview.dismiss();
                                level.accept(chosen != null ? chosen : DeviceTierManager.detect(a));
                            }))
                    .show();
            AgvnExePick.offer(a, c, details, other -> {
                preview.dismiss();
                exe.accept(other);
            });
        });
    }

    /** The game's picture beside its name, as in the list ({@link AgvnGameIcons}), once it was read. */
    static void picture(MainActivity a, AgvnGameImporter.Candidate c, AlertDialog preview) {
        new Thread(() -> {
            try {
                Bitmap icon = AgvnGameIcons.make(c.gameDir, c.engine, new File(c.gameDir, c.exe), PICTURE_PX);
                if (icon != null) a.runOnUiThread(() -> {
                    if (preview.isShowing()) preview.setIcon(new BitmapDrawable(a.getResources(), icon));
                });
            } catch (RuntimeException | OutOfMemoryError e) { // the name is enough
                Log.w("AGVN", "no picture of " + c.gameDir, e);
            }
        }, "AgvnImportPicture").start();
    }
}
