/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/** What an Electron game's main script reads when it runs in the page: the game's folder, its app.asar as a folder in it. */
public class AgvnElectronFilesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(InputStream in) throws IOException {
        assertNotNull(in);
        try (InputStream i = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (int b; (b = i.read()) >= 0; ) out.write(b);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private File game(String name) throws IOException {
        File dir = tmp.newFolder(name);
        assertTrue(new File(dir, "resources").mkdir());
        Files.write(new File(dir, "resources/data.txt").toPath(), utf8("beside"));
        return dir;
    }

    @Test
    public void aPackedAppIsAFolder() throws Exception {
        File game = game("packed");
        Files.write(new File(tmp.getRoot(), "secret.txt").toPath(), utf8("not the game's"));
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("package.json", utf8("{\"main\":\"electron/main\"}"));
        files.put("electron/main.js", utf8("ipcMain.handle('save-game', f)"));
        files.put("electron/lib/a.js", utf8("a"));
        AgvnElectronGameTest.asar(new File(game, "resources/app.asar"), files);
        AgvnElectronFiles pc = new AgvnElectronFiles(game);

        File main = AgvnElectronGame.main(game);
        assertEquals("a main named without its ending", new File(game, "resources/app.asar/electron/main.js"), main);
        assertEquals("/__agvn/pc/resources/app.asar/electron/main.js", pc.path(main));
        assertEquals("ipcMain.handle('save-game', f)", AgvnElectronGame.mainScript(game));
        assertEquals("ipcMain.handle('save-game', f)", text(pc.open(pc.path(main))));
        assertEquals("beside", text(pc.open("/__agvn/pc/Resources/DATA.txt")));
        assertNull(pc.open("/__agvn/pc/resources/app.asar/electron"));
        assertNull(pc.open("/__agvn/pc/resources/app.asar/nope.js"));

        assertTrue(pc.json("stat", "/__agvn/pc/resources/app.asar/electron/main.js").contains("30"));
        assertNotNull("the archive is a folder", pc.json("list", "/__agvn/pc/resources/app.asar"));
        String list = pc.json("list", "/__agvn/pc/resources/app.asar/electron");
        assertTrue(list, list.contains("main.js") && list.contains("lib"));
        assertNull(pc.json("list", "/__agvn/pc/resources/app.asar/electron/main.js"));
        assertNull(pc.json("stat", "/__agvn/pc/resources/app.asar/nope"));
        assertTrue(pc.json("list", "/__agvn/pc").contains("resources"));

        for (String out : new String[]{"/__agvn/pc/../secret.txt", "/__agvn/pc/%2e%2e/secret.txt", "/__agvn/pc/..%5Csecret.txt",
                "/__agvn/pc/resources/app.asar/../../../secret.txt"}) {
            assertNull(out, pc.open(out));
            assertNull(out, pc.json("stat", out));
        }
    }

    @Test
    public void anUnpackedApp() throws Exception {
        File game = game("folder");
        File app = new File(game, "resources/app");
        assertTrue(new File(app, "out").mkdirs());
        assertNull("no app yet", AgvnElectronGame.main(game));
        assertNull(AgvnElectronGame.mainScript(game));
        Files.write(new File(app, "package.json").toPath(), utf8("{\"main\":\"out\"}"));
        assertNull(AgvnElectronGame.main(game));
        Files.write(new File(app, "out/index.js").toPath(), utf8("x"));
        assertEquals(new File(app, "out/index.js"), AgvnElectronGame.main(game));
        assertEquals("x", text(new AgvnElectronFiles(game).open("/__agvn/pc/resources/app/out/index.js")));
    }

    @Test
    public void onlyItsOwnAddresses() {
        assertTrue(AgvnElectronFiles.handles("/__agvn/pc/a.js"));
        assertTrue(AgvnElectronFiles.handles("/__agvn/fs/stat/__agvn/pc/a.js"));
        assertTrue(AgvnElectronFiles.handles("/__agvn/fs/list/__agvn/pc"));
        assertFalse(AgvnElectronFiles.handles("/__agvn/pc2/a.js"));
        assertFalse(AgvnElectronFiles.handles("/__agvn/fs/list/data"));
        assertFalse(AgvnElectronFiles.handles("/index.html"));
        assertFalse(AgvnElectronFiles.handles(null));
    }

    @Test
    public void onlyAMainScriptThatServesItsPageIsAPartToTurnOn() {
        assertTrue(AgvnElectronMain.serves("ipcMain.handle('save', f)"));
        assertTrue(AgvnElectronMain.serves("webPreferences:{preload:p.join(__dirname,'preload.js')}"));
        assertFalse(AgvnElectronMain.serves("new BrowserWindow({width: 1}).loadFile('index.html')"));
        assertFalse(AgvnElectronMain.serves(null));
        assertTrue(AgvnElectronMain.hears("ipcMain.handle(\"save\", f)", "save"));
        assertFalse(AgvnElectronMain.hears("ipcMain.handle('save-all', f)", "save"));
    }
}
