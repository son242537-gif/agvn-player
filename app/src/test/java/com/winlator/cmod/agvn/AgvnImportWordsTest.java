/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * What a player reads when a game cannot be added: what to do about it, in the phone's language. Every reason was called
 * "Profile game không hợp lệ" and told in Vietnamese only, in the words of the file's maker.
 */
public class AgvnImportWordsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static void refused(File dir, String variant, int words, String name) {
        try {
            AgvnGameImporter.load(dir, AgvnProfileCatalog.EMPTY, variant);
            fail("added " + dir);
        } catch (AgvnProfileException e) {
            assertEquals(e.getMessage(), words, e.words);
            assertEquals(name, e.name);
        }
    }

    @Test
    public void eachReasonHasItsOwnSentence() throws Exception {
        File empty = tmp.newFolder("Half copied");
        refused(empty, null, R.string.agvn_nc_add_no_exe, "");
        Files.write(new File(empty, AgvnProfile.FILE_NAME).toPath(), "{\"exe\":\"Hero.exe\",\"fpsLimit\":999}".getBytes(StandardCharsets.UTF_8));
        refused(empty, null, R.string.agvn_nc_add_no_exe, ""); // whatever else is wrong in the profile is not why
        refused(empty, "Hero.exe", R.string.agvn_nc_add_exe_gone, "Hero.exe");
        File wine = tmp.newFolder("wine games", "Hoa");
        assertTrue(new File(wine, "Hoa.exe").createNewFile());
        refused(wine, null, R.string.agvn_nc_add_wine_path, "wine games");
        AgvnProfileException other = new AgvnProfileException("Texture pool phải từ 128 đến 4096 MB: 9");
        assertEquals(R.string.agvn_nc_add_bad_profile, other.words);
        assertEquals("the file to delete", AgvnProfile.FILE_NAME, other.name);
    }

    /** "Tên game (name) dài 97 ký tự, tối đa 80": a player who picked an exe by hand can do nothing about that. */
    @Test
    public void anExePickedByHandIsNotRefusedForItsLongName() throws Exception {
        String longName = "The Very Long Story Of A Hero Who Wanted Nothing But A Quiet Life";
        File dir = tmp.newFolder(longName);
        for (String exe : new String[]{"a.exe", longName + ".exe"}) assertTrue(new File(dir, exe).createNewFile());
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir, AgvnProfileCatalog.EMPTY, longName + ".exe");
        assertEquals(longName + ".exe", c.exe);
        assertEquals(80, c.profile.name.length());
    }

    @Test
    public void theExactReasonIsForTheLog() throws Exception {
        String dialog = AgvnGamePlaceTest.read("AgvnImportDialog");
        assertTrue(dialog.contains("e.say(activity)"));
        assertFalse(dialog.contains("getMessage()"));
    }
}
