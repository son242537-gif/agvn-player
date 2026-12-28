/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.EnvVars;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Proton 9 says which mouse buttons are held while the pointer moves. Unity from 6000.0.58f2 on takes the mouse from
 * Windows' pointer messages (EnableMouseInPointer), and the held buttons from the flags of each. Proton 9 sends a move
 * (WM_POINTERUPDATE) with no button in its flags, held or not, so such a game lets go of what a finger drags at the
 * first move: 155 of the 158 moves of nine drags came as "released" (POCO F8 Pro, 0.1.102, Unity 6000.3.11f1,
 * 26/11/2026). Whether a touch goes as raw input or as X events ({@link AgvnRawMouse}) makes no difference. Wine has it
 * right since "win32u: Better handle flags for mouse in pointer messages." (Paul Gofman, LGPL 2.1 or later; Valve's
 * wine a08e3a242e6c, Wine b94237cd3486), and so have Proton 10 and 11.
 *
 * <p>What that commit does goes into Proton 9's own win32u.so: {@link #WORDS} take the place of the instructions that
 * made the flags, inside the function that sends these messages. A game that never asks for pointer messages runs none
 * of them. In an ARM64 emulator they send, for every mouse message with every set of buttons, what Proton 10's library
 * sends. The file is changed only when it is the one of the app's Proton 9, byte for byte ({@link #SHA256}); any other
 * Wine stays as it is. A game's variable AGVN_WINE_POINTER=0 puts the file back as Proton 9 has it.
 */
public final class AgvnWinePointer {
    private static final String TAG = "AGVN";
    static final String ENV = "AGVN_WINE_POINTER";
    static final String LIB = "lib/wine/aarch64-unix/win32u.so";
    /** win32u.so in proton-9.0-arm64ec.tar.zst (proton_arm64ec_sha256 in scripts/agvn/pins.txt). */
    static final int SIZE = 6_342_480;
    static final String SHA256 = "36a036194a9666df0430e9cdb682cd169ec1dbe7d295a7a22f3ef66312ea50b4";
    static final String ON = "Wine Proton 9: đã sửa chỗ báo nút chuột (win32u.so), game Unity 6 mới không còn nhả nút"
            + " khi ngón tay đang kéo";
    static final String OFF = "Wine Proton 9: trả chỗ báo nút chuột (win32u.so) về như gốc, vì " + ENV + "=0";
    static final String OTHER = "Wine Proton 9: win32u.so khác bản app biết nên để nguyên, game Unity 6 mới có thể nhả"
            + " nút khi ngón tay đang kéo";

    /**
     * {where in the file, the instruction Proton 9 has there, the one that goes in}, process_mouse_message of
     * dlls/win32u/message.c. The message to send is in w1, its flags in w9; the code after these sends them. Phones have
     * the file as this table left it: a later table keeps every place of this one, or the file is no longer known.
     */
    static final int[][] WORDS = {
            {0xdd20c, 0x52840009, 0x14000080}, // a release (w1 = WM_POINTERUP): b any
            {0xdd408, 0x7108051f, 0x528048c1}, // a press: mov w1, #0x246        WM_POINTERDOWN
            {0xdd40c, 0x528400c9, 0x385283aa}, // any: ldurb w10, [x29, #-0xd8]  the MK_ flags, buttons held now
            {0xdd410, 0x528402ca, 0x531c0549}, // ubfiz w9, w10, #4, #2          left 0x10, right 0x20
            {0xdd414, 0x1a890149, 0x121c094a}, // and w10, w10, #0x70
            {0xdd418, 0x7108111f, 0x2a0a0929}, // orr w9, w9, w10, lsl #2        middle 0x40, X1 0x80, X2 0x100
            {0xdd41c, 0x528404ca, 0x5280002b}, // mov w11, #1                    the pointer's number
            {0xdd420, 0x1a890149, 0x34000189}, // cbz w9, none
            {0xdd424, 0x71081d1f, 0x7109183f}, // cmp w1, #0x246
            {0xdd428, 0x5280002b, 0x540000e1}, // b.ne held                      a move, or a release beside others
            {0xdd42c, 0x321a012a, 0x5100052a}, // sub w10, w9, #1
            {0xdd430, 0x1a890149, 0x6a0a013f}, // tst w9, w10
            {0xdd434, 0x71082d1f, 0x54000081}, // b.ne held                      a press beside another button
            {0xdd438, 0x540005e1, 0x528400ca}, // mov w10, #0x2006               PRIMARY, INCONTACT, INRANGE
            {0xdd43c, 0x785283a8, 0x2a0a0129}, // orr w9, w9, w10
            {0xdd440, 0x321c012a, 0x1400006e}, // b send
            {0xdd444, 0x528048c1, 0x528048a1}, // held: mov w1, #0x245           WM_POINTERUPDATE
            {0xdd448, 0xf100051f, 0x321f0529}, // orr w9, w9, #6                 INCONTACT, INRANGE
            {0xdd44c, 0x1a890149, 0x1400006b}, // b send
            {0xdd450, 0xf100091f, 0x71091c3f}, // none: cmp w1, #0x247
            {0xdd454, 0x321b012a, 0x5284004a}, // mov w10, #0x2002               a move: PRIMARY, INRANGE, as before
            {0xdd458, 0x1a890149, 0x52800049}, // mov w9, #2                     the last release: INRANGE
            {0xdd45c, 0xf100411f, 0x1a8a0129}, // csel w9, w9, w10, eq
            {0xdd460, 0x321a012a, 0x14000066}, // b send
            {0xdd5e8, 0x52840049, 0x17ffff89}, // a move (w1 = WM_POINTERUPDATE): b any
    };
    private static volatile String note;

    private AgvnWinePointer() {}

    /** Before Wine starts, off the main thread, with the game's final environment and its Wine. Never throws. */
    public static void apply(EnvVars env, String winePath) {
        note = null;
        if (winePath == null) return;
        try {
            note = set(new File(winePath, LIB), !"0".equals(env.get(ENV)), SHA256);
            if (note != null) Log.i(TAG, note);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "win32u.so not changed", e);
        }
    }

    /** Pure: {@link #patch} with {@link #WORDS}; says what was done, null when nothing was to do. */
    static String set(File lib, boolean on, String sha256) throws IOException {
        Boolean done = patch(lib, on, SIZE, sha256, WORDS);
        return done == null ? null : !done ? OTHER : on ? ON : OFF;
    }

    /**
     * Pure: gives {@code lib} the new instructions of {@code words}, or Proton's own back, when it is the file of
     * {@code size} bytes with {@code sha256} but for them. True when it was changed, false when it is another file of
     * that size, null when nothing was to do (already so, or another Wine's library). Also {@link AgvnWineClip}'s.
     */
    static Boolean patch(File lib, boolean on, int size, String sha256, int[][] words) throws IOException {
        if (lib.length() != size || has(lib, on ? 2 : 1, words)) return null; // the common start
        File made = new File(lib.getPath() + ".agvn");
        try {
            Files.copy(lib.toPath(), made.toPath(), StandardCopyOption.REPLACE_EXISTING);
            put(made, 1, words);
            if (!sha256.equals(AgvnUpdater.sha256(made))) return false;
            if (on) put(made, 2, words);
            // in one step, so that every game's Wine is whole at any time; one still running keeps the file it has open
            Files.move(made.toPath(), lib.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            made.delete();
        }
        return true;
    }

    private static boolean has(File file, int column, int[][] words) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            for (int[] word : words) {
                in.seek(word[0]);
                if (Integer.reverseBytes(in.readInt()) != word[column]) return false;
            }
        }
        return true;
    }

    private static void put(File file, int column, int[][] words) throws IOException {
        try (RandomAccessFile out = new RandomAccessFile(file, "rw")) {
            for (int[] word : words) {
                out.seek(word[0]);
                out.writeInt(Integer.reverseBytes(word[column])); // instructions are little-endian
            }
            out.getFD().sync();
        }
    }

    /** The line for the session's events, once; null when the file was as wanted. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
