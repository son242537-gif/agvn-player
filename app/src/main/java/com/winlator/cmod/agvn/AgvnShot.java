/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.media.MediaScannerConnection;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.core.AppUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * "Chụp ảnh game" in the menu of every game: the game's picture alone, without the on-screen keys, the bar and the HUD,
 * which the phone's own screenshot has all over it. A game of Windows, Ren'Py, RPG Maker or Godot draws on a surface of its
 * own, and that is what is copied. A web page is part of the app's screen: what lies over it goes for the two frames the
 * copy takes. The first time the player is asked where the pictures go ({@link AgvnShotFile}). UI thread.
 */
final class AgvnShot {
    private static final String TAG = "AGVN";

    private AgvnShot() {}

    /** The picture on the screen now, once the menu is closed. */
    static void take(Activity a) {
        ViewGroup content = a.findViewById(android.R.id.content);
        View game = game(content);
        if (game == null) {
            AppUtils.showToast(a, R.string.agvn_nc_shot_failed);
            return;
        }
        List<View> over = game instanceof SurfaceView ? new ArrayList<>() : over(content, game);
        for (View v : over) v.setVisibility(View.INVISIBLE);
        Runnable copy = () -> copy(a, game, picture -> {
            for (View v : over) if (v.getVisibility() == View.INVISIBLE) v.setVisibility(View.VISIBLE);
            if (picture != null) keep(a, picture, null);
            else AppUtils.showToast(a, R.string.agvn_nc_shot_failed);
        });
        if (over.isEmpty()) copy.run();
        else content.postOnAnimation(() -> content.postOnAnimation(copy)); // by then the page was drawn without them
    }

    /** Where the pictures go from now on; {@code picture}: the first one, which waits for it (null: none does). */
    static void askWhere(Activity a, Bitmap picture) {
        if (a.isFinishing() || a.isDestroyed()) return;
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_shot_where)
                .setMessage(a.getString(R.string.agvn_nc_shot_where_note, a.getString(R.string.agvn_nc_shot)))
                .setPositiveButton(R.string.agvn_nc_shot_gallery, (d, w) -> keep(a, picture, true))
                .setNegativeButton(R.string.agvn_nc_shot_folder, (d, w) -> keep(a, picture, false))
                .create());
    }

    /** What the game draws on: a surface, or the page; null while there is none. */
    private static View game(View v) {
        if (v instanceof SurfaceView || v instanceof WebView) return v.isShown() && v.getWidth() > 0 ? v : null;
        if (!(v instanceof ViewGroup)) return null;
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View found = game(((ViewGroup) v).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    /** What the app shows over the page. The field a keyboard types into, one point in size, keeps the keyboard. */
    private static List<View> over(ViewGroup content, View page) {
        while (page.getParent() != content) page = (View) page.getParent();
        List<View> over = new ArrayList<>();
        for (int i = 0; i < content.getChildCount(); i++) {
            View v = content.getChildAt(i);
            if (v != page && v.getVisibility() == View.VISIBLE && !v.hasFocus()) over.add(v);
        }
        return over;
    }

    /** {@code then} gets the picture, or null: the game has none yet, or a renderer (DisplayX) that keeps it to itself. */
    private static void copy(Activity a, View game, Consumer<Bitmap> then) {
        Rect at = new Rect(0, 0, game.getWidth(), game.getHeight());
        Handler ui = new Handler(Looper.getMainLooper());
        try {
            if (game instanceof WebView) game.getGlobalVisibleRect(at);
            Bitmap picture = Bitmap.createBitmap(at.width(), at.height(), Bitmap.Config.ARGB_8888);
            PixelCopy.OnPixelCopyFinishedListener done = result -> {
                if (result != PixelCopy.SUCCESS) Log.w(TAG, "game picture not copied: " + result);
                then.accept(result == PixelCopy.SUCCESS ? picture : null);
            };
            if (game instanceof WebView) PixelCopy.request(a.getWindow(), at, picture, done, ui);
            else PixelCopy.request((SurfaceView) game, picture, done, ui);
        } catch (IllegalArgumentException e) { // the surface is gone: the game just ended
            Log.w(TAG, "game picture not copied", e);
            then.accept(null);
        }
    }

    /** Saves {@code picture}, null when only the place was picked ({@code gallery}, null: as picked before). */
    private static void keep(Activity a, Bitmap picture, Boolean gallery) {
        new Thread(() -> {
            if (gallery != null) AgvnShotFile.choose(a.getFilesDir(), gallery);
            Boolean to = gallery != null ? gallery : AgvnShotFile.gallery(a.getFilesDir());
            if (picture == null) return;
            if (to == null) {
                a.runOnUiThread(() -> askWhere(a, picture));
                return;
            }
            File file = null;
            try {
                file = AgvnShotFile.fresh(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        new File(SettingsFragment.DEFAULT_WINLATOR_PATH), to,
                        new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()));
                try (OutputStream out = new FileOutputStream(file)) {
                    if (!withoutBars(picture).compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("no PNG");
                }
                if (to) MediaScannerConnection.scanFile(a.getApplicationContext(), new String[]{file.getPath()}, new String[]{"image/png"}, null);
                AppUtils.showToast(a, a.getString(R.string.agvn_nc_shot_saved, AgvnSaveDialogs.readable(file)));
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "game picture not saved", e);
                if (file != null) file.delete();
                AppUtils.showToast(a, a.getString(R.string.agvn_nc_shot_not_saved));
            }
        }, "AgvnShot").start();
    }

    private static Bitmap withoutBars(Bitmap picture) {
        picture.setHasAlpha(false); // the screen shows no alpha either, and some games leave a picture of nothing but holes
        int w = picture.getWidth(), h = picture.getHeight();
        int x = AgvnShotFile.bar(w, i -> black(picture, i, 0, 1, h)), y = AgvnShotFile.bar(h, i -> black(picture, 0, i, w, 1));
        return x + y > 0 ? Bitmap.createBitmap(picture, x, y, w - 2 * x, h - 2 * y) : picture;
    }

    private static boolean black(Bitmap picture, int x, int y, int w, int h) {
        int[] line = new int[w * h];
        picture.getPixels(line, 0, w, x, y, w, h);
        for (int pixel : line) if ((pixel & 0xFFFFFF) != 0) return false;
        return true;
    }
}
