/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Random;

/** Proton 9's pointer messages: a drag in a newer Unity 6 game came as "released" at every move (26/11/2026). */
public class AgvnWinePointerTest {
    private static final int UPDATE = 0x245, DOWN = 0x246, UP = 0x247; // WM_POINTER...
    private static final int MOVE_AT = 0xdd5e8, PRESS_AT = 0xdd408, RELEASE_AT = 0xdd20c, SEND = 0xdd5f8;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** Wine b94237cd3486, from its source: {message, flags} for the MK_ flags of a mouse message. */
    private static int[] wine(int at, int mk) {
        int held = 0;
        int[][] buttons = {{0x01, 0x10}, {0x02, 0x20}, {0x10, 0x40}, {0x20, 0x80}, {0x40, 0x100}};
        for (int[] b : buttons) if ((mk & b[0]) != 0) held |= b[1];
        int flags = 0x2 | (held != 0 ? held | 0x4 : 0); // INRANGE, INCONTACT
        if (at == MOVE_AT) return new int[]{UPDATE, held == 0 ? flags | 0x2000 : flags}; // PRIMARY
        if (at == RELEASE_AT) return new int[]{held != 0 ? UPDATE : UP, flags};
        return (held & (held - 1)) != 0 ? new int[]{UPDATE, flags} : new int[]{DOWN, flags | 0x2000};
    }

    /** Runs the new instructions from {@code at} until the message is sent: {message, flags, pointer number}. */
    private static int[] run(int at, int message, int mk) {
        int[] w = new int[32];
        w[1] = message;
        boolean equal = false;
        for (int steps = 0; at != SEND; steps++) {
            if (steps > 40) throw new AssertionError("no end");
            int i = 0;
            for (int[] word : AgvnWinePointer.WORDS) if (word[0] == at) i = word[2];
            int d = i & 31, n = i >>> 5 & 31, m = i >>> 16 & 31, imm12 = i >>> 10 & 0xfff, next = at + 4;
            int branch = at + (i << 8 >> 13) * 4, ones = (2 << (i >>> 10 & 31)) - 1;
            int mask = Integer.rotateRight(ones, i >>> 16 & 31);
            if (i >>> 26 == 0x05) next = at + (i << 6 >> 6) * 4;                              // b
            else if (i >>> 24 == 0x54) next = equal == ((i & 1) == 0) ? branch : next;        // b.eq, b.ne
            else if (i >>> 24 == 0x34) next = w[d] == 0 ? branch : next;                      // cbz
            else if (i >>> 23 == 0xa5) w[d] = i >>> 5 & 0xffff;                               // mov
            else if (i >>> 21 == 0x1c2) {                                                     // ldurb [x29, #-0xd8]
                assertEquals("where Proton 9 keeps the MK_ flags", 29 << 8 | 0xd8, n << 8 | -(i << 11 >> 23));
                w[d] = mk & 0xff;
            }
            else if (i >>> 22 == 0x14c) w[d] = (w[n] & ones) << 32 - (i >>> 16 & 63);         // ubfiz
            else if (i >>> 22 == 0x048) w[d] = w[n] & mask;                                   // and #
            else if (i >>> 22 == 0x0c8) w[d] = w[n] | mask;                                   // orr #
            else if (i >>> 21 == 0x150) w[d] = w[n] | w[m] << (i >>> 10 & 63);                // orr, lsl
            else if (i >>> 22 == 0x144) w[d] = w[n] - imm12;                                  // sub #
            else if (i >>> 22 == 0x1c4 && d == 31) equal = w[n] == imm12;                     // cmp #
            else if (i >>> 21 == 0x350 && d == 31) equal = (w[n] & w[m]) == 0;                // tst
            else if (i >>> 21 == 0x0d4 && (i >>> 12 & 15) == 0) w[d] = equal ? w[n] : w[m];   // csel eq
            else throw new AssertionError(Integer.toHexString(i) + " at " + Integer.toHexString(at));
            at = next;
        }
        return new int[]{w[1], w[9], w[11]};
    }

    @Test
    public void everyMouseMessageSaysWhichButtonsAreHeld() {
        assertArrayEquals("a finger that drags", new int[]{UPDATE, 0x16, 1}, run(MOVE_AT, UPDATE, 1));
        assertArrayEquals("a move with nothing held, as before", new int[]{UPDATE, 0x2002, 1}, run(MOVE_AT, UPDATE, 0));
        assertArrayEquals("a tap, as before", new int[]{DOWN, 0x2016, 1}, run(PRESS_AT, 0, 1));
        assertArrayEquals("shooting while aiming", new int[]{UPDATE, 0x36, 1}, run(PRESS_AT, 0, 3));
        assertArrayEquals("and still aiming", new int[]{UPDATE, 0x26, 1}, run(RELEASE_AT, UP, 2));
        for (int mk = 0; mk < 0x80; mk++) { // Shift and Ctrl among them
            for (int at : new int[]{MOVE_AT, PRESS_AT, RELEASE_AT}) {
                int[] sent = run(at, at == MOVE_AT ? UPDATE : at == RELEASE_AT ? UP : 0, mk), as = wine(at, mk);
                assertArrayEquals(Integer.toHexString(at) + " " + mk, new int[]{as[0], as[1], 1}, sent);
            }
        }
    }

    /** A file of the library's size with Proton 9's instructions where they are. */
    private static byte[] library() {
        byte[] all = new byte[AgvnWinePointer.SIZE];
        new Random(1).nextBytes(all);
        ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
        for (int[] word : AgvnWinePointer.WORDS) b.putInt(word[0], word[1]);
        return all;
    }

    @Test
    public void onlyTheseInstructionsChangeAndTheyComeBack() throws Exception {
        byte[] made = library();
        File lib = new File(tmp.newFolder(), "win32u.so");
        Files.write(lib.toPath(), made);
        String sha256 = AgvnUpdater.sha256(lib);
        assertNull("as Proton 9 has it, wanted so", AgvnWinePointer.set(lib, false, sha256));
        assertEquals(AgvnWinePointer.ON, AgvnWinePointer.set(lib, true, sha256));
        byte[] want = made.clone();
        ByteBuffer b = ByteBuffer.wrap(want).order(ByteOrder.LITTLE_ENDIAN);
        for (int[] word : AgvnWinePointer.WORDS) b.putInt(word[0], word[2]);
        assertArrayEquals(want, Files.readAllBytes(lib.toPath()));
        assertNull("the next start", AgvnWinePointer.set(lib, true, sha256));
        assertEquals(AgvnWinePointer.OFF, AgvnWinePointer.set(lib, false, sha256));
        assertArrayEquals(made, Files.readAllBytes(lib.toPath()));
        assertEquals("nothing left beside it", 1, lib.getParentFile().list().length);
    }

    @Test
    public void whatAnEarlierTableLeftIsReplaced() throws Exception {
        File lib = new File(tmp.newFolder(), "win32u.so");
        Files.write(lib.toPath(), library());
        String sha256 = AgvnUpdater.sha256(lib);
        AgvnWinePointer.set(lib, true, sha256);
        byte[] want = Files.readAllBytes(lib.toPath()), earlier = want.clone();
        earlier[MOVE_AT] ^= 1; // the same places, one of them with another instruction
        Files.write(lib.toPath(), earlier);
        assertEquals(AgvnWinePointer.ON, AgvnWinePointer.set(lib, true, sha256));
        assertArrayEquals(want, Files.readAllBytes(lib.toPath()));
    }

    @Test
    public void anotherWinesLibraryStaysAsItIs() throws Exception {
        File lib = new File(tmp.newFolder(), "win32u.so");
        assertNull("no such file", AgvnWinePointer.set(lib, true, AgvnWinePointer.SHA256));
        assertFalse(lib.exists());
        byte[] other = library();
        Files.write(lib.toPath(), other); // of the same size, with the same instructions there, and yet not that file
        assertEquals(AgvnWinePointer.OTHER, AgvnWinePointer.set(lib, true, AgvnWinePointer.SHA256));
        assertArrayEquals(other, Files.readAllBytes(lib.toPath()));
        assertEquals(1, lib.getParentFile().list().length);
        Files.write(lib.toPath(), new byte[1_321_144]); // Proton 10's
        assertNull(AgvnWinePointer.set(lib, true, AgvnWinePointer.SHA256));
    }
}
