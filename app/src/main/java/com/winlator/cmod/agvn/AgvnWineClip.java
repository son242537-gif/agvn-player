/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.EnvVars;

import java.io.File;
import java.io.IOException;

/**
 * A game that holds the mouse clips the cursor to one point and hides it (Unity's CursorLockMode.Locked, SDL's relative
 * mode). Wine's X11 driver holds the pointer there only with XInput2, which the app's X server does not have, and
 * without it the driver gives the clip up for good: X11DRV_ClipCursor calls NtUserClipCursor(NULL). The game's clip was
 * gone some milliseconds after it was set, so agvn-winhandler.exe, which reads it every 50 ms, never told of it, and
 * the app took the mouse for an ordinary one ({@link AgvnMouseLook}): a finger moved the cursor to where it was instead
 * of turning the camera by its movement.
 *
 * <p>The wineserver holds the cursor by itself, whatever the X server can do, and that is all such a game needs: its
 * mouse then moves by SendInput. {@link #WORDS_9} and {@link #WORDS_10} take the place of the instructions that wrote
 * the refusal into Wine's log. A clip of less than 16 pixels each way stays, and the driver moves its clip window
 * there, as it does when it can clip. That request tells the app's X server at once that the game holds the mouse, and
 * where ({@link AgvnMouseLook#clipped}); when the clip ends the driver unmaps that window, as ever. A larger clip (a
 * window, the screen) is given up as before. A library is changed only when it is the one of the app's Proton 9 or
 * Proton 10, byte for byte; any other Wine stays as it is. A game's variable AGVN_WINE_CLIP=0 puts the file back.
 */
public final class AgvnWineClip {
    private static final String TAG = "AGVN";
    static final String ENV = "AGVN_WINE_CLIP";
    static final String LIB = "lib/wine/aarch64-unix/winex11.so";
    /** winex11.so in proton-9.0-arm64ec.tar.zst (proton_arm64ec_sha256 in scripts/agvn/pins.txt). */
    static final int SIZE_9 = 2_382_160;
    static final String SHA256_9 = "044909c83479f7b2fb8c997025bcf2ba020cc300721c332669374132a4815db1";
    /** winex11.so in proton-10.0-4-arm64ec.wcp (proton10_wcp_sha256). */
    static final int SIZE_10 = 488_488;
    static final String SHA256_10 = "97777cb8d9f3cb6edd0701dd34a600a62578bd5ba7ebc9524a4cffa1dce746f6";

    /**
     * {where in the file, the instruction Proton has there, the one that goes in}, X11DRV_ClipCursor of
     * dlls/winex11.drv/mouse.c. There x0 is the driver's clip window, x19 the rectangle, x21 the thread's X data (its
     * connection first); the code after these gives the clip up. Phones have the file as these tables left it: a later
     * table keeps every place of its own, or the file is no longer known.
     */
    static final int[][] WORDS_9 = {
            {0x41b5c, 0x361001a8, 0xa9402262}, // ldp x2, x8, [x19]                {left, top}, {right, bottom}
            {0x41b60, 0x29400a61, 0xcb020108}, // sub x8, x8, x2                   {width, height}
            {0x41b64, 0x29411263, 0xf21c6d1f}, // tst x8, #0xfffffff0fffffff0      either of them 16 or more
            {0x41b68, 0x90fffe80, 0x54000141}, // b.ne give up                     as before
            {0x41b6c, 0x9138ec00, 0xd360fc43}, // lsr x3, x2, #32                  y = top; x = left is in w2
            {0x41b70, 0x940003d0, 0xaa0003e1}, // mov x1, x0                       the clip window
            {0x41b74, 0xaa0003e4, 0xf94002a0}, // ldr x0, [x21]                    the connection
            {0x41b78, 0xf0fffe62, 0x52800024}, // mov w4, #1
            {0x41b7c, 0x912ff042, 0x52800025}, // mov w5, #1
            {0x41b80, 0xf0fffe63, 0x94008db0}, // bl XMoveResizeWindow
            {0x41b84, 0x9113a863, 0xf94002a0}, // ldr x0, [x21]
            {0x41b88, 0x52800040, 0x94008a3e}, // bl XFlush
            {0x41b8c, 0x97fffea9, 0x17ffffef}, // b return TRUE
    };
    /** The same instructions at Proton 10's place. */
    static final int[][] WORDS_10 = {
            {0x3fd40, 0xb00001c8, 0xa9402262},
            {0x3fd44, 0x396f5108, 0xcb020108},
            {0x3fd48, 0x361001a8, 0xf21c6d1f},
            {0x3fd4c, 0x29400a61, 0x54000181}, // b.ne give up
            {0x3fd50, 0x29411263, 0xd360fc43},
            {0x3fd54, 0xf0fffe60, 0xaa0003e1},
            {0x3fd58, 0x913cc000, 0xf94002a0},
            {0x3fd5c, 0x940005d2, 0x52800024},
            {0x3fd60, 0xaa0003e4, 0x52800025},
            {0x3fd64, 0xd0fffe62, 0x9400ae67}, // bl XMoveResizeWindow
            {0x3fd68, 0x91241c42, 0xf94002a0},
            {0x3fd6c, 0xd0fffe63, 0x9400ab8d}, // bl XFlush
            {0x3fd70, 0x91092063, 0x1400000d}, // b return TRUE
    };
    private static volatile String note;

    private AgvnWineClip() {}

    /** Before Wine starts, off the main thread, with the game's final environment and its Wine. Never throws. */
    public static void apply(EnvVars env, String winePath) {
        note = null;
        if (winePath == null) return;
        try {
            File lib = new File(winePath, LIB);
            boolean on = !"0".equals(env.get(ENV));
            note = note(9, AgvnWinePointer.patch(lib, on, SIZE_9, SHA256_9, WORDS_9), on);
            if (note == null) note = note(10, AgvnWinePointer.patch(lib, on, SIZE_10, SHA256_10, WORDS_10), on);
            if (note != null) Log.i(TAG, note);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "winex11.so not changed", e);
        }
    }

    /** What {@link AgvnWinePointer#patch} did with Proton {@code version}'s library, for the log; null for nothing. */
    static String note(int version, Boolean done, boolean on) {
        if (done == null) return null;
        return "Wine Proton " + version + ": " + (!done
                ? "winex11.so khác bản app biết nên để nguyên, game giữ chuột ở một điểm có thể không xoay được camera"
                : on ? "game giữ chuột ở một điểm thì Wine giữ thật (winex11.so), kéo ngón tay xoay được camera"
                : "trả chỗ giữ chuột (winex11.so) về như gốc, vì " + ENV + "=0");
    }

    /** The line for the session's events, once; null when the file was as wanted. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
