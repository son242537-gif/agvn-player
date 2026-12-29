/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * The picture a recording has ("Quay video", maintainer's word 15/12/2026): the screen's shape, its short side no
 * more than 720 points so that a weak phone's encoder keeps up beside the game, or 1080 when the player asks for a sharper
 * one, both sides even as encoders need, 30 frames a second. Pure Java (JVM-testable).
 */
final class AgvnRecordSize {
    static final int SHORT_SIDE = 720, SHARP_SIDE = 1080, FPS = 30, MIN_BITRATE = 1_500_000, MAX_BITRATE = 12_500_000;
    static final int SOUND_BITRATE = 128_000;

    private AgvnRecordSize() {}

    /** {width, height} for a screen {@code screenW} × {@code screenH}; {@code sharp}: the player wants the larger one. */
    static int[] of(int screenW, int screenH, boolean sharp) {
        int w = Math.max(2, screenW), h = Math.max(2, screenH), small = Math.min(w, h);
        int most = sharp ? SHARP_SIDE : SHORT_SIDE;
        double scale = small > most ? most / (double) small : 1;
        return new int[]{even(w * scale), even(h * scale)};
    }

    /** Bits a second for that picture: about 4.4 Mbit at 1280×720. */
    static int bitrate(int width, int height) {
        long rate = (long) width * height * 24 / 5;
        return (int) Math.max(MIN_BITRATE, Math.min(MAX_BITRATE, rate));
    }

    /** What a minute of such a video takes on the phone, its sound too, in MB. */
    static int minuteMb(int[] size) {
        return Math.round((bitrate(size[0], size[1]) + SOUND_BITRATE) * 60f / 8 / 1_000_000);
    }

    /** "AGVN-20261215-213045.mp4" for a recording begun at {@code stamp} ("yyyyMMdd-HHmmss"). */
    static String fileName(String stamp) {
        return "AGVN-" + stamp + ".mp4";
    }

    private static int even(double v) {
        int n = (int) Math.round(v);
        return Math.max(2, n - (n & 1));
    }
}
