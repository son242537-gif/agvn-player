/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.renderer.ViewTransformation;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A 1280 x 720 game on a phone's 2400 x 1080 view: 1920 wide between two black bars of 240. */
public class AgvnPictureShiftTest {
    private static final int W = 1280, H = 720, VIEW_W = 2400, VIEW_H = 1080;
    private static final int[][] POINTS = {{0, 0}, {640, 360}, {1279, 719}, {900, 650}, {100, 30}};

    private final AgvnPictureShift shift = new AgvnPictureShift();
    private final ViewTransformation bars = new ViewTransformation();

    public AgvnPictureShiftTest() {
        bars.update(VIEW_W, VIEW_H, W, H);
    }

    @Test
    public void aTapOnOkBelowTheNameJustTypedClicksOk() {
        typeAt(700, 600);
        vulkan(1, true);
        float[] ok = onScreen(900, 650);
        assertEquals("the keyboard moved the picture half a screen up", 435, ok[1], 0.5f);
        assertEquals("where the tap went before", 290, plainY(ok[1]), 0.5f);
        assertSees(900, 650, ok);

        shift.touched();
        shift.pointer(900, 650);
        vulkan(1, true);
        assertArrayEquals("the tap leaves the picture where it is", ok, onScreen(900, 650), 0.01f);
        shift.settled(900, 650);
        shift.pointer(900, 650);
        vulkan(1, true);
        assertArrayEquals("also once the finger is gone", ok, onScreen(900, 650), 0.01f);

        shift.pointer(900, 100);
        vulkan(1, true);
        assertEquals("a mouse or a stick takes the picture along, as before", 150, onScreen(900, 100)[1], 0.5f);
        vulkan(1, false);
        assertNull("the keyboard closed: the usual place", shift.shown(640, 360));
        typeAt(700, 300);
        vulkan(1, true);
        assertEquals("opened again for another name, a quarter from the top", 270, onScreen(700, 300)[1], 0.5f);
    }

    @Test
    public void bothRenderersReadATouchWhereTheyDraw() {
        for (int[] pointer : POINTS) for (float zoom : new float[]{1, 1.25f, 2, 3}) for (boolean keyboard : new boolean[]{false, true}) {
            shift.pointer(pointer[0], pointer[1]);
            for (int renderer = 0; renderer < 3; renderer++) {
                if (renderer == 0) vulkan(zoom, keyboard);
                else {
                    ViewTransformation view = renderer == 1 ? bars : null;
                    float[] moved = shift.centred(view, zoom, keyboard, W, H);
                    draw(moved, keyboard ? 1 : zoom, view);
                }
                String at = "renderer " + renderer + ", pointer " + pointer[0] + "," + pointer[1] + ", zoom " + zoom + ", keyboard " + keyboard;
                if (zoom == 1 && !keyboard) assertNull(at, shift.shown(640, 360));
                else for (int[] p : POINTS) {
                    float[] d = onScreen(p[0], p[1]), seen = shift.shown(d[0] / VIEW_W * W, d[1] / VIEW_H * H);
                    assertNotNull(at, seen);
                    assertArrayEquals(at, new float[]{p[0], p[1]}, seen, 0.01f);
                }
            }
        }
    }

    @Test
    public void theOtherRenderersPictureIsWhereItWas() {
        for (int x = 0; x < W; x += 97) for (int y = 0; y < H; y += 53) for (float zoom = 1; zoom <= 3; zoom += 0.25f) for (int k = 0; k < 2; k++) {
            // egl.cpp before: the pointer in the middle, or a quarter from the top with the keyboard up
            float z = k == 1 ? 1 : zoom, left = 0, top = 0;
            if (z != 1) left = Math.max(0, Math.min(x * z - W * 0.5f, W * Math.abs(1 - z)));
            if (k == 1 || z != 1) top = Math.max(0, Math.min(y * z - H * (k == 1 ? 0.25f : 0.5f), H * (z != 1 ? Math.abs(1 - z) : 0.5f)));
            shift.pointer(x, y);
            assertArrayEquals(new float[]{left, top}, shift.centred(bars, zoom, k == 1, W, H), 0.001f);
        }
    }

    @Test
    public void theMagnifierKeepsStillForASecondTap() {
        shift.pointer(640, 360);
        vulkan(3, false);
        float[] button = onScreen(700, 400);
        for (int tap = 0; tap < 2; tap++) {
            assertSees(700, 400, button);
            shift.touched();
            shift.pointer(700, 400);
            vulkan(3, false);
        }
        shift.settled(700, 400);
        vulkan(3, false);
        assertEquals("then it goes on to the pointer", 700 * 1.5f + 240, onScreen(700, 400)[0], 0.5f);
        assertTrue("so that the player gets to the rest of the picture", button[0] > onScreen(700, 400)[0]);
    }

    @Test
    public void theVulkanViewNotesWhatItDrawsWith() throws IOException {
        String view = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/widget/VulkanXServerView.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(view.contains("screenOffsetYRelativeToCursor, ox, oy, sx, sy);"));
        assertTrue(view.contains("nativeSetTransformAndScissor(nativeHandle, ox, oy, sx, sy,"));
        assertTrue(view.contains("ox = viewTransformation.sceneOffsetX + ptrX * viewTransformation.sceneScaleX * (1f - zoom);"));
        assertEquals("between bars and stretched", 3, view.split(
                java.util.regex.Pattern.quote("oy = viewTransformation.sceneOffsetY - py + ptrY * viewTransformation.sceneScaleY * (1f - zoom);")).length);
        assertTrue("the whole view", view.contains("oy = -py;"));
    }

    /** "Vừa màn hình": there the keyboard lay over a field low in the picture, and the magnifier did nothing. */
    @Test
    public void aFittedWindowMovesToo() {
        for (float[] rect : new float[][]{{0, 0, W, H}, {300, 150, 640, 400}, {-10, -20, 1400, 800}}) for (int k = 0; k < 2; k++) {
            float[] usual = AgvnFitMath.render(rect, W, H, VIEW_W, VIEW_H, k == 1);
            float x = rect[0] + rect[2] * 0.6f, y = rect[1] + rect[3] * 0.9f;
            typeAt((int) x, (int) y);
            take(shift.fitted(usual, 1, false, H));
            assertNull("its usual place", shift.shown(640, 360));
            float plain = onScreen(x, y)[1];
            take(shift.fitted(usual, 1, true, H));
            float[] field = onScreen((int) x, (int) y);
            assertTrue("half a view up, or a quarter from the top: " + plain + " -> " + field[1],
                    Math.abs(plain - field[1] - VIEW_H / 2f) < 2 || Math.abs(field[1] - VIEW_H / 4f) < 2);
            assertSees((int) x, (int) y, field);
            take(shift.fitted(usual, 2, false, H));
            assertEquals("enlarged around the pointer", plain, onScreen(x, y)[1], 4);
            assertEquals(2 * usual[2], sx, 0.001f);
            assertSees((int) x, (int) y, onScreen((int) x, (int) y));
        }
    }

    @Test
    public void aKeyboardOverMoreThanHalfTheScreen() {
        typeAt(700, 618);
        shift.covers(0.64f);
        assertEquals("the field and the button below it show", 438, shift.up(618, H), 0.01f);
        assertEquals("never past the picture's end", 0.64f * H, shift.up(719, H), 0.01f);
        assertEquals(438, shift.centred(bars, 1, true, W, H)[1], 0.01f);
        shift.covers(0.3f);
        assertEquals("as before", H / 2f, shift.up(618, H), 0.01f);
    }

    private void take(float[] at) {
        ox = at[0];
        oy = at[1];
        sx = at[2];
        sy = at[3];
    }

    private void typeAt(int x, int y) {
        shift.pointer(x, y);
        shift.typing(y);
    }

    private float ox, oy, sx, sy;

    /** VulkanXServerView.updateTransform between the black bars. */
    private void vulkan(float zoom, boolean keyboard) {
        float py = keyboard ? Math.max(0, Math.min(shift.typingY() - H / 4f, H / 2)) : 0;
        ox = bars.sceneOffsetX + shift.x() * bars.sceneScaleX * (1 - zoom);
        oy = bars.sceneOffsetY - py + shift.y() * bars.sceneScaleY * (1 - zoom);
        sx = bars.sceneScaleX * zoom;
        sy = bars.sceneScaleY * zoom;
        shift.drawn(keyboard || zoom != 1, ox, oy, sx, sy);
    }

    /** egl.cpp's drawFrame: moved and enlarged, in a viewport that is the picture between its bars or the whole view. */
    private void draw(float[] moved, float zoom, ViewTransformation view) {
        float x = view == null ? 0 : view.viewOffsetX / (float) VIEW_W * W, y = view == null ? 0 : view.viewOffsetY / (float) VIEW_H * H;
        float w = view == null ? 1 : view.viewWidth / (float) VIEW_W, h = view == null ? 1 : view.viewHeight / (float) VIEW_H;
        ox = x - moved[0] * w;
        oy = y - moved[1] * h;
        sx = zoom * w;
        sy = zoom * h;
    }

    /** Where the game's point (x, y) is drawn, in the view's pixels. */
    private float[] onScreen(float x, float y) {
        return new float[]{(x * sx + ox) / W * VIEW_W, (y * sy + oy) / H * VIEW_H};
    }

    private void assertSees(float x, float y, float[] finger) {
        assertArrayEquals(new float[]{x, y}, shift.shown(finger[0] / VIEW_W * W, finger[1] / VIEW_H * H), 0.01f);
    }

    /** The game's height at that of the view, with the picture in its usual place. */
    private static float plainY(float y) {
        return y / VIEW_H * H;
    }
}
