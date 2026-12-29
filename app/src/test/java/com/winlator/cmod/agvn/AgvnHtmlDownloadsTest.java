/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;

/** Files a page gives to the player and takes from him ({@link AgvnHtmlDownloads}, {@link AgvnHtmlPicks}). */
public class AgvnHtmlDownloadsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aFileStaysInItsFolderUnderAnyName() {
        assertEquals("save.txt", AgvnHtmlDownloads.name("save.txt"));
        assertEquals("Lưu 1 (2).json", AgvnHtmlDownloads.name("Lưu 1 (2).json"));
        assertEquals("_.._x.txt", AgvnHtmlDownloads.name("../../x.txt"));
        assertEquals("C_x.txt", AgvnHtmlDownloads.name("C:\\x.txt"));
        assertEquals("nomedia", AgvnHtmlDownloads.name(".nomedia"));
        for (String none : new String[]{null, "", " ", "..", ". ."}) assertEquals("save", AgvnHtmlDownloads.name(none));
        String longest = AgvnHtmlDownloads.name("a".repeat(300) + ".rpgsave");
        assertEquals(80, longest.length());
        assertTrue(longest.endsWith("a.rpgsave"));
        assertEquals(80, AgvnHtmlDownloads.name("x." + "a".repeat(300)).length());
    }

    @Test
    public void nothingIsWrittenOver() throws Exception {
        File dir = new File(tmp.newFolder(), AgvnHtmlDownloads.FOLDER);
        assertEquals("save.txt", AgvnHtmlDownloads.write(dir, "save.txt", new byte[]{1}).getName());
        assertEquals("save (2).txt", AgvnHtmlDownloads.write(dir, "save.txt", new byte[]{2}).getName());
        assertEquals("save (3).txt", AgvnHtmlDownloads.write(dir, "save.txt", new byte[]{3}).getName());
        assertEquals("save", AgvnHtmlDownloads.write(dir, "", new byte[0]).getName());
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(new File(dir, "save.txt").toPath()));
        assertArrayEquals(new byte[]{3}, Files.readAllBytes(new File(dir, "save (3).txt").toPath()));
    }

    @Test
    public void thePickerShowsEveryFileUnlessThePageWantsPictures() {
        assertArrayEquals(new String[]{"image/*"}, AgvnHtmlPicks.types(new String[]{"image/*"}));
        assertArrayEquals(new String[]{"image/png", "image/jpeg"}, AgvnHtmlPicks.types(new String[]{"image/png, image/jpeg"}));
        for (String[] any : new String[][]{null, {}, {""}, {".rpgsave"}, {"image/png", ".txt"}, {"application/json"}, {"text/plain"}})
            assertEquals(0, AgvnHtmlPicks.types(any).length);
    }
}
