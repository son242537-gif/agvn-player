/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** An RPG Maker MV action game (QABS) attacks on the right mouse button, which "Chạy nhẹ" had no way to hold (07/11/2026). */
public class AgvnHtmlRightButtonTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static AgvnLightLayout layout(String kind) throws Exception {
        String json = new String(Files.readAllBytes(new File("src/main/assets/" + AgvnLayouts.assetFor(kind)).toPath()),
                StandardCharsets.UTF_8);
        return AgvnLightLayout.parse(kind, json, AgvnHtmlGame.RUNNER_HTML);
    }

    @Test
    public void aGameWhosePluginsUseTheRightButtonGetsAKeyForIt() throws Exception {
        File plugins = new File(tmp.getRoot(), "www/js/plugins.js");
        plugins.getParentFile().mkdirs();
        Files.write(plugins.toPath(), "var $plugins = [{\"name\":\"QABS\",\"parameters\":{\"Attack\":\"{\\\"input\\\":[\\\"mouse2\\\"]}\"}}];"
                .getBytes(StandardCharsets.UTF_8));
        assertTrue(AgvnHtmlRightButton.wanted(new File(tmp.getRoot(), "www")));
        assertFalse(AgvnHtmlRightButton.wanted(tmp.getRoot()));
        assertFalse(AgvnHtmlRightButton.named("var $plugins = [{\"name\":\"YEP_CoreEngine\"}];"));

        AgvnLightLayout rpg = layout(AgvnLayouts.RPG);
        int keys = rpg.elements.size();
        assertTrue(AgvnHtmlRightButton.add(rpg, "Chuột phải"));
        assertEquals(keys + 1, rpg.elements.size());
        AgvnLightLayout.Element added = rpg.elements.get(keys);
        assertEquals("Chuột phải", added.text);
        assertEquals(AgvnHtmlRightButton.BINDING, added.bindings[0]);
        assertFalse("once", AgvnHtmlRightButton.add(rpg, "Chuột phải"));
        assertFalse("the VN key set's Menu is the right button already",
                AgvnHtmlRightButton.add(layout(AgvnLayouts.VN), "Chuột phải"));
    }

    @Test
    public void theRightButtonIsHeldAsLongAsItsKey() {
        String down = AgvnHtmlKeys.rightButton(true, false), up = AgvnHtmlKeys.rightButton(false, false);
        assertTrue(down.contains("m('mousedown',2,2)") && !down.contains("mouseup"));
        assertTrue(up.contains("m('mouseup',2,0)") && up.contains("contextmenu") && !up.contains("mousedown"));
    }

    /** The left and middle buttons and the wheel stayed at the centre, and so did the right one but on RPG Maker pages. */
    @Test
    public void everyMouseKeyActsWhereThePlayerLastTouchedButTheReadingKeysMenu() throws Exception {
        for (int action : new int[]{AgvnLightActions.LEFT_CLICK, AgvnLightActions.MIDDLE_CLICK, AgvnLightActions.SCROLL_UP, AgvnLightActions.SCROLL_DOWN}) {
            assertTrue(AgvnHtmlKeys.mouse(action).contains("p=window.__agvnPointer,"));
        assertEquals("a tap of two fingers, whose place the page never heard of",
                "window.__agvnPointer={x:innerWidth*0.5,y:innerHeight*0.25};", AgvnHtmlKeys.point(0.5f, 0.25f));
        }
        AgvnLightLayout vn = layout(AgvnLayouts.VN), rpg = layout(AgvnLayouts.RPG);
        AgvnHtmlRightButton.add(rpg, "Chuột phải");
        assertTrue(AgvnHtmlRightButton.menu(vn));
        assertTrue(AgvnHtmlKeys.rightButton(true, true).contains("p=window.TouchInput&&window.__agvnPointer,"));
        for (AgvnLightLayout keys : new AgvnLightLayout[]{rpg, layout(AgvnLayouts.MOUSE), layout(AgvnLayouts.ACTION)}) {
            assertFalse(keys.kind, AgvnHtmlRightButton.menu(keys));
        }
        assertTrue(AgvnHtmlKeys.rightButton(true, false).contains("p=window.__agvnPointer,"));
        vn.elements.get(0).bindings = new String[0]; // a key set of another app can have a key without any
        assertTrue(AgvnHtmlRightButton.menu(vn));
    }
}
