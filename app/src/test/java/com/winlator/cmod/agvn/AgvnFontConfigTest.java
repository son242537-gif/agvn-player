/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/** The app's fonts and smoothing for a game whose text is missing: a fix, off for every other game. */
public class AgvnFontConfigTest {
    @Test
    public void namesTheAppsOwnFoldersAndRules() throws Exception {
        String usr = "/data/user/0/com.agvn.player/files/imagefs/usr/";
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        builder.setEntityResolver((id, url) -> new org.xml.sax.InputSource(new java.io.StringReader(""))); // fonts.dtd
        Document xml = builder.parse(new ByteArrayInputStream(AgvnFontConfig.text(
                new File("/data/user/0/com.agvn.player/files/imagefs")).getBytes(StandardCharsets.UTF_8)));
        assertEquals("fontconfig", xml.getDocumentElement().getTagName());
        assertEquals(usr + "share/fonts", xml.getElementsByTagName("dir").item(0).getTextContent());
        assertEquals(usr + "var/cache/fontconfig", xml.getElementsByTagName("cachedir").item(0).getTextContent());
        NodeList rules = xml.getElementsByTagName("include");
        assertEquals(AgvnFontConfig.RULES.length, rules.getLength());
        assertEquals(usr + "etc/fonts/conf.avail/10-antialias.conf", rules.item(0).getTextContent());
    }

    @Test
    public void onlyAFixForMissingTextWithAWayBack() throws IOException {
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all())
            assertEquals(p.id, p.id.equals("report-text"), p.fixes.contains(AgvnFontConfig.FIX));
        List<String> fixes = AgvnDoctorTest.catalog.byId("report-text").fixes;
        assertTrue("the game's language first", fixes.indexOf(AgvnFontConfig.FIX) > fixes.indexOf("locale-zh"));
        assertTrue(AgvnRepair.keys().contains(AgvnFontConfig.EXTRA));
        assertTrue(AgvnRepairFixes.IDS.contains(AgvnFontConfig.FIX));
        assertFalse(AgvnFixes.fits(AgvnFontConfig.FIX, AgvnHtmlGame.RUNNER_RENPY));
    }
}
