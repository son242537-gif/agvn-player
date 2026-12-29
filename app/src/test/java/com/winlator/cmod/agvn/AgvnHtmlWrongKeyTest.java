/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** RPG Maker MV/MZ pictures encrypted with another key than the game's: "Failed to load" (08/10 and 12/10/2026). */
public class AgvnHtmlWrongKeyTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final byte[] PNG = Arrays.copyOf(AgvnHtmlFiles.TRANSPARENT_PNG, 300); // with some more after its end
    private static final byte[] OTHER = "another game key".getBytes(StandardCharsets.UTF_8);

    private final List<String> told = new ArrayList<>();
    private final Consumer<String> list = AgvnLightSession.firstDifferent(12, told::add); // as the session keeps it
    private File root;
    private byte[] key;

    @Before
    public void game() throws IOException {
        root = tmp.newFolder();
        write("data/System.json", "{\"hasEncryptedImages\":true,\"encryptionKey\":\"d41d8cd98f00b204e9800998ecf8427e\"}"
                .getBytes(StandardCharsets.UTF_8));
        key = AgvnHtmlStandIn.key(root);
    }

    private File write(String path, byte[] bytes) throws IOException {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), bytes);
        return f;
    }

    /** What the page gets for a file {@code path} of these {@code bytes}, which stays as it is on the phone. */
    private byte[] served(String path, byte[] bytes) throws IOException {
        File file = write(path, bytes);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = AgvnHtmlWrongKey.open(root, "/" + path, file, list)) {
            assertEquals("WebView asks for the length", bytes.length, in.available());
            for (int b; (b = in.read()) >= 0; ) out.write(b);
        }
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
        return out.toByteArray();
    }

    @Test
    public void aPictureWithAnotherKeyOpensWithTheGamesOwn() throws IOException {
        write("img/system/IconSet.rpgmvp", AgvnHtmlStandIn.encrypt(PNG, key));
        byte[] file = AgvnHtmlStandIn.encrypt(PNG, OTHER), out = served("img/pictures/a b.rpgmvp", file);
        assertArrayEquals("as RPG Maker would have made it", AgvnHtmlStandIn.encrypt(PNG, key), out);
        assertArrayEquals("only the 16 hidden bytes differ", Arrays.copyOfRange(file, 32, file.length), Arrays.copyOfRange(out, 32, out.length));
        assertArrayEquals("MZ", AgvnHtmlStandIn.encrypt(PNG, key), served("img/pictures/c.png_", file));
        served("img/system/Window.png_", file);
        assertEquals(Arrays.asList("/img/pictures (wrong key, repaired)", "/img/system (wrong key, repaired)"), told);
        assertFalse("no bar over the game: nothing is shown empty", AgvnHtmlStandIn.systemPicture(told.get(1)));
        // a Range request: WebView skips to its first byte itself
        try (InputStream in = AgvnHtmlWrongKey.open(root, "/img/pictures/c.png_", new File(root, "img/pictures/c.png_"), null)) {
            for (long left = 40; left > 0; ) left -= in.skip(left);
            assertEquals(file[40] & 0xff, in.read());
        }
        // and by its plain name, which the app decrypts itself
        assertArrayEquals(PNG, AgvnHtmlStandIn.decryptedFor(root, "/img/pictures/a%20b.png"));
    }

    @Test
    public void anyOtherFileGoesOutAsItIs() throws IOException {
        write("img/system/IconSet.rpgmvp", AgvnHtmlStandIn.encrypt(PNG, key));
        byte[] right = AgvnHtmlStandIn.encrypt(PNG, key), wrong = AgvnHtmlStandIn.encrypt(PNG, OTHER);
        assertArrayEquals("the game's key", right, served("img/pictures/a.rpgmvp", right));
        for (String head : new String[]{"RIFF\0\1\0\0WEBPVP8 ", "\u00ff\u00d8\u00ff\u00e0\0\20JFIF", "GIF89a", "no picture at all"}) {
            byte[] inside = Arrays.copyOf(head.getBytes(StandardCharsets.ISO_8859_1), 300);
            for (byte[] with : new byte[][]{key, OTHER}) {
                byte[] file = AgvnHtmlStandIn.encrypt(inside, with);
                assertArrayEquals(head, file, served("img/pictures/b.rpgmvp", file));
            }
        }
        byte[] ownHeader = wrong.clone(); // a game's own encryption
        ownHeader[0] = 'X';
        assertArrayEquals(ownHeader, served("img/pictures/c.rpgmvp", ownHeader));
        byte[] cut = Arrays.copyOf(wrong, 40);
        assertArrayEquals("too short to tell", cut, served("img/pictures/d.rpgmvp", cut));
        assertArrayEquals("not a picture's name", wrong, served("img/pictures/e.bin", wrong));
        assertEquals(Collections.emptyList(), told);
    }

    /** A game may name a false key in System.json, against those who take its pictures out, and set the real one itself. */
    @Test
    public void aGameWhoseKeyOpensNoneOfItsPicturesIsLeftAlone() throws IOException {
        for (int i = 0; i < 30; i++) write("img/system/" + i + ".rpgmvp", AgvnHtmlStandIn.encrypt(PNG, OTHER));
        byte[] file = AgvnHtmlStandIn.encrypt(PNG, OTHER);
        assertArrayEquals(file, served("img/pictures/a.rpgmvp", file));
        assertEquals(Collections.emptyList(), told);
    }

    @Test
    public void aGameWithoutAKeyIsLeftAlone() throws IOException {
        root = tmp.newFolder();
        assertNull(AgvnHtmlStandIn.key(root));
        byte[] file = AgvnHtmlStandIn.encrypt(PNG, OTHER);
        assertArrayEquals(file, served("img/pictures/a.rpgmvp", file));
        assertTrue(told.isEmpty());
    }
}
