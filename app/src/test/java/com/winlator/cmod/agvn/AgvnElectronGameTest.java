/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** An Electron game's page for "Chạy nhẹ": its app.asar read in place, and the page its main script opens (26/10/2026). */
public class AgvnElectronGameTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** An app.asar as Electron's asar tool writes it; names in {@code unpacked} go to app.asar.unpacked/. */
    static void asar(File out, Map<String, byte[]> files, String... unpacked) throws IOException {
        JsonObject root = new JsonObject();
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            JsonObject dir = root;
            String[] parts = e.getKey().split("/");
            for (int i = 0; i < parts.length - 1; i++) {
                if (!dir.has("files")) dir.add("files", new JsonObject());
                JsonObject children = dir.getAsJsonObject("files");
                if (!children.has(parts[i])) children.add(parts[i], new JsonObject());
                dir = children.getAsJsonObject(parts[i]);
            }
            if (!dir.has("files")) dir.add("files", new JsonObject());
            JsonObject file = new JsonObject();
            file.addProperty("size", e.getValue().length);
            if (Arrays.asList(unpacked).contains(e.getKey())) {
                file.addProperty("unpacked", true);
                File u = new File(out.getPath() + ".unpacked", e.getKey());
                u.getParentFile().mkdirs();
                Files.write(u.toPath(), e.getValue());
            } else {
                file.addProperty("offset", String.valueOf(data.size()));
                data.write(e.getValue());
            }
            dir.getAsJsonObject("files").add(parts[parts.length - 1], file);
        }
        byte[] json = root.toString().getBytes(StandardCharsets.UTF_8);
        int padded = (json.length + 3) & ~3, payload = 4 + padded, size = 4 + payload;
        ByteArrayOutputStream f = new ByteArrayOutputStream();
        for (int v : new int[]{4, size, payload, json.length}) f.write(new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)});
        f.write(json);
        f.write(new byte[padded - json.length]);
        f.write(data.toByteArray());
        out.getParentFile().mkdirs();
        Files.write(out.toPath(), f.toByteArray());
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] all(InputStream in) throws IOException {
        try (InputStream i = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[3];
            for (int n; (n = i.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private File electronGame(String name) throws IOException {
        File dir = tmp.newFolder(name);
        for (String f : new String[]{"Game.exe", "chrome_100_percent.pak", "v8_context_snapshot.bin"}) new File(dir, f).createNewFile();
        return dir;
    }

    @Test
    public void anAsarIsReadInPlaceIgnoringCase() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("package.json", utf8("{\"name\":\"g\",\"main\":\"main.js\"}"));
        files.put("index.html", utf8("<html><head></head></html>"));
        files.put("res/Hero.png", new byte[]{1, 2, 3, 4, 5, 6, 7});
        files.put("src/settings.js", utf8("window._CCSettings = {};"));
        files.put("big.bin", new byte[]{9, 9});
        File archive = new File(tmp.getRoot(), "app.asar");
        asar(archive, files, "big.bin");
        AgvnAsar a = AgvnAsar.open(archive);
        assertEquals("res/Hero.png", a.find("/RES/./hero.PNG"));
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5, 6, 7}, all(a.open("res/Hero.png")));
        assertEquals("window._CCSettings = {};", a.text("src/settings.js", 1000));
        assertEquals("cut at its limit", "window", a.text("src/settings.js", 6));
        assertArrayEquals("from app.asar.unpacked", new byte[]{9, 9}, all(a.open(a.find("big.bin"))));
        assertNull(a.find("../index.html"));
        assertNull(a.find("res"));
        assertNull(a.text("missing.js", 10));
        assertTrue(AgvnAsar.of(archive) == AgvnAsar.of(archive));
        assertEquals(archive, AgvnAsar.archiveOf(new File(archive, "src/settings.js")));
        assertEquals("src/settings.js", AgvnAsar.pathIn(archive, new File(archive, "src/settings.js")));
    }

    @Test
    public void notAnAsar() throws Exception {
        File f = tmp.newFile("app.asar");
        Files.write(f.toPath(), utf8("this is no asar at all"));
        assertNull(AgvnAsar.of(f));
    }

    /** An archive whose header is {@code json}, followed by {@code data}. */
    private static void rawAsar(File out, String json, byte[] data) throws IOException {
        byte[] header = utf8(json);
        int padded = (header.length + 3) & ~3, payload = 4 + padded, size = 4 + payload;
        ByteArrayOutputStream f = new ByteArrayOutputStream();
        for (int v : new int[]{4, size, payload, header.length}) f.write(new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)});
        f.write(header);
        f.write(new byte[padded - header.length]);
        f.write(data);
        Files.write(out.toPath(), f.toByteArray());
    }

    @Test
    public void aSizeOrPlaceBelowZeroIsNoAsar() throws Exception {
        // a size of -1 made text() ask for an array of -1 bytes, which closed the game (audit of 20/11/2026)
        File good = new File(tmp.getRoot(), "good.asar");
        rawAsar(good, "{\"files\":{\"a.js\":{\"size\":3,\"offset\":\"0\"}}}", utf8("abc"));
        assertEquals("abc", AgvnAsar.of(good).text("a.js", 100));
        File negativeSize = new File(tmp.getRoot(), "size.asar");
        rawAsar(negativeSize, "{\"files\":{\"a.js\":{\"size\":-1,\"offset\":\"0\"}}}", utf8("abc"));
        assertNull(AgvnAsar.of(negativeSize));
        File negativeOffset = new File(tmp.getRoot(), "offset.asar");
        rawAsar(negativeOffset, "{\"files\":{\"dir\":{\"files\":{\"a.js\":{\"size\":3,\"offset\":\"-8\"}}}}}", utf8("abc"));
        assertNull("also in a folder of it", AgvnAsar.of(negativeOffset));
        File notANumber = new File(tmp.getRoot(), "nan.asar");
        rawAsar(notANumber, "{\"files\":{\"a.js\":{\"size\":3,\"offset\":\"x\"}}}", utf8("abc"));
        assertNull(AgvnAsar.of(notANumber));
        // a file said to be longer than the archive is: what is there, and its length says so (Content-Length)
        File cut = new File(tmp.getRoot(), "cut.asar");
        rawAsar(cut, "{\"files\":{\"a.js\":{\"size\":300,\"offset\":\"1\"},\"b.js\":{\"size\":5,\"offset\":\"900\"}}}", utf8("abc"));
        AgvnAsar a = AgvnAsar.of(cut);
        assertEquals(2, a.length("a.js"));
        assertArrayEquals(utf8("bc"), a.bytes("a.js", 100));
        assertEquals(0, a.length("b.js"));
        assertEquals("", a.text("b.js", 100));
        assertNull(a.bytes("missing.js", 100));
    }

    @Test
    public void anUnpackedFilesLengthIsItsOwn() throws Exception {
        // the header's size is what the packer saw; a file patched since is served whole, with its real length
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("index.html", utf8("<html></html>"));
        files.put("big.bin", new byte[]{1, 2});
        File archive = new File(tmp.getRoot(), "patched.asar");
        asar(archive, files, "big.bin");
        Files.write(new File(archive.getPath() + ".unpacked", "big.bin").toPath(), new byte[]{1, 2, 3, 4, 5});
        AgvnAsar a = AgvnAsar.of(archive);
        assertEquals(5, a.length("big.bin"));
        assertEquals(5, a.bytes("big.bin", 100).length);
        assertEquals(13, a.length("index.html"));
        assertEquals("<html></html>", new String(a.bytes("index.html", 100), StandardCharsets.UTF_8));
        assertEquals("cut at its limit", 4, a.bytes("index.html", 4).length);
    }

    @Test
    public void aPageOnTheAppsOwnProtocolWithItsPatchFolder() throws Exception {
        // Electron 44 (31/10/2026): main.cjs registers app:// and opens app://game/main.html; resources/patch/ wins
        File game = electronGame("own-protocol");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("package.json", utf8("{\"main\": \"dist/main.cjs\"}"));
        files.put("dist/main.cjs", utf8("protocol.handle('app', serve);\nwin.loadURL('app://game/main.html');"));
        files.put("main.html", utf8("<html>packed</html>"));
        files.put("js/plugins.js", utf8("packed"));
        asar(new File(game, "resources/app.asar"), files);
        File page = AgvnElectronGame.page(game);
        assertEquals(new File(game, "resources/app.asar/main.html"), page);
        assertEquals("main.html", AgvnElectronMain.pageIn("`${SCHEME}://game/main.html`"));

        File patch = new File(game, "resources/patch/js");
        assertTrue(patch.mkdirs());
        Files.write(new File(patch, "plugins.js").toPath(), utf8("patched"));
        AgvnHtmlAsar served = AgvnHtmlAsar.forPage(page);
        assertEquals(new File(patch, "plugins.js"), served.patched("/JS/plugins.js"));
        assertNull("the archive's own", served.patched("/main.html"));
        assertNull("not above the patch folder", served.patched("/../app.asar"));
    }

    @Test
    public void thePageOfAPackedApp() throws Exception {
        File game = electronGame("packed");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("package.json", utf8("{\"main\": \"./electron/main.js\"}"));
        files.put("electron/main.js", utf8("const w = new BrowserWindow({width: 960});\n"
                + "w.loadURL(isDev ? 'http://localhost:7456' : url.format({pathname: path.join(__dirname, '..', 'web-desktop', "
                + "'index.html'), protocol: 'file:', slashes: true}));"));
        files.put("web-desktop/index.html", utf8("<html></html>"));
        asar(new File(game, "resources/app.asar"), files);
        File page = AgvnElectronGame.page(game);
        assertEquals(new File(game, "resources/app.asar/web-desktop/index.html"), page);
        assertFalse(page.isFile());
        assertTrue(AgvnElectronGame.exists(page));
        assertFalse(AgvnElectronGame.exists(new File(game, "resources/app.asar/nope.html")));
        assertEquals(game, AgvnElectronGame.gameDirOf(page));
        assertEquals(page, AgvnElectronGame.pageOf(game));
        // the page's folder in the archive is the root its URLs start from
        AgvnHtmlAsar served = AgvnHtmlAsar.forPage(page);
        assertEquals("web-desktop/index.html", served.find("/"));
        assertEquals("web-desktop/index.html", served.find("/Index%2Ehtml"));
        assertNull("not above the page's folder", served.find("/../package.json"));
        assertNull(AgvnHtmlAsar.forPage(new File(game, "resources/app.asar/nope.html")));
        assertEquals("one host per game, not per app.asar", AgvnHtmlGame.hostFor(tmp.getRoot(), new File(game, "x.html")),
                AgvnHtmlGame.hostFor(tmp.getRoot(), page));
    }

    @Test
    public void thePageOfAnUnpackedApp() throws Exception {
        File game = electronGame("unpacked");
        File app = new File(game, "resources/app");
        new File(app, "game").mkdirs();
        Files.write(new File(app, "package.json").toPath(), utf8("{\"main\":\"boot.js\"}"));
        Files.write(new File(app, "boot.js").toPath(), utf8("win.loadFile('game/Index.html', {query: {lang: 'vi'}})"));
        Files.write(new File(app, "game/index.html").toPath(), utf8("<html></html>"));
        assertEquals("found ignoring case", new File(app, "game/index.html"), AgvnElectronGame.page(game));
        assertEquals(game, AgvnElectronGame.gameDirOf(new File(app, "game")));
        assertNull("no Electron above it", AgvnElectronGame.gameDirOf(tmp.newFolder("other", "resources", "app")));
    }

    /** "Tự sửa lỗi" had no page for an RPG Maker MV game the player set to Windows: its page is in www/. */
    @Test
    public void thePageOfAnMvOrTyranoGameSetToWindows() throws Exception {
        File mv = tmp.newFolder("mv");
        File page = new File(mv, "www/index.html");
        assertTrue(page.getParentFile().mkdirs());
        Files.write(page.toPath(), utf8("<html></html>"));
        Files.write(new File(mv, "package.json").toPath(), utf8("{\"main\":\"www/index.html\",\"window\":{}}"));
        assertNull("not the folder's own page", AgvnElectronGame.pageOf(mv));
        assertEquals(page, AgvnElectronGame.pageOf(mv, GameExeResolver.Engine.RPGMAKER_MV));
        assertNull("a Unity game's manual is no page of it", AgvnElectronGame.pageOf(mv, GameExeResolver.Engine.UNITY));
        assertNull(AgvnElectronGame.pageOf(null, GameExeResolver.Engine.RPGMAKER_MV));

        File tyrano = tmp.newFolder("tyrano");
        File index = new File(tyrano, "index.html");
        Files.write(index.toPath(), utf8("<html></html>"));
        assertNull("no TyranoScript beside it", AgvnElectronGame.pageOf(tyrano, GameExeResolver.Engine.TYRANO));
        assertTrue(new File(tyrano, "tyrano").mkdir());
        assertEquals(index, AgvnElectronGame.pageOf(tyrano, GameExeResolver.Engine.TYRANO));
    }

    @Test
    public void noPageForAWebAppOrAnotherGame() throws Exception {
        File game = electronGame("web");
        File app = new File(game, "resources/app");
        app.mkdirs();
        Files.write(new File(app, "package.json").toPath(), utf8("{\"main\":\"main.js\"}"));
        Files.write(new File(app, "main.js").toPath(), utf8("win.loadURL('https://example.com/play')"));
        assertNull(AgvnElectronGame.page(game));
        assertNull(AgvnElectronGame.page(tmp.newFolder("unity")));
    }

    @Test
    public void thePagesAMainScriptOpens() {
        assertEquals("index.html", AgvnElectronMain.pageIn("`file://${__dirname}/index.html`"));
        assertEquals("index.html", AgvnElectronMain.pageIn("'file://' + __dirname + '/index.html'"));
        assertEquals("www/index.html", AgvnElectronMain.pageIn("path.join(__dirname, 'www', 'index.html')"));
        assertEquals("../build/index.html", AgvnElectronMain.pageIn("`file://${path.join(__dirname, '../build/index.html')}`"));
        assertEquals("index.html", AgvnElectronMain.pageIn("\"index.html?debug=1\""));
        assertNull(AgvnElectronMain.pageIn("process.env.START_URL"));
        assertNull(AgvnElectronMain.pageIn("'https://example.com/index.html'"));
        assertEquals(Arrays.asList("build/index.html", "electron/index.html", "index.html"),
                AgvnElectronMain.pages("electron/main.js", "w.loadURL(`file://${path.join(__dirname, '../build/index.html')}`)"));
        assertEquals(Arrays.asList("page.html", "index.html"), AgvnElectronMain.pages("main.js", "a.loadFile(\"page.html\")"));
        assertEquals("index.js", AgvnElectronMain.mainOf("{\"name\": \"g\"}"));
        assertNull(AgvnElectronMain.normalize("../x.html"));
    }
}
