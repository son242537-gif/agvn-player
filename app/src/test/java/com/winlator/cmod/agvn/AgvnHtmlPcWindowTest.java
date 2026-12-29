/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/** The window of a PC a page was made for ({@link AgvnHtmlPcWindow}); the page in it: tests/browser/window_cases.js. */
public class AgvnHtmlPcWindowTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static File write(File root, String path, String text) throws Exception {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void packageJsonNamesIt() {
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.nwjs("{\"main\": \"index.html\", \"window\": {\"width\": 1280, \"height\": 720}}"));
        assertNull(AgvnHtmlPcWindow.nwjs("{\"main\": \"index.html\"}"));
        assertNull(AgvnHtmlPcWindow.nwjs("{\"window\": {\"width\": 1280}}"));
        assertNull(AgvnHtmlPcWindow.nwjs("{\"window\": {\"width\": 1, \"height\": 1}}"));
        assertNull(AgvnHtmlPcWindow.nwjs("{\"window\": \"x\"}"));
        assertNull(AgvnHtmlPcWindow.nwjs("no json"));
    }

    @Test
    public void theMainScriptOfAnElectronGameNamesIt() {
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.electron("const win = new BrowserWindow({\n  width: 1280, // wide\n"
                + "  height: 720,\n  minWidth: 640, minHeight: 360,\n  webPreferences: { nodeIntegration: true, height: 999 }\n})"));
        assertArrayEquals("minified, after a splash", new int[]{1600, 900}, AgvnHtmlPcWindow.electron(
                "s=new e.BrowserWindow({width:400,height:300,frame:!1}),w=new e.BrowserWindow({show:!1,width:1600,height:900})"));
        assertNull("not written there", AgvnHtmlPcWindow.electron("new BrowserWindow({ width: size.width, height: size.height })"));
        assertNull(AgvnHtmlPcWindow.electron("new BrowserWindow({ width: 1280 * scale, height: 720 * scale })"));
        assertNull(AgvnHtmlPcWindow.electron("new BrowserWindow({ minWidth: 1280, minHeight: 720 })"));
        assertNull(AgvnHtmlPcWindow.electron("new BrowserWindow({ width: 1280"));
        assertNull(AgvnHtmlPcWindow.electron(null));
    }

    @Test
    public void onlyAPageThatSaysNothingOfItsWidth() throws Exception {
        File root = tmp.newFolder();
        write(root, "package.json", "{\"main\": \"index.html\", \"window\": {\"width\": 1280, \"height\": 720}}");
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.of(write(root, "index.html", "<html><head></head></html>"), null));
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.of(write(root, "index.html",
                "<!-- <meta name=viewport content=\"width=1\"> --><meta name=\"viewport\" content=\"user-scalable=no\">"), null));
        assertNull(AgvnHtmlPcWindow.of(write(root, "index.html", "<meta name=\"viewport\" content=\"width=device-width\">"), null));
        assertNull(AgvnHtmlPcWindow.of(new File(root, "none.html"), null));
        assertTrue(AgvnHtmlViewport.sized("<meta content='initial-scale=1' name='viewport'>"));
        assertFalse(AgvnHtmlViewport.sized("<meta name=\"description\" content=\"width=1\">"));
    }

    @Test
    public void inAnElectronGamePackedOrNot() throws Exception {
        String main = "new BrowserWindow({ width: 1280, height: 720 }).loadFile('web/index.html')";
        File game = tmp.newFolder();
        for (String name : new String[]{"Game.exe", "chrome_100_percent.pak", "icudtl.dat", "resources.pak", "v8_context_snapshot.bin"})
            write(game, name, "x");
        write(game, "resources/app/package.json", "{\"main\": \"main.js\"}");
        write(game, "resources/app/main.js", main);
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.of(write(game, "resources/app/web/index.html", "<p>"), null));
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("package.json", "{\"main\": \"main.js\"}".getBytes(StandardCharsets.UTF_8));
        files.put("main.js", main.getBytes(StandardCharsets.UTF_8));
        files.put("web/index.html", "<p>".getBytes(StandardCharsets.UTF_8));
        File packed = tmp.newFolder(), archive = new File(packed, "resources/app.asar");
        for (String name : new String[]{"Game.exe", "chrome_100_percent.pak", "icudtl.dat", "resources.pak", "v8_context_snapshot.bin"})
            write(packed, name, "x");
        AgvnElectronGameTest.asar(archive, files);
        File page = new File(archive, "web/index.html");
        assertArrayEquals(new int[]{1280, 720}, AgvnHtmlPcWindow.of(page, AgvnHtmlAsar.forPage(page)));
    }
}
