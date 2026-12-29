/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Random;

/**
 * Wine's X11 driver gave up the clip of a game that holds the mouse at one point (no XInput2 in the app's X server), so
 * the app never knew that it holds it, and its camera did not follow a finger (28/12/2026).
 */
public class AgvnWineClipTest {
    private static final long CLIP_WINDOW = 0x5200007, DISPLAY = 0xd15b0000L;
    private static final int RECT = 19, THREAD = 21;
    private static final int[][][] PROTONS = {AgvnWineClip.WORDS_9, AgvnWineClip.WORDS_10};
    /** In each file: XMoveResizeWindow, XFlush, "return TRUE" and the refusal, which calls NtUserClipCursor(NULL). */
    private static final int[][] PLACES =
            {{0x65240, 0x64480, 0x41b48, 0x41b90}, {0x6b700, 0x6aba0, 0x3fda4, 0x3fd7c}};
    private static final String GIVEN_UP = "given up";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** Runs the new instructions of a Proton for a clip: what the driver asks X for, and how it ends. */
    private static String run(int proton, int left, int top, int right, int bottom) {
        int[][] words = PROTONS[proton];
        long[] x = new long[32];
        x[0] = CLIP_WINDOW;
        boolean equal = false;
        String asked = "";
        for (int at = words[0][0]; ; ) {
            if (at == PLACES[proton][2]) return asked + "kept";
            if (at == PLACES[proton][3]) return asked + GIVEN_UP;
            int i = words[(at - words[0][0]) / 4][2], d = i & 31, n = i >>> 5 & 31, m = i >>> 16 & 31, next = at + 4;
            long half = Integer.rotateRight((2 << (i >>> 10 & 31)) - 1, m) & 0xffffffffL, mask = half << 32 | half;
            if (i >>> 15 == 0x2a5 << 7 && n == RECT) {                                        // ldp [x19]
                x[d] = left & 0xffffffffL | (long) top << 32;
                x[i >>> 10 & 31] = right & 0xffffffffL | (long) bottom << 32;
            }
            else if (i >>> 21 == 0x658) x[d] = x[n] - x[m];                                   // sub
            else if (i >>> 22 == 0x3c8 && d == 31) equal = (x[n] & mask) == 0;                // tst #
            else if (i >>> 24 == 0x54 && (i & 15) == 1) next = equal ? next : at + (i << 8 >> 13) * 4;    // b.ne
            else if (i >>> 22 == 0x34d && (i >>> 10 & 63) == 63) x[d] = x[n] >>> (i >>> 16 & 63);         // lsr #
            else if (i >>> 21 == 0x550 && n == 31) x[d] = x[m];                               // mov
            else if (i >>> 10 == 0x3e5 << 12 && n == THREAD) x[d] = DISPLAY;                  // ldr [x21]
            else if (i >>> 23 == 0xa5) x[d] = i >>> 5 & 0xffff;                               // mov #
            else if (i >>> 26 == 0x05) next = at + (i << 6 >> 6) * 4;                         // b
            else if (i >>> 26 == 0x25) {                                                      // bl
                int to = at + (i << 6 >> 6) * 4;
                assertEquals(DISPLAY, x[0]);
                if (to == PLACES[proton][0]) {
                    assertEquals(CLIP_WINDOW, x[1]);
                    asked += (int) x[2] + "," + (int) x[3] + " " + (int) x[4] + "x" + (int) x[5] + ", ";
                }
                else if (to == PLACES[proton][1]) asked += "at once, ";
                else throw new AssertionError("calls " + Integer.toHexString(to));
                for (int r = 0; r <= 18; r++) x[r] = 0xbad0bad0bad0bad0L; // what a call may change
            }
            else throw new AssertionError(Integer.toHexString(i) + " at " + Integer.toHexString(at));
            at = next;
        }
    }

    @Test
    public void aClipToAPointStaysAndTheXServerHearsWhereAtOnce() {
        for (int p = 0; p < PROTONS.length; p++) {
            assertEquals("Unity's locked cursor", "640,360 1x1, at once, kept", run(p, 640, 360, 640, 360));
            assertEquals("SDL's relative mode", "639,359 1x1, at once, kept", run(p, 639, 359, 641, 361));
            assertEquals("a corner", "0,0 1x1, at once, kept", run(p, 0, 0, 0, 0));
            assertEquals("the other", "1919,1079 1x1, at once, kept", run(p, 1919, 1079, 1920, 1080));
        }
    }

    @Test
    public void aLargerClipIsGivenUpAsBefore() {
        for (int p = 0; p < PROTONS.length; p++) {
            for (int w = 0; w < 40; w++) {
                for (int h = 0; h < 40; h++) {
                    String done = run(p, 100, 50, 100 + w, 50 + h);
                    assertEquals(w + "x" + h, w >= 16 || h >= 16, done.equals(GIVEN_UP));
                }
            }
            assertEquals("the game's window", GIVEN_UP, run(p, 240, 60, 1040, 660));
            assertEquals("the screen", GIVEN_UP, run(p, 0, 0, 1280, 720));
            assertEquals("a line of it", GIVEN_UP, run(p, 0, 360, 1280, 360));
            assertEquals("a wide one", GIVEN_UP, run(p, 0, 0, 4096, 0));
        }
    }

    @Test
    public void theTablesAreOneRunOfInstructionsEach() {
        for (int[][] words : PROTONS) {
            for (int i = 0; i < words.length; i++) {
                assertEquals(words[0][0] + 4 * i, words[i][0]);
                assertNotEquals(words[i][1], words[i][2]);
            }
        }
    }

    /** A file of the library's size with Proton's instructions where they are. */
    private static byte[] library(int size, int[][] words) {
        byte[] all = new byte[size];
        new Random(1).nextBytes(all);
        ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
        for (int[] word : words) b.putInt(word[0], word[1]);
        return all;
    }

    @Test
    public void onlyTheseInstructionsChangeAndTheyComeBack() throws Exception {
        int[] sizes = {AgvnWineClip.SIZE_9, AgvnWineClip.SIZE_10};
        for (int p = 0; p < PROTONS.length; p++) {
            byte[] made = library(sizes[p], PROTONS[p]), want = made.clone();
            File lib = new File(tmp.newFolder(), "winex11.so");
            Files.write(lib.toPath(), made);
            String sha256 = AgvnUpdater.sha256(lib);
            assertNull("as Proton has it, wanted so", AgvnWinePointer.patch(lib, false, sizes[p], sha256, PROTONS[p]));
            assertEquals(true, AgvnWinePointer.patch(lib, true, sizes[p], sha256, PROTONS[p]));
            ByteBuffer b = ByteBuffer.wrap(want).order(ByteOrder.LITTLE_ENDIAN);
            for (int[] word : PROTONS[p]) b.putInt(word[0], word[2]);
            assertArrayEquals(want, Files.readAllBytes(lib.toPath()));
            assertNull("the next start", AgvnWinePointer.patch(lib, true, sizes[p], sha256, PROTONS[p]));
            assertEquals(true, AgvnWinePointer.patch(lib, false, sizes[p], sha256, PROTONS[p]));
            assertArrayEquals(made, Files.readAllBytes(lib.toPath()));
        }
    }

    @Test
    public void anotherWinesDriverStaysAsItIsAndTheLogSaysSoOnce() throws Exception {
        File wine = tmp.newFolder(), lib = new File(wine, AgvnWineClip.LIB);
        AgvnWineClip.apply(new EnvVars(), null);
        AgvnWineClip.apply(new EnvVars(), wine.getPath()); // no such file
        assertNull(AgvnWineClip.takeNote());
        assertTrue(lib.getParentFile().mkdirs());
        byte[] other = library(AgvnWineClip.SIZE_10, AgvnWineClip.WORDS_10); // Proton 10's size, and yet not that file
        Files.write(lib.toPath(), other);
        AgvnWineClip.apply(new EnvVars(), wine.getPath());
        String note = AgvnWineClip.takeNote();
        assertTrue(note, note.startsWith("Wine Proton 10: winex11.so khác bản app biết"));
        assertNull(AgvnWineClip.takeNote());
        assertArrayEquals(other, Files.readAllBytes(lib.toPath()));
        assertEquals("nothing left beside it", 1, lib.getParentFile().list().length);
        AgvnWineClip.apply(new EnvVars(AgvnWineClip.ENV + "=0"), wine.getPath());
        assertNull("nothing to put back", AgvnWineClip.takeNote());
        assertNull(AgvnWineClip.note(9, null, true));
        assertNotEquals(AgvnWineClip.note(9, true, true), AgvnWineClip.note(9, true, false));
    }

    @Test
    public void theXServerTellsWhenWinesClipWindowMovesAndWhenItGoes() throws Exception {
        String requests = source("xserver/requests/WindowRequests.java");
        String moved = method(requests, "configureWindow"), gone = method(requests, "unmapWindow");
        String clipWindow = "if (!window.isInputOutput()) client.xServer.agvnMouseLook.";
        assertTrue("where the window is after the request", moved.indexOf(clipWindow + "clipped(window.getX(), window.getY());")
                > moved.indexOf(".configureWindow(window,"));
        assertTrue(gone.contains(clipWindow + "unclipped();"));
        String start = source("XServerDisplayActivity.java");
        int set = start.indexOf("AgvnWineClip.apply(envVars, wineInfo.path)");
        assertTrue("before Wine starts", set > 0 && start.indexOf("LauncherComponent.setEnvVars(envVars)", set) > set);
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + name).toPath()),
                StandardCharsets.UTF_8);
    }

    private static String method(String source, String name) {
        int from = source.indexOf("public static void " + name + "(");
        return source.substring(from, source.indexOf("public static void ", from + 1));
    }
}
