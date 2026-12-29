/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import java.io.File;

/**
 * The pictures of the library, decoded no larger than they are shown and kept for the way back up the list. Every card
 * decoded its cover whole (600x900, a player's own up to 1280 wide) each time it came into view, once for the card and
 * once more for its background.
 */
public final class AgvnArtwork {
    /** The smaller side of a game's icon: Big Picture shows it 50 dp large, an icon on the home screen may too. */
    private static final int ICON = 176;

    private static final class Kept {
        final Bitmap picture;
        final long changed, length;

        Kept(Bitmap picture, long changed, long length) {
            this.picture = picture;
            this.changed = changed;
            this.length = length;
        }
    }

    private static final LruCache<String, Kept> KEPT = new LruCache<String, Kept>((int) (Runtime.getRuntime().maxMemory() / 8 / 1024)) {
        @Override
        protected int sizeOf(String key, Kept kept) {
            return kept.picture.getAllocationByteCount() / 1024 + 1;
        }
    };

    private AgvnArtwork() {}

    /** The picture as it was shown last at this size, at once; null when it was not, or not lately. Reads no file. */
    public static Bitmap kept(String path, int width, int height) {
        Kept kept = KEPT.get(key(path, width, height));
        return kept == null ? null : kept.picture;
    }

    /** The picture in {@code path}, large enough to fill {@code width}x{@code height} px; null when there is none. */
    public static Bitmap read(String path, int width, int height) {
        File file = new File(path);
        if (!file.isFile()) return null;
        Kept kept = KEPT.get(key(path, width, height));
        long changed = file.lastModified(), length = file.length(); // before it is decoded: replaced meanwhile, it is read again
        if (kept != null && kept.changed == changed && kept.length == length) return kept.picture;
        Bitmap picture = decode(file, width, height);
        if (picture != null) KEPT.put(key(path, width, height), new Kept(picture, changed, length));
        return picture;
    }

    /** A game's icon, which may be the player's own cover for it; null when the file is none. */
    public static Bitmap icon(File file) {
        return decode(file, ICON, ICON);
    }

    private static Bitmap decode(File file, int width, int height) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), options);
        options.inSampleSize = sample(options.outWidth, options.outHeight, width, height);
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(file.getPath(), options);
    }

    /** Every how many pixels one is read: a power of two; what is left still fills {@code width}x{@code height}. */
    static int sample(int pictureWidth, int pictureHeight, int width, int height) {
        int sample = 1;
        while (pictureWidth / (sample * 2) >= Math.max(1, width) && pictureHeight / (sample * 2) >= Math.max(1, height)) sample *= 2;
        return sample;
    }

    private static String key(String path, int width, int height) {
        return path + '|' + width + 'x' + height;
    }
}
