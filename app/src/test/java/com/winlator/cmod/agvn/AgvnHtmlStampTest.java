/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.InflaterInputStream;

/** The file list DKTools asks for where there is no NW.js: "Localization file does not exist" (RPG Maker MV, 11/12/2026). */
public class AgvnHtmlStampTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String LIST = "/data/Stamp.json", FILE = "{\"__stats__\":{\"type\":\"file\"}}", FOLDER = "\"__stats__\":{\"type\":\"directory\"}";

    private final List<String> missing = new ArrayList<>();
    private File root;

    @Before
    public void game() throws IOException {
        root = tmp.newFolder();
        for (String f : new String[]{"index.html", "locales/vi/main.json", "img/pictures/vi/Ảnh 1.rpgmvp", "img/v1.2/c.png",
                "img/readme", "save/file1.rpgsave", "node_modules/x/index.js"}) write(f);
    }

    private void write(String path) throws IOException {
        File f = new File(root, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[]{1});
    }

    private List<String> onDisk() throws IOException {
        try (Stream<java.nio.file.Path> all = Files.walk(root.toPath())) {
            return all.map(java.nio.file.Path::toString).sorted().collect(Collectors.toList());
        }
    }

    /** The list for the sample game with {@code engine} in js/: what the folder holds but its saves and Node's modules. */
    private static String json(String engine) {
        return "{\"img\":{" + FOLDER + ",\"pictures\":{" + FOLDER + ",\"vi\":{" + FOLDER + ",\"Ảnh 1.rpgmvp\":" + FILE + "}},\"readme\":" + FILE
                + ",\"v1.2\":{" + FOLDER + ",\"c.png\":" + FILE + "}},\"index.html\":" + FILE + ",\"js\":{" + FOLDER + ",\"plugins\":{" + FOLDER
                + ",\"DKTools.js\":" + FILE + "},\"" + engine + "\":" + FILE + "},\"locales\":{" + FOLDER + ",\"vi\":{" + FOLDER + ",\"main.json\":"
                + FILE + "}}}";
    }

    @Test
    public void aGameWithoutItsListGetsOneOfWhatItsFolderHolds() throws IOException {
        write("js/plugins/DKTools.js");
        write("js/rpg_core.js");
        List<String> before = onDisk();
        assertEquals(AgvnHtmlStamp.lzBase64(json("rpg_core.js")), new String(AgvnHtmlStamp.bytesFor(root, LIST), StandardCharsets.US_ASCII));
        AgvnHtmlFiles.serve(root, "index.html", LIST, null, null, missing::add);
        assertTrue("no file the game lacks: " + missing, missing.isEmpty());
        assertEquals("nothing is written", before, onDisk());
    }

    @Test
    public void anMzGameGetsItAsPakoPacksIt() throws IOException {
        write("js/plugins/DKTools.js");
        write("js/rmmz_core.js");
        String text = new String(AgvnHtmlStamp.bytesFor(root, LIST), StandardCharsets.UTF_8); // what the page reads
        InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(text.getBytes(StandardCharsets.ISO_8859_1)));
        StringBuilder out = new StringBuilder();
        try (InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            for (int c; (c = r.read()) >= 0; ) out.append((char) c);
        }
        assertEquals(json("rmmz_core.js"), out.toString());
    }

    @Test
    public void anyOtherFileIsMissingAsBefore() throws IOException {
        AgvnHtmlFiles.serve(root, "index.html", LIST, null, null, missing::add);
        assertEquals("no DKTools: nothing asks for it as this list", 1, missing.size());
        write("js/plugins/DKTools.js");
        for (String other : new String[]{null, "", "/", "/Stamp.json", "/data/Items.json", "/data/Stamp.json/x"})
            assertNull(other, AgvnHtmlStamp.bytesFor(root, other));
    }

    /** What the lz-string of RPG Maker MV 1.6 (js/libs/lz-string.js) gives for the same texts. */
    @Test
    public void packedAsTheEnginesOwnLibraryDoesIt() throws Exception {
        String[][] known = {{"a", "IZA="}, {"aaaa", "IY5AAA=="}, {"aab", "IbBGQA=="}, {"abcabcabcabc", "IYIwxqHpQAA="},
                {"{\"img\":{" + FOLDER + "}}", "N4Iglgtg5iBcoH0EGcAuBDVyl1KgngA4CmcIAJmAE7EDGqA9lfiAL7tA"},
                {"Trò chơi \"ゲーム\" ảnh ảnh ảnh", "CoJwTwBAxgFohYAEsICJBNDIH4ZAHDMihivAHYx6HExAAA=="}, {"\u00ff\u0100\u00ff\u0100", "P+AEBUAA"}};
        for (String[] k : known) assertEquals(k[0], k[1], AgvnHtmlStamp.lzBase64(k[0]));
        StringBuilder names = new StringBuilder(); // 20 000 of them, as long as the list of a large game
        for (int i = 0; i < 20000; i++)
            names.append("img/pictures/").append(i * 7919 % 10007).append(i % 3 != 0 ? ".png" : "ảnh").append(i % 7 != 0 ? "," : "漢字");
        byte[] packed = AgvnHtmlStamp.lzBase64(names.toString()).getBytes(StandardCharsets.US_ASCII);
        assertEquals(79512, packed.length);
        assertEquals("84aadc4a3434b38c6213cdd49d0d78436b7e184b9af7f1abc3de6f6a0ce96ce0",
                String.format("%064x", new BigInteger(1, MessageDigest.getInstance("SHA-256").digest(packed))));
    }
}
