/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The cover a player picks for a game ("icons/&lt;game&gt;.user.png", shown before the ones the library finds). It is kept at
 * the size a phone's screen shows: a 12 MP photo was kept whole, and took 48 MB of memory each time it was shown.
 */
public final class AgvnCoverPick {
    /** The longer side: the whole width of a phone's screen, where a game's own page shows it. */
    static final int MAX = 1280;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    interface Source {
        InputStream open() throws IOException;
    }

    public interface Done {
        /** On the UI thread; null: not a picture, or it could not be saved. */
        void saved(Bitmap picture);
    }

    private AgvnCoverPick() {}

    /** "Ảnh bìa" of a game that has a picture of the player's: another one, or back to the library's own. */
    public static void ask(Activity a, File picture, Runnable pick, Runnable removed) {
        if (!picture.isFile()) {
            pick.run();
            return;
        }
        String[] choices = {a.getString(R.string.agvn_nc_cover_other), a.getString(R.string.agvn_nc_cover_auto)};
        new AlertDialog.Builder(a).setTitle(R.string.agvn_ui_library_cover_art).setItems(choices, (d, which) -> {
            if (which == 0) pick.run();
            else if (remove(picture)) removed.run();
        }).setNegativeButton(R.string.agvn_cancel, null).show();
    }

    /** Only the player's picture: the covers the library found or drew are other files, and are shown again. */
    static boolean remove(File picture) {
        return picture.getName().endsWith(".user.png") && picture.delete();
    }

    public static void save(Activity a, Uri picked, File to, Done done) {
        ContentResolver resolver = a.getContentResolver();
        EXECUTOR.execute(() -> {
            Bitmap picture = null;
            try {
                Bitmap read = read(() -> resolver.openInputStream(picked));
                if (read != null && write(read, to)) picture = read;
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                Log.w("AgvnCoverPick", "picture not saved", e);
            }
            Bitmap saved = picture;
            a.runOnUiThread(() -> done.saved(saved));
        });
    }

    /** A picture kept whole by an older version of the app. */
    public static void shrinkAsync(File picture) {
        if (!picture.isFile()) return;
        EXECUTOR.execute(() -> {
            try {
                BitmapFactory.Options size = new BitmapFactory.Options();
                size.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(picture.getPath(), size);
                if (Math.max(size.outWidth, size.outHeight) <= MAX) return;
                Bitmap small = read(() -> new java.io.FileInputStream(picture));
                if (small != null) write(small, picture);
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                Log.w("AgvnCoverPick", "picture not made smaller", e);
            }
        });
    }

    /** The picture, upright and no larger than {@link #MAX}; null when it is none. */
    static Bitmap read(Source source) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        decode(source, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;
        options.inSampleSize = sample(options.outWidth, options.outHeight);
        options.inJustDecodeBounds = false;
        Bitmap read = decode(source, options);
        if (read == null) return null;
        float scale = scale(read.getWidth(), read.getHeight());
        int turn = turn(source);
        if (scale == 1f && turn == 0) return read;
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        matrix.postRotate(turn);
        return Bitmap.createBitmap(read, 0, 0, read.getWidth(), read.getHeight(), matrix, true);
    }

    public static Bitmap read(ContentResolver resolver, Uri picked) throws IOException {
        return read(() -> resolver.openInputStream(picked));
    }

    /** Every how many pixels one is read: a power of two, the read picture still not smaller than {@link #MAX}. */
    static int sample(int width, int height) {
        int sample = 1;
        while (Math.max(width, height) / (sample * 2) >= MAX) sample *= 2;
        return sample;
    }

    /** Never above 1: a small picture is kept as it is. */
    static float scale(int width, int height) {
        return Math.min(1f, MAX / (float) Math.max(width, height));
    }

    private static Bitmap decode(Source source, BitmapFactory.Options options) throws IOException {
        try (InputStream in = source.open()) {
            return in == null ? null : BitmapFactory.decodeStream(in, null, options);
        }
    }

    /** How a phone's camera was held: written beside the picture, which the saved one has no place for. */
    private static int turn(Source source) {
        try (InputStream in = source.open()) {
            switch (new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** Whole or not at all: the picture that was there stays when this one cannot be written. */
    private static boolean write(Bitmap picture, File to) throws IOException {
        File part = new File(to.getPath() + ".part");
        boolean written;
        try (FileOutputStream out = new FileOutputStream(part)) {
            written = picture.compress(picture.hasAlpha() ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 90, out);
        }
        if (written && part.renameTo(to)) return true;
        part.delete();
        return false;
    }
}
