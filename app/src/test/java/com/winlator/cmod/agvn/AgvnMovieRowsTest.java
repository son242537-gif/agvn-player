/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** libagvnmovie.so: how the games' Vulkan loader finds it, and that only an Electra game on Turnip starts with it. */
public class AgvnMovieRowsTest {
    @Test
    public void theGamesLoaderFindsItByItsManifest() throws Exception {
        String library = "/data/app/~~a==/com.agvn.player-b==/lib/arm64/" + AgvnMovieRows.LIB;
        JsonObject layer = JsonParser.parseString(AgvnMovieRows.manifest(library)).getAsJsonObject().getAsJsonObject("layer");
        assertEquals("GLOBAL", layer.get("type").getAsString());
        assertEquals(library, layer.get("library_path").getAsString());
        assertEquals("1", layer.getAsJsonObject("enable_environment").get(AgvnMovieRows.ENV).getAsString());
        assertTrue("the loader takes no implicit layer without it", layer.has("disable_environment"));
        assertTrue(source("cpp/CMakeLists.txt").contains("add_library(agvnmovie SHARED"));
        assertTrue("the one name the loader asks a library for",
                source("cpp/agvn/movie/layer.cpp").contains("vkNegotiateLoaderLayerInterfaceVersion("));
    }

    @Test
    public void onlyAMovieGameStartsWithItAndItsOwnVariablesWin() throws Exception {
        String rows = source("java/com/winlator/cmod/agvn/AgvnMovieRows.java");
        assertTrue(rows.indexOf("if (!AgvnElectra.noLock()) return;") < rows.indexOf("env.put(ENV"));
        String start = source("java/com/winlator/cmod/XServerDisplayActivity.java");
        int prepare = start.indexOf("AgvnElectra.prepare("), files = start.indexOf("extractGraphicsDriverFiles();"),
                game = start.indexOf("setupXEnvironment();", files);
        assertTrue("known before the driver is set up, and the game's variables come after", 0 < prepare && prepare < files && files < game);
        assertTrue(start.indexOf("AgvnMovieRows.apply(") > start.indexOf("private void extractGraphicsDriverFiles()"));
        assertEquals("", AgvnMovieRows.takeNote());
    }

    @Test
    public void onlyTheFirstPlaneOfAMovieFrameIsCutIntoRows() throws Exception {
        String copies = source("cpp/agvn/movie/copies.cpp");
        assertTrue(copies.contains("info->format != VK_FORMAT_G8_B8R8_2PLANE_420_UNORM"));
        assertTrue(copies.contains("aspectMask != VK_IMAGE_ASPECT_PLANE_0_BIT"));
        assertTrue(copies.contains("if (!isFrame(to)) return copy(cmd, from, to, layout, count, regions);"));
        assertTrue(copies.contains("if (!isFrame(info->dstImage)) return copy(cmd, info);"));
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/" + path).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
