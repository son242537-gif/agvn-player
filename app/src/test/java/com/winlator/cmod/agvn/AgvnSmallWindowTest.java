/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

/** "Cửa sổ nổi": the shape Android takes, and which screens may go into it. */
public class AgvnSmallWindowTest {
    @Test
    public void aGamesOwnShapeIsKept() {
        assertArrayEquals(new int[]{1280, 720}, AgvnSmallWindow.shape(1280, 720));
        assertArrayEquals(new int[]{640, 480}, AgvnSmallWindow.shape(640, 480));
        assertArrayEquals(new int[]{239, 100}, AgvnSmallWindow.shape(239, 100));
    }

    @Test
    public void aShapeAndroidRefusesIsTheNearestItTakes() {
        assertArrayEquals(new int[]{239, 100}, AgvnSmallWindow.shape(2560, 1066));
        assertArrayEquals(new int[]{239, 100}, AgvnSmallWindow.shape(3000, 1000));
        assertArrayEquals(new int[]{100, 239}, AgvnSmallWindow.shape(400, 1000));
        assertArrayEquals(new int[]{16, 9}, AgvnSmallWindow.shape(0, 0));
    }

    /** The film lies over the page, and the page alone is shown: the small window was black. */
    @Test
    public void aFilmOverTheScreenGoesBackIntoThePageFirst() throws Exception {
        String screen = new String(java.nio.file.Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnHtmlActivity.java").toPath()), "UTF-8");
        int close = screen.indexOf("if (in && picks != null) picks.close();");
        assertTrue(close > 0 && close < screen.indexOf("AgvnSmallWindow.changed(this, in);"));
        assertTrue("Back on a locked screen shows the way out, and the film stays", screen.contains("if (!AgvnTouchLock.on(this) && picks != null && picks.close()) return;"));
    }

    /** Android throws at a screen that asks for the window without this. */
    @Test
    public void theScreensThatOfferItMayGoIntoIt() throws Exception {
        NodeList screens = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/AndroidManifest.xml")).getElementsByTagName("activity");
        Set<String> may = new TreeSet<>();
        for (int i = 0; i < screens.getLength(); i++) {
            Element screen = (Element) screens.item(i);
            String name = screen.getAttribute("android:name");
            if ("true".equals(screen.getAttribute("android:supportsPictureInPicture"))) may.add(name.substring(name.lastIndexOf('.') + 1));
        }
        assertEquals("[AgvnHtmlActivity, AgvnRenpy7Activity, AgvnRenpyActivity, XServerDisplayActivity]", may.toString());
    }

    /** The Vulkan view kept the whole screen's size: a third of the small picture was black (POCO, 30/12/2026). */
    @Test
    public void thePictureTakesTheSmallWindowsSize() throws Exception {
        String view = new String(java.nio.file.Files.readAllBytes(new File(
                "src/main/java/com/winlator/cmod/widget/VulkanXServerView.java").toPath()), java.nio.charset.StandardCharsets.UTF_8);
        String resized = view.substring(view.indexOf("public void onSurfaceChanged(int width, int height)"));
        assertEquals("surfaceWidth = width; surfaceHeight = height;", resized.split("\\R")[1].trim());
    }
}
