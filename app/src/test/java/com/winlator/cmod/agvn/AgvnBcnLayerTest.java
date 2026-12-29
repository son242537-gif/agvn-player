/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.container.Container;

import org.junit.Test;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** libagvnbcn.so: which games start with it, what it is told, and which fixes lead a game to it. */
public class AgvnBcnLayerTest {
    private static final String MALI = "Mali-G57 MC2";

    private static String config(String mode, String type) {
        return "version=System;bcnEmulation=" + mode + ";bcnEmulationType=" + type + ";bcnEmulationCache=0";
    }

    @Test
    public void onlyAGameSetToItStartsWithIt() {
        assertTrue(AgvnBcnLayer.wanted("auto", "compute2"));
        assertTrue(AgvnBcnLayer.wanted("full", "astc"));
        assertFalse("nothing is unpacked", AgvnBcnLayer.wanted("none", "astc"));
        assertFalse("the wrapper's own way", AgvnBcnLayer.wanted("partial", "compute2"));
        for (String type : Arrays.asList("compute", "software", "", null))
            assertFalse(type, AgvnBcnLayer.wanted("auto", type));
        assertTrue("no game gets it by itself",
                Container.DEFAULT_GRAPHICSDRIVERCONFIG.contains(";bcnEmulation=auto;bcnEmulationType=compute;"));
    }

    @Test
    public void whatItIsTold() throws Exception {
        assertEquals(Arrays.asList("AGVN_BCN"), AgvnBcnLayer.variables("auto", "compute2"));
        assertEquals(Arrays.asList("AGVN_BCN", "AGVN_BCN_ASTC"), AgvnBcnLayer.variables("auto", "astc"));
        List<String> all = AgvnBcnLayer.variables("full", "astc");
        assertEquals(Arrays.asList("AGVN_BCN", "AGVN_BCN_ASTC", "AGVN_BCN_ALL"), all);
        String reads = source("src/main/cpp/agvn/bcn/formats.cpp");
        for (String name : all.subList(1, 3)) assertTrue(name, reads.contains("getenv(\"" + name + "\")"));
    }

    @Test
    public void theGamesLoaderFindsItByItsManifest() throws Exception {
        String library = "/data/app/~~a==/com.agvn.player-b==/lib/arm64/" + AgvnBcnLayer.LIB;
        JsonObject manifest = JsonParser.parseString(AgvnBcnLayer.manifest(library)).getAsJsonObject();
        JsonObject layer = manifest.getAsJsonObject("layer");
        assertEquals("GLOBAL", layer.get("type").getAsString());
        assertEquals(library, layer.get("library_path").getAsString());
        assertEquals("libagvnbcn.so", AgvnBcnLayer.LIB);
        assertTrue(source("src/main/cpp/agvn/bcn/bcn.cmake").contains("add_library(agvnbcn SHARED"));
        assertTrue(source("src/main/cpp/CMakeLists.txt").contains("include(agvn/bcn/bcn.cmake)"));
        assertTrue("the one name the loader asks a library for",
                source("src/main/cpp/agvn/bcn/layer.cpp").contains("vkNegotiateLoaderLayerInterfaceVersion("));
        String on = AgvnBcnLayer.variables("auto", "compute2").get(0);
        assertEquals("1", layer.getAsJsonObject("enable_environment").get(on).getAsString());
        assertTrue("the loader takes no implicit layer without it", layer.has("disable_environment"));
    }

    @Test
    public void theStartKeepsTheOlderOnesOff() throws Exception {
        String start = source("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        int ours = start.indexOf("AgvnBcnLayer.on(this, envVars, rootDir, bcnEmulation, bcnEmulationType)) bcnEmulation"
                + " = \"none\";");
        assertTrue(ours > 0 && ours < start.indexOf("switch (bcnEmulation) {"));
    }

    @Test
    public void onAMaliTheUnpackerFollowsTheDxvk() {
        // DXVK 2.x copies textures with a command only the layer knows; both older unpackers left them unread
        assertEquals("compute2", AgvnBcnLayer.typeFor(config("auto", "compute"), MALI, "2.3.1"));
        assertEquals("compute2", AgvnBcnLayer.typeFor(config("full", "software"), "Immortalis-G925",
                "2.3.1-arm64ec-gplasync"));
        assertNull("it knows them too", AgvnBcnLayer.typeFor(config("auto", "astc"), MALI, "2.3.1"));
        assertNull(AgvnBcnLayer.typeFor(config("auto", "compute2"), MALI, "2.3.1"));
        assertEquals("back with 1.10.3", "compute", AgvnBcnLayer.typeFor(config("auto", "compute2"), MALI, "1.10.3"));
        for (String type : Arrays.asList("compute", "software", "astc"))
            assertNull(type, AgvnBcnLayer.typeFor(config("auto", type), MALI, "1.10.3"));
        assertEquals("DXVK 3 copies as 2.x does", "compute2", AgvnBcnLayer.typeFor(config("auto", "compute"), MALI, AgvnDxvk3.DXVK));
        assertNull(AgvnBcnLayer.typeFor(config("auto", "compute2"), MALI, AgvnDxvk3.DXVK));
        for (String sarek : Arrays.asList(AgvnSarek.VERSION, "Sarek-1.11.0-async"))
            assertEquals(sarek, "compute", AgvnBcnLayer.typeFor(config("auto", "compute2"), MALI, sarek));
        assertNull("nothing is unpacked", AgvnBcnLayer.typeFor(config("none", "compute"), MALI, "2.3.1"));
        assertNull("an Adreno reads them", AgvnBcnLayer.typeFor(config("auto", "compute"), "Adreno (TM) 740", "2.3.1"));
        assertNull(AgvnBcnLayer.typeFor(null, null, "2.3.1"));
    }

    @Test
    public void aGameOnAMaliMayHaveItsTexturesPackedAgain() {
        for (String type : Arrays.asList("compute", "software", "compute2"))
            assertTrue(type, AgvnBcnLayer.helps(config("auto", type), MALI));
        assertFalse("they are already", AgvnBcnLayer.helps(config("auto", "astc"), MALI));
        assertFalse("nothing is unpacked", AgvnBcnLayer.helps(config("none", "compute"), MALI));
        assertFalse("an Adreno reads them", AgvnBcnLayer.helps(config("auto", "compute"), "Adreno (TM) 740"));
        assertFalse(AgvnBcnLayer.helps(null, null));
    }

    @Test
    public void offeredWhereAGameRanOutOfRamOrCouldNotReadATexture() throws Exception {
        AgvnProblemCatalog catalog;
        File json = new File("src/main/assets/" + AgvnProblemCatalog.ASSET);
        try (Reader in = Files.newBufferedReader(json.toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        for (AgvnProblemCatalog.Problem p : catalog.all()) {
            int cpu = p.fixes.indexOf("bcn-cpu"), astc = p.fixes.indexOf(AgvnBcnLayer.FIX);
            if (cpu >= 0) assertEquals(p.id + ": it saves more than bcn-cpu", cpu - 1, astc);
        }
        assertEquals(1, catalog.byId("dxvk-view").fixes.indexOf(AgvnBcnLayer.FIX));
        assertTrue(AgvnRepairFixes.IDS.contains(AgvnBcnLayer.FIX));
    }

    @Test
    public void theSettingsScreensOfferEveryWay() throws Exception {
        assertEquals(Arrays.asList("software", "compute", "compute2", "astc"), AgvnBcnLayer.TYPES);
        String arrays = source("src/main/res/values/arrays.xml"), list = "\"bcn_emulation_type_entries\">";
        arrays = arrays.substring(arrays.indexOf(list) + list.length());
        String[] items = arrays.substring(0, arrays.indexOf("</string-array>")).trim().split("\\s+");
        for (int i = 0; i < items.length; i++) assertEquals("<item>" + AgvnBcnLayer.TYPES.get(i) + "</item>", items[i]);
        assertEquals(AgvnBcnLayer.TYPES.size(), items.length);
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
