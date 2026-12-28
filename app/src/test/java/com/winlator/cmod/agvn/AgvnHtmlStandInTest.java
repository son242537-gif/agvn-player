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

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** An empty picture in place of a missing or broken RPG Maker MV/MZ encrypted one (Yarisutemesubuta, 10/10/2026). */
public class AgvnHtmlStandInTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String KEY = "d41d8cd98f00b204e9800998ecf8427e";

    private File game(String systemJson) throws IOException {
        File root = tmp.newFolder();
        File data = new File(root, "data");
        assertTrue(data.mkdirs());
        if (systemJson != null) {
            Files.write(new File(data, "System.json").toPath(), systemJson.getBytes(StandardCharsets.UTF_8));
        }
        assertTrue(new File(root, "img/pictures").mkdirs());
        return root;
    }

    private static File file(File root, String path, int size) throws IOException {
        File f = new File(root, path);
        Files.write(f.toPath(), new byte[size]);
        return f;
    }

    @Test
    public void anEmptyOrMissingPictureIsAnEmptyOneTheEngineCanDecrypt() throws IOException {
        File root = game("{\"gameTitle\":\"Yari\",\"hasEncryptedImages\":true,\"encryptionKey\":\"" + KEY + "\"}");
        byte[] png = AgvnHtmlFiles.TRANSPARENT_PNG;
        // the report: an empty file, which stopped the game with "RangeError: Invalid typed array length: 16"
        File empty = file(root, "img/pictures/Ero1.rpgmvp", 0);
        byte[] out = AgvnHtmlStandIn.bytesFor(root, "/img/pictures/Ero1.rpgmvp", empty, png);
        assertNotNull(out);
        assertArrayEquals("MV and MZ check the header byte by byte", AgvnHtmlStandIn.HEADER, Arrays.copyOf(out, 16));
        byte[] body = Arrays.copyOfRange(out, 16, out.length); // as Decrypter.decryptArrayBuffer does
        byte[] key = AgvnHtmlStandIn.key(root);
        for (int i = 0; i < 16; i++) body[i] ^= key[i];
        assertArrayEquals(png, body);
        assertArrayEquals("what the app's own reader makes of it", png, AgvnArt.restorePng(out));
        // missing, or shorter than the header and the 16 bytes the key hides; MZ's .png_ too
        assertNotNull(AgvnHtmlStandIn.bytesFor(root, "/img/pictures/gone.rpgmvp", null, png));
        File short31 = file(root, "img/pictures/a.png_", 31);
        assertNotNull(AgvnHtmlStandIn.bytesFor(root, "/img/pictures/a.png_", short31, png));
        // a whole one is the game's, and other files are not pictures to stand in for
        File whole = file(root, "img/pictures/b.rpgmvp", 32);
        assertNull(AgvnHtmlStandIn.bytesFor(root, "/img/pictures/b.rpgmvp", whole, png));
        assertNull(AgvnHtmlStandIn.bytesFor(root, "/audio/bgm/c.rpgmvo", null, png));
        assertNull(AgvnHtmlStandIn.bytesFor(root, "/img/pictures/d.png", null, png));
    }

    @Test
    public void aPlainFileTheGameLeftIsServedForItsEncryptedName() throws IOException {
        // Cultivator: img/system/Window.png plain, asked for as Window.rpgmvp; shown empty, every text was black
        File root = game("{\"hasEncryptedImages\":true,\"encryptionKey\":\"" + KEY + "\"}");
        assertTrue(new File(root, "img/system").mkdirs());
        byte[] window = "the game's own window skin, colours and all".getBytes(StandardCharsets.UTF_8);
        Files.write(new File(root, "img/system/Window.png").toPath(), window);
        byte[] out = AgvnHtmlStandIn.plainFor(root, "/img/system/Window.rpgmvp", null);
        assertNotNull(out);
        assertArrayEquals(AgvnHtmlStandIn.HEADER, Arrays.copyOf(out, 16));
        byte[] body = Arrays.copyOfRange(out, 16, out.length); // as Decrypter.decryptArrayBuffer does
        byte[] key = AgvnHtmlStandIn.key(root);
        for (int i = 0; i < 16; i++) body[i] ^= key[i];
        assertArrayEquals("the engine reads the plain picture", window, body);
        // MZ's .png_, and a sound (MV .rpgmvo, MZ .ogg_) the same way; a broken encrypted file gives way to it too
        assertNotNull(AgvnHtmlStandIn.plainFor(root, "/img/system/Window.png_", null));
        assertTrue(new File(root, "audio/se").mkdirs());
        Files.write(new File(root, "audio/se/Cursor1.ogg").toPath(), window);
        assertNotNull(AgvnHtmlStandIn.plainFor(root, "/audio/se/Cursor1.rpgmvo", null));
        assertNotNull(AgvnHtmlStandIn.plainFor(root, "/audio/se/Cursor1.ogg_", null));
        File broken = file(root, "img/system/W.rpgmvp", 0);
        assertNotNull(AgvnHtmlStandIn.plainFor(root, "/img/system/Window.rpgmvp", broken));
        // the game's own whole encrypted file, no plain file, a plain name, or no key: nothing in its place
        File whole = file(root, "img/system/Window.rpgmvp", 64);
        assertNull(AgvnHtmlStandIn.plainFor(root, "/img/system/Window.rpgmvp", whole));
        assertNull(AgvnHtmlStandIn.plainFor(root, "/img/system/IconSet.rpgmvp", null));
        assertNull(AgvnHtmlStandIn.plainFor(root, "/img/system/Window.png", null));
        File noKey = game(null);
        assertTrue(new File(noKey, "img/system").mkdirs());
        Files.write(new File(noKey, "img/system/Window.png").toPath(), window);
        assertNull(AgvnHtmlStandIn.plainFor(noKey, "/img/system/Window.rpgmvp", null));
    }

    @Test
    public void withoutTheGamesKeyNothingStandsIn() throws IOException {
        File noSystem = game(null);
        assertNull(AgvnHtmlStandIn.key(noSystem));
        assertNull(AgvnHtmlStandIn.bytesFor(noSystem, "/img/pictures/a.rpgmvp", null, AgvnHtmlFiles.TRANSPARENT_PNG));
        File noKey = game("{\"hasEncryptedImages\":false,\"encryptionKey\":\"\"}");
        assertNull(AgvnHtmlStandIn.key(noKey));
        File key = game("{\"encryptionKey\" : \"" + KEY.toUpperCase() + "\"}");
        assertEquals(16, AgvnHtmlStandIn.key(key).length);
        assertEquals((byte) 0xd4, AgvnHtmlStandIn.key(key)[0]);
    }

    @Test
    public void encryptedPicturesByTheirExtension() {
        assertTrue(AgvnHtmlStandIn.encryptedPicture("/img/pictures/Actor1.rpgmvp"));
        assertTrue(AgvnHtmlStandIn.encryptedPicture("/img/faces/Actor1.PNG_"));
        assertFalse(AgvnHtmlStandIn.encryptedPicture("/img/faces/Actor1.png"));
        assertFalse(AgvnHtmlStandIn.encryptedPicture("/audio/se/Cursor1.rpgmvo"));
        assertFalse(AgvnHtmlStandIn.encryptedPicture(null));
    }

    @Test
    public void anEncryptedSoundTooShortToDecryptIsMissing() throws IOException {
        // RPG Maker MV (0.1.82, 07/11/2026): a .rpgmvo under 16 bytes stopped the game with "Invalid typed array length: 16"
        File root = game("{\"encryptionKey\":\"" + KEY + "\"}");
        assertTrue(new File(root, "audio/se").mkdirs());
        File broken = file(root, "audio/se/Cursor1.rpgmvo", 12);
        File whole = file(root, "audio/se/Decision1.rpgmvo", 4000);
        assertTrue(AgvnHtmlStandIn.shortSound("/audio/se/Cursor1.rpgmvo", broken));
        assertTrue(AgvnHtmlStandIn.shortSound("/audio/se/Cursor1.ogg_", broken));
        assertFalse(AgvnHtmlStandIn.shortSound("/audio/se/Decision1.rpgmvo", whole));
        assertFalse("pictures get the empty picture instead", AgvnHtmlStandIn.shortSound("/img/pictures/a.rpgmvp", broken));
        assertFalse("a missing one is missing anyway", AgvnHtmlStandIn.shortSound("/audio/se/Cursor1.rpgmvo", null));
        assertTrue(AgvnHtmlStandIn.encryptedSound("/audio/bgm/Theme.M4A_"));
        // its plain .ogg beside it still goes first, encrypted with the game's key
        file(root, "audio/se/Cursor1.ogg", 100);
        assertNotNull(AgvnHtmlStandIn.plainFor(root, "/audio/se/Cursor1.rpgmvo", broken));
    }

    @Test
    public void aPlainNameAskedForFindsTheEncryptedFile() throws IOException {
        File root = game("{\"hasEncryptedImages\":true,\"encryptionKey\":\"" + KEY + "\"}");
        assertTrue(new File(root, "img/system").mkdirs());
        byte[] png = new byte[100];
        for (int i = 0; i < png.length; i++) png[i] = (byte) (i * 7);
        byte[] key = AgvnHtmlStandIn.key(root);
        Files.write(new File(root, "img/system/IconSet.rpgmvp").toPath(), AgvnHtmlStandIn.encrypt(png, key));
        assertArrayEquals("as MV decrypts it", png, AgvnHtmlStandIn.decryptedFor(root, "/img/system/IconSet.png"));
        Files.write(new File(root, "img/system/Window.png_").toPath(), AgvnHtmlStandIn.encrypt(png, key)); // MZ
        assertArrayEquals(png, AgvnHtmlStandIn.decryptedFor(root, "/img/system/Window.png"));
        assertNull("no encrypted file either", AgvnHtmlStandIn.decryptedFor(root, "/img/system/Gone.png"));
        assertNull(AgvnHtmlStandIn.decryptedFor(root, "/data/Map001.json"));
        assertNull(AgvnHtmlStandIn.decryptedFor(root, null));
        File plainGame = game("{}"); // no key: nothing to decrypt with
        assertTrue(new File(plainGame, "img/system").mkdirs());
        Files.write(new File(plainGame, "img/system/IconSet.rpgmvp").toPath(), new byte[64]);
        assertNull(AgvnHtmlStandIn.decryptedFor(plainGame, "/img/system/IconSet.png"));
    }

    /** A plugin asks for "pose-1" to show "pose" when there is none (RPG Maker MZ, 26/12/2026): no file the game lacks. */
    @Test
    public void aNameAPluginOnlyTriesIsNotToldAsMissing() throws IOException {
        File root = game("{\"hasEncryptedImages\":true,\"encryptionKey\":\"" + KEY + "\"}");
        List<String> shownEmpty = new ArrayList<>(), missing = new ArrayList<>();
        for (String path : new String[]{"/img/pictures/pose-1.png_", "/img/pictures/pose-1.png", "/img/system/Window.png_"})
            AgvnHtmlFiles.serve(root, "index.html", path, null, shownEmpty::add, missing::add, true);
        assertEquals("only the system picture, whose loss the player sees",
                Collections.singletonList("/img/system/Window.png_ (not-found in img)"), shownEmpty);
        AgvnHtmlFiles.serve(root, "index.html", "/img/pictures/gone.png_", null, shownEmpty::add, missing::add, false);
        assertEquals("the engine's own request is told as before", 2, shownEmpty.size());
        assertEquals(Collections.emptyList(), missing);
    }

    @Test
    public void aPluginsRequestIsKnownByItsHeader() throws IOException {
        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "*/*");
        assertFalse(AgvnHtmlStandIn.tried(headers));
        assertFalse(AgvnHtmlStandIn.tried(null));
        headers.put(AgvnHtmlStandIn.TRIED.toLowerCase(Locale.ROOT), "1");
        assertTrue("in any case", AgvnHtmlStandIn.tried(headers));
        String script = new String(Files.readAllBytes(new File("src/main/assets/agvn/html-pictures.js").toPath()), StandardCharsets.UTF_8);
        assertTrue("the page sends the name the app looks for", script.contains("'" + AgvnHtmlStandIn.TRIED + "'"));
        assertTrue(Arrays.asList(AgvnHtmlNode.SCRIPTS).contains("agvn/html-pictures.js"));
    }
}
