/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/** Sounds, WebP and JPEG pictures of RPG Maker whose key is another than the game's ({@link AgvnHtmlTrueHead}). */
public class AgvnHtmlTrueHeadTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** One colour of 16x8, and a tone of 0.1 s, as ffmpeg writes them. */
    private static final byte[] JPEG = file("/9j/4AAQSkZJRgABAgAAAQABAAD//gAPTGF2YzYzLjEuMTAyAP/bAEMACCgoLygvNzc3Nzc3QTxBQ0NDQUFBQUNDQ0hISFVVVUhISENDSEhQUFVVXF9cV1dVV19fZGRkeHhzc4yMkaysz//EAEwAAQEAAAAAAAAAAAAAAAAAAAAGAQEBAAAAAAAAAAAAAAAAAAAGBxABAAAAAAAAAAAAAAAAAAAAABEBAAAAAAAAAAAAAAAAAAAAAP/AABEIAAgAEAMBIgACEQADEQD/2gAMAwEAAhEDEQA/AIsATX9//9k="),
            WEBP = file("UklGRjQAAABXRUJQVlA4ICgAAACQAQCdASoQAAgAB0CWJaACdLoAA5gA/uUK+Cepco/+N48CvJdjoAAA"),
            LOSSLESS = file("UklGRhwAAABXRUJQVlA4TA8AAAAvD8ABAAcQ9Y/+ByKi/wEA"),
            OGG = file("T2dnUwACAAAAAAAAAABULCATAAAAAKqcQNsBE09wdXNIZWFkAQE4AYC7AAAAAABPZ2dTAAAAAAAAAAAAAFQsIBMBAAAA9bQBWQE8T3B1c1RhZ3MMAAAATGF2ZjYzLjEuMTAyAQAAABwAAABlbmNvZGVyPUxhdmM2My4xLjEwMiBsaWJvcHVzT2dnUwAE+BMAAAAAAABULCATAgAAADtr1WQGDRkPDRAQCINtgtAc/epJ/gE/wAinGoLrvzLO+Jy8db42uC+ALztwBrJy/LwIoTN6e2ABYW9teMhjw4AIoTYagWSgNtniuLuZCKFDJNSC4tfCBiFzuIpBXggGRCrCN68FLv85NzjS34A=");
    private static final byte[] OTHER = "another game key".getBytes(StandardCharsets.UTF_8);

    private static byte[] file(String base64) {
        return Base64.getDecoder().decode(base64);
    }

    /** {@code file} with its first 16 bytes made something else. */
    private static byte[] hidden(byte[] file) {
        byte[] out = file.clone();
        for (int i = 0; i < 16; i++) out[i] ^= OTHER[i];
        return out;
    }

    private static byte[] head(byte[] file) {
        return AgvnHtmlTrueHead.of(hidden(file), 0, file.length);
    }

    @Test
    public void theHiddenBytesAreToldFromTheRest() {
        for (byte[] file : new byte[][]{WEBP, LOSSLESS, OGG, AgvnHtmlFiles.TRANSPARENT_PNG})
            assertArrayEquals(Arrays.copyOf(file, 16), head(file));
        // the JPEG's version, 1.02, is nowhere else; no reader minds which 1.x it is
        byte[] jpeg = Arrays.copyOf(JPEG, 16), told = head(JPEG);
        assertEquals(2, jpeg[12]);
        jpeg[12] = 1;
        assertArrayEquals(jpeg, told);
        // one with transparency, or of several pictures: its first chunk is a list of what is in it
        byte[] extended = new byte[30 + WEBP.length - 12];
        System.arraycopy(WEBP, 0, extended, 0, 12);
        extended[4] = (byte) (extended.length - 8);
        System.arraycopy("VP8X\12\0\0\0\20\0\0\0\17\0\0\7\0\0".getBytes(StandardCharsets.ISO_8859_1), 0, extended, 12, 18);
        System.arraycopy(WEBP, 12, extended, 30, WEBP.length - 12);
        assertArrayEquals(Arrays.copyOf(extended, 16), head(extended));
    }

    @Test
    public void aFileThatIsNotSureIsNotGuessedAt() {
        byte[] otherPage = OGG.clone();
        otherPage[30]++; // the checksum of its first page no longer fits
        assertNull(head(otherPage));
        assertNull("cut in its first page", head(Arrays.copyOf(OGG, 60)));
        assertNull("longer than its size says", head(Arrays.copyOf(WEBP, WEBP.length + 40)));
        assertNull(head(Arrays.copyOf(JPEG, 22)));
        byte[] odd = JPEG.clone();
        odd[20] = 0; // no part of a JPEG begins so
        assertNull(head(odd));
        for (int length : new int[]{0, 1, 16, 27, 31, 300, 5000}) {
            assertNull(AgvnHtmlTrueHead.of(new byte[length], 0, length));
            byte[] text = new byte[length];
            Arrays.fill(text, (byte) 0xff);
            assertNull(AgvnHtmlTrueHead.of(text, 0, length));
        }
        byte[] m4a = Arrays.copyOf("\0\0\0\34ftypM4A \0\0\0\0M4A isom".getBytes(StandardCharsets.ISO_8859_1), 300);
        assertNull(head(m4a));
    }

    private File root;
    private final List<String> told = new ArrayList<>();

    private byte[] served(String path, byte[] bytes) throws Exception {
        File file = write(path, bytes);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = AgvnHtmlWrongKey.open(root, "/" + path, file, told::add)) {
            assertEquals("WebView asks for the length", bytes.length, in.available());
            for (int b; (b = in.read()) >= 0; ) out.write(b);
        }
        return out.toByteArray();
    }

    private File write(String path, byte[] bytes) throws Exception {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), bytes);
        return f;
    }

    @Test
    public void aSoundWithAnotherKeyPlaysWhereTheGamesKeyIsTheRealOneForItsSounds() throws Exception {
        root = tmp.newFolder();
        write("data/System.json", "{\"encryptionKey\":\"d41d8cd98f00b204e9800998ecf8427e\"}".getBytes(StandardCharsets.UTF_8));
        byte[] key = AgvnHtmlStandIn.key(root), right = AgvnHtmlStandIn.encrypt(OGG, key), wrong = AgvnHtmlStandIn.encrypt(OGG, OTHER);
        write("img/system/Window.rpgmvp", AgvnHtmlStandIn.encrypt(AgvnHtmlFiles.TRANSPARENT_PNG, key));
        assertArrayEquals("no sound the game's key opens: a plugin may have theirs", wrong, served("audio/bgm/a.rpgmvo", wrong));
        assertEquals(Collections.emptyList(), told);
        root = tmp.newFolder();
        write("data/System.json", "{\"encryptionKey\":\"d41d8cd98f00b204e9800998ecf8427e\"}".getBytes(StandardCharsets.UTF_8));
        write("audio/se/Cursor.rpgmvo", right);
        assertArrayEquals(right, served("audio/bgm/a.rpgmvo", wrong));
        assertArrayEquals("MZ", right, served("audio/bgm/b.ogg_", wrong));
        assertArrayEquals(right, served("audio/bgm/c.ogg_", right));
        assertEquals(Arrays.asList("/audio/bgm (wrong key, repaired)", "/audio/bgm (wrong key, repaired)"), told);
        assertArrayEquals("by its plain name", OGG, AgvnHtmlStandIn.decryptedFor(root, "/audio/bgm/a.ogg"));
        org.junit.Assert.assertTrue(AgvnHtmlWrongKey.known(OGG));
    }

    @Test
    public void aWebpAndAJpegWithAnotherKeyOpenToo() throws Exception {
        root = tmp.newFolder();
        write("data/System.json", "{\"encryptionKey\":\"d41d8cd98f00b204e9800998ecf8427e\"}".getBytes(StandardCharsets.UTF_8));
        byte[] key = AgvnHtmlStandIn.key(root);
        write("img/system/Window.png_", AgvnHtmlStandIn.encrypt(WEBP, key));
        assertArrayEquals(AgvnHtmlStandIn.encrypt(WEBP, key), served("img/pictures/a.png_", AgvnHtmlStandIn.encrypt(WEBP, OTHER)));
        byte[] jpeg = JPEG.clone();
        jpeg[12] = 1;
        assertArrayEquals(AgvnHtmlStandIn.encrypt(jpeg, key), served("img/pictures/b.rpgmvp", AgvnHtmlStandIn.encrypt(JPEG, OTHER)));
        assertEquals(2, told.size());
    }
}
