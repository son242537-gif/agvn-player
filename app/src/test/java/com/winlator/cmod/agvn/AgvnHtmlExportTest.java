/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/** What a game exported for the web expects of its web server ({@link AgvnHtmlGzip}, {@link AgvnHtmlThreads}). */
public class AgvnHtmlExportTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] gzip(byte[] bytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(bytes);
        }
        return out.toByteArray();
    }

    private static File write(File root, String path, byte[] bytes) throws IOException {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), bytes);
        return f;
    }

    @Test
    public void onlyUnitysOwnGzAndAMissingFilesAreUnpacked() throws Exception {
        File root = tmp.newFolder();
        byte[] packed = gzip("data".getBytes(StandardCharsets.UTF_8));
        write(root, "Build/Game.loader.js", new byte[]{1});
        File data = write(root, "Build/Game.data.gz", packed), own = write(root, "data/a.json.gz", packed);
        File old = write(root, "Build/Old.data.unityweb", packed), script = new File(root, "Build/Game.loader.js");
        write(root, "data/b.json.gz", new byte[]{1, 2, 3});
        write(root, "data/c.json.gz", new byte[0]);
        assertNotNull(AgvnHtmlGzip.serve(root, "/Build/Game.data.gz", data));
        assertNull("the game unpacks it", AgvnHtmlGzip.serve(root, "/data/a.json.gz", own));
        assertNull(AgvnHtmlGzip.serve(root, "/Build/Old.data.unityweb", old));
        assertNull(AgvnHtmlGzip.serve(root, "/Build/Game.loader.js", script));
        assertNotNull("there only as .gz", AgvnHtmlGzip.serve(root, "/DATA/a.json", null));
        assertNull("not packed", AgvnHtmlGzip.serve(root, "/data/b.json", null));
        assertNull(AgvnHtmlGzip.serve(root, "/data/c.json", null));
        assertNull(AgvnHtmlGzip.serve(root, "/data/none.json", null));
        assertNull(AgvnHtmlGzip.serve(root, null, null));
    }

    @Test
    public void whatIsInItIsReadAsAStreamOfNoKnownLength() throws Exception {
        byte[] bytes = new byte[300000];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) (i * 31 >> 3);
        try (InputStream in = AgvnHtmlGzip.unpacked(new ByteArrayInputStream(gzip(bytes)))) {
            assertEquals("1 would be taken for its length", 0, in.available());
            assertEquals("a part asked for: WebView skips to it", 1000, in.skip(1000));
            byte[] rest = new byte[bytes.length - 1000];
            new java.io.DataInputStream(in).readFully(rest);
            assertArrayEquals(java.util.Arrays.copyOfRange(bytes, 1000, bytes.length), rest);
            assertEquals(-1, in.read());
        }
    }

    @Test
    public void aPackedGamesTooAndItsPageIsReadForThreads() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("web/index.html", "<script>const GODOT_THREADS_ENABLED = true;</script>".getBytes(StandardCharsets.UTF_8));
        files.put("web/Build/Game.loader.js", new byte[]{1});
        files.put("web/Build/Game.data.gz", gzip(new byte[]{1}));
        files.put("web/a.json.gz", gzip(new byte[]{1}));
        File archive = new File(tmp.newFolder(), "resources/app.asar"), page = new File(archive, "web/index.html");
        AgvnElectronGameTest.asar(archive, files);
        AgvnHtmlAsar game = AgvnHtmlAsar.forPage(page);
        List<String> missing = new ArrayList<>();
        for (String path : new String[]{"/a.json", "/a.json.gz", "/Build/Game.data.gz", "/none.json"})
            assertNotNull(game.serve(path, "index.html", null, null, missing::add, false));
        assertEquals(Collections.singletonList("/none.json (không có trong app.asar)"), missing);
        assertTrue(new AgvnHtmlThreads(page, game).needed());
    }

    @Test
    public void onlyAPageThatAsksForThreadsGetsThem() throws Exception {
        assertTrue(AgvnHtmlThreads.needed("const GODOT_THREADS_ENABLED = true;"));
        assertTrue("Godot 4.0 to 4.2", AgvnHtmlThreads.needed("const missing = Engine.getMissingFeatures();"));
        assertFalse("4.3 or later", AgvnHtmlThreads.needed("const GODOT_THREADS_ENABLED = false; const missing = Engine.getMissingFeatures({\n"
                + "threads: GODOT_THREADS_ENABLED, });"));
        assertTrue(AgvnHtmlThreads.needed("<script src=\"coi-serviceworker.min.js\"></script>"));
        assertFalse(AgvnHtmlThreads.needed("<script src=\"js/rpg_core.js\"></script>"));
        File root = tmp.newFolder();
        assertFalse(new AgvnHtmlThreads(write(root, "index.html", new byte[0]), null).needed());
        assertFalse(new AgvnHtmlThreads(new File(root, "none.html"), null).needed());
    }
}
