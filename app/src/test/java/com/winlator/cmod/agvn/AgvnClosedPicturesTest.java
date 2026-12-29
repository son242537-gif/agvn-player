package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * A closed or resized window's picture goes back to Android: upstream kept each until the app closed. The buffers are
 * native, so the hooks are checked in the sources.
 */
public class AgvnClosedPicturesTest {
    private final List<Integer> back = new ArrayList<>();

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/" + path).toPath()), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
    }

    @Test
    public void aGameThatClosesFewWindowsRunsAsBefore() {
        AgvnClosedPictures closed = new AgvnClosedPictures();
        for (int i = 0; i < 9; i++) closed.add(1280, 720, () -> back.add(0)); // 31.6 MB
        assertTrue(back.isEmpty());
        assertEquals("Hình của cửa sổ đã đóng hoặc đổi cỡ: 9 cái, 32 MB; đã trả Android 0 cái, 0 MB", closed.takeNote());
        assertNull("told once", closed.takeNote());
    }

    @Test
    public void theOldestGoBackPastTheLimit() {
        AgvnClosedPictures closed = new AgvnClosedPictures();
        for (int i = 0; i < 100; i++) {
            int n = i;
            closed.add(1280, 720, () -> back.add(n));
        }
        assertEquals(91, back.size());
        assertEquals(0, (int) back.get(0));
        assertEquals("each once, the last nine wait", 90, (int) back.get(90));
        assertEquals("Hình của cửa sổ đã đóng hoặc đổi cỡ: 100 cái, 352 MB; đã trả Android 91 cái, 320 MB",
                closed.takeNote());
    }

    @Test
    public void allGoBackWhenAndroidHasNoneLeft() {
        AgvnClosedPictures closed = new AgvnClosedPictures();
        assertFalse(closed.giveAllBack());
        closed.add(4096, 4096, () -> back.add(1)); // larger than the limit alone
        assertEquals(1, back.size());
        closed.add(64, 64, () -> back.add(2));
        assertTrue(closed.giveAllBack());
        assertEquals(2, back.size());
        assertFalse(closed.giveAllBack());
    }

    @Test
    public void closedAndResizedWindowsGiveTheirPicturesBack() throws Exception {
        String windows = source("java/com/winlator/cmod/xserver/WindowManager.java");
        assertTrue(windows.contains("window.getContent().releaseClosed();"));
        assertTrue("only once the new one is there",
                windows.contains("window.setContent(newContent);\n            oldContent.releaseClosed();"));
        String drawables = source("java/com/winlator/cmod/xserver/DrawableManager.java");
        assertTrue("the renderer first", drawables.contains("view.agvnForget(drawable)"));
        String drawable = source("java/com/winlator/cmod/xserver/Drawable.java");
        assertTrue("no unused picture behind a game's frame",
                drawable.contains("public void setGPUImage(GPUImage texture) {\n        release();"));
        // the EGL and DisplayX renderers draw it from a pointer: with a reference of their own, dropped where they draw
        String jni = source("cpp/winlator/renderer/renderer_jni.cpp");
        assertEquals("root, window, cursor", 4, jni.split("if \\(drawable->ahb\\) AHardwareBuffer_acquire", -1).length);
        assertTrue(jni.contains("if (newAhb) AHardwareBuffer_acquire(newAhb);") && jni.contains("dropBuffer(oldAhb);"));
        assertTrue(jni.contains("renderer.queueEvent([ahb] { AHardwareBuffer_release(ahb); });"));
        String displayX = source("cpp/winlator/renderer/displayx.cpp");
        assertTrue(displayX.indexOf("pfnASurfaceTransactionApply(presentTransaction);")
                < displayX.indexOf("for (auto *ahb : retired) AHardwareBuffer_release(ahb);"));
    }
}
