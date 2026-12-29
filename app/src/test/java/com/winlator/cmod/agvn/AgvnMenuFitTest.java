/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

/** The buttons of a Windows game's menu: all in view on the lowest screens, each with its word. */
public class AgvnMenuFitTest {
    private static final File RES = new File("src/main/res");

    @Test
    public void everyButtonIsInViewOnALowScreen() throws Exception {
        Element rail = rail();
        int buttons = buttons(rail).size();
        assertEquals(7, buttons);
        float around = dp(rail, "layout_marginTop") + dp(rail, "layout_marginBottom") + dp(rail, "paddingTop") + dp(rail, "paddingBottom");
        for (int screen : new int[]{320, 340, 360, 384, 393, 412, 480, 800}) for (float density : new float[]{1, 1.5f, 2, 2.625f, 3, 3.5f}) {
            int room = (int) ((screen - around) * density), height = AgvnMenuFit.button(room, buttons, density);
            String at = screen + " dp at " + density;
            assertTrue(at + ": the power button is cut off", height * buttons <= room);
            assertTrue(at + ": no room for an icon and its word", height >= (22 + 16) * density);
            if (screen >= 360) assertTrue(at + ": hard to hit", height >= 48 * density - 1);
        }
        assertEquals("a tall screen leaves the rest free", 112, AgvnMenuFit.button(3000, buttons, 2));
        assertEquals("not measured yet", 0, AgvnMenuFit.button(-20, buttons, 2));
    }

    @Test
    public void aWordUnderEachIcon() throws Exception {
        for (Element button : buttons(rail())) {
            List<Element> parts = children(button);
            assertEquals(id(button), 2, parts.size());
            assertEquals(id(button), "ImageView", parts.get(0).getTagName()); // the activity turns ⏸ into ▶ there
            assertEquals(id(button), "TextView", parts.get(1).getTagName());
            assertTrue(id(button), parts.get(1).getAttribute("android:text").startsWith("@string/"));
        }
    }

    @Test
    public void onlyThePanelsScroll() throws Exception {
        assertEquals("a column that scrolls away takes the power button with it", 0,
                parse("layout/xserver_display_activity.xml").getElementsByTagName("ScrollView").getLength());
        NodeList panels = parse("layout/left_sidebar_original.xml").getElementsByTagName("ScrollView");
        assertEquals(5, panels.getLength());
        for (int i = 0; i < panels.getLength(); i++)
            assertEquals("match_parent", ((Element) panels.item(i)).getAttribute("android:layout_height"));
        assertEquals("a touch beside the rows is the menu's, not the game's", "true",
                parse("layout/left_sidebar.xml").getDocumentElement().getAttribute("android:clickable"));
    }

    @Test
    public void theGuideNamesTheButtonsAsTheyAre() throws Exception {
        for (String language : new String[]{"", "-en", "-in", "-th", "-tl", "-zh-rCN"}) {
            String guide = parse("values" + language + "/agvn_guide_strings.xml").getDocumentElement().getTextContent();
            for (String[] word : new String[][]{{"strings", "video"}, {"agvn_ui_strings", "agvn_nav_controls"}, {"strings", "exit"}}) {
                String label = string(parse("values" + language + "/" + word[0] + ".xml"), word[1]);
                assertTrue("values" + language + ": " + label, guide.contains(label));
            }
        }
    }

    private static Element rail() throws Exception {
        NodeList all = parse("layout/left_sidebar.xml").getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++)
            if (id((Element) all.item(i)).equals("@+id/IngameSidebarRail")) return (Element) all.item(i);
        throw new AssertionError("no rail");
    }

    private static List<Element> buttons(Element rail) {
        List<Element> buttons = new ArrayList<>();
        for (Element child : children(rail)) if (!id(child).isEmpty()) buttons.add(child);
        return buttons;
    }

    private static List<Element> children(Element parent) {
        List<Element> children = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) if (n instanceof Element) children.add((Element) n);
        return children;
    }

    private static String id(Element view) {
        return view.getAttribute("android:id");
    }

    private static float dp(Element view, String attribute) {
        return Float.parseFloat(view.getAttribute("android:" + attribute).replace("dp", ""));
    }

    private static String string(Document strings, String name) {
        NodeList all = strings.getElementsByTagName("string");
        for (int i = 0; i < all.getLength(); i++)
            if (((Element) all.item(i)).getAttribute("name").equals(name)) return all.item(i).getTextContent();
        throw new AssertionError("no string " + name);
    }

    private static Document parse(String file) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(RES, file));
    }
}
