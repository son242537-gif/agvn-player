/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** "Bản này có gì mới": the notes the APK holds of its own version. */
public class AgvnReleaseNotesTest {
    private final Map<String, String> there = new HashMap<>();

    private String read(String language) {
        return AgvnReleaseNotes.read(name -> {
            String text = there.get(name);
            if (text == null) throw new FileNotFoundException(name);
            return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        }, language);
    }

    @Test
    public void theyAreInThePlayersLanguageElseEnglishElseVietnamese() {
        assertEquals("a version without notes", "", read("th"));
        there.put("agvn/notes/vi.txt", "Sửa lỗi\n");
        assertEquals("Sửa lỗi", read("vi"));
        assertEquals("Sửa lỗi", read("th"));
        there.put("agvn/notes/en.txt", "Fixed");
        assertEquals("Sửa lỗi", read("vi"));
        assertEquals("Fixed", read("th"));
        there.put("agvn/notes/th.txt", "แก้แล้ว");
        assertEquals("แก้แล้ว", read("th"));
    }

    /** The build puts this version's own notes in (app/agvn-notes.gradle), when they are written. */
    @Test
    public void theApkHoldsThisVersionsNotes() throws Exception {
        Properties version = new Properties();
        try (java.io.Reader in = Files.newBufferedReader(new File("../gradle.properties").toPath())) {
            version.load(in);
        }
        File written = new File("../docs/agvn/release/ghi-chu-phat-hanh-v" + version.getProperty("AGVN_VERSION_NAME").trim() + ".txt");
        File built = new File("build/generated/agvn/notes/assets/agvn/notes/vi.txt");
        assertEquals(written.isFile(), built.isFile());
        if (written.isFile()) assertArrayEquals(Files.readAllBytes(written.toPath()), Files.readAllBytes(built.toPath()));
        assertTrue(new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnUpdateDialogs.java").toPath()),
                StandardCharsets.UTF_8).contains("AgvnReleaseNotes.show(activity)"));
    }
}
