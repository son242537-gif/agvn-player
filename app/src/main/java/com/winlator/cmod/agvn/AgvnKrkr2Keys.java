/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.view.KeyEvent;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The keys of a KiriKiri game on "Chạy nhẹ". The engine turns only Back and backspace of an Android keyboard into keys of
 * the game; Enter, Ctrl, space and the arrows reach nothing. A gamepad's buttons do reach it, each through the key map in
 * the game's folder ({@link #FILE}, the engine's own settings of one game), which says what key of a PC the button is.
 * So each key goes as a button ({@link #button}), and {@link #prepare} writes what the buttons are. Ctrl is held down as
 * on a PC, which is how a KiriKiri game skips. Pure Java but for the log.
 */
final class AgvnKrkr2Keys {
    /** The engine reads it as the game starts, and writes it when the player changes this game's settings in it. */
    static final String FILE = "Kirikiroid2Preference.xml";
    /** {Android's key, cocos2d-x's button, KiriKiri's key of that button, the key of a PC it is to be}. */
    static final int[][] KEYS = {
            {KeyEvent.KEYCODE_ENTER, 1004, 0x1C0, 0x0D}, // A, which a KAG game takes as "go on" by itself too
            {KeyEvent.KEYCODE_SPACE, 1007, 0x1C3, 0x20}, // X
            {KeyEvent.KEYCODE_SHIFT_LEFT, 1008, 0x1C4, 0x10}, // Y
            {KeyEvent.KEYCODE_CTRL_LEFT, 1009, 0x1C5, 0x11}, // Z
            {KeyEvent.KEYCODE_PAGE_UP, 1015, 0x1C6, 0x21}, // left shoulder
            {KeyEvent.KEYCODE_PAGE_DOWN, 1016, 0x1C7, 0x22}, // right shoulder
            {KeyEvent.KEYCODE_DPAD_LEFT, 1012, 0x1B5, 0x25},
            {KeyEvent.KEYCODE_DPAD_UP, 1010, 0x1B6, 0x26},
            {KeyEvent.KEYCODE_DPAD_RIGHT, 1013, 0x1B7, 0x27},
            {KeyEvent.KEYCODE_DPAD_DOWN, 1011, 0x1B8, 0x28},
    };
    /** Keys that do the same in the game: the right hand's, and a gamepad's, which the engine does not hear itself. */
    private static final int[][] SAME = {
            {KeyEvent.KEYCODE_CTRL_RIGHT, KeyEvent.KEYCODE_CTRL_LEFT},
            {KeyEvent.KEYCODE_SHIFT_RIGHT, KeyEvent.KEYCODE_SHIFT_LEFT},
            {KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_ENTER},
            {KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER},
            {KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_ENTER},
            {KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_SPACE},
            {KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_PAGE_UP},
            {KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_CTRL_LEFT},
    };
    private static final String END = "</GlobalPreference>";
    /** Settings with none in them: its one element, which is never closed on its own. */
    private static final Pattern EMPTY = Pattern.compile("<(\\w+)\\s*/>\\s*\\z");

    private AgvnKrkr2Keys() {}

    /** The button that {@code key} of Android goes to the engine as, 0 for a key it cannot be told of this way. */
    static int button(int key) {
        for (int[] same : SAME) if (same[0] == key) key = same[1];
        for (int[] k : KEYS) if (k[0] == key) return k[1];
        return 0;
    }

    /** The key the engine takes from an Android keyboard for {@code key}, 0 for none; both are down and up by themselves. */
    static int own(int key) {
        if (key == KeyEvent.KEYCODE_ESCAPE || key == KeyEvent.KEYCODE_BUTTON_B) return KeyEvent.KEYCODE_BACK; // Esc
        return key == KeyEvent.KEYCODE_DEL ? KeyEvent.KEYCODE_DEL : 0; // backspace
    }

    /** True when the game gets {@code key} at all. */
    static boolean reaches(int key) {
        return button(key) != 0 || own(key) != 0;
    }

    /** Before the engine starts: its settings for the game in {@code gameDir} say what the buttons are. */
    static void prepare(File gameDir) {
        File file = new File(gameDir, FILE);
        String now;
        try { // FileUtils reads what it cannot read as empty: writing that would take the player's settings
            now = file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
        } catch (IOException e) {
            Log.w("AGVN", "KiriKiri keys not read: " + file, e);
            return;
        }
        String with = with(now);
        if (with == null || with.equals(now)) return;
        if (!FileUtils.writeString(file, with)) Log.w("AGVN", "KiriKiri keys not written: " + file);
    }

    /**
     * {@code xml}, the engine's settings of a game ("" for none yet), with the buttons it does not tell of; what it says
     * stays, a button the player gave another key too. Null when it is no such file: it is left alone.
     */
    static String with(String xml) {
        if (xml.trim().isEmpty()) return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<GlobalPreference>\n" + lines(xml) + END + "\n";
        String lines = lines(xml);
        if (lines.isEmpty()) return xml;
        int end = xml.lastIndexOf("</");
        Matcher empty = EMPTY.matcher(xml);
        if (end < 0 && empty.find()) return xml.substring(0, empty.start()) + "<" + empty.group(1) + ">\n" + lines + "</" + empty.group(1) + ">\n";
        if (end < 0 || end != xml.lastIndexOf('<')) return null; // cut short
        return xml.substring(0, end) + lines + xml.substring(end);
    }

    private static String lines(String xml) {
        StringBuilder out = new StringBuilder();
        for (int[] k : KEYS) {
            Pattern told = Pattern.compile("<KeyMap\\b[^>]*\\bkey\\s*=\\s*\"" + k[2] + "\"");
            if (!told.matcher(xml).find()) out.append("    <KeyMap key=\"").append(k[2]).append("\" value=\"").append(k[3]).append("\"/>\n");
        }
        return out.toString();
    }
}
