/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** When "Tự động sao lưu" is on, where the app calls it, and what the list says of its copies. */
public class AgvnSaveKeeperCallsTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void itIsOnUntilThePlayerTurnsItOff() {
        assertTrue(AgvnSaveKeeper.on("", null));
        assertFalse("for every game, in Cài đặt", AgvnSaveKeeper.on("", false));
        assertTrue("for this one", AgvnSaveKeeper.on("1", false));
        assertFalse(AgvnSaveKeeper.on("off", true));
        // of an app before: "0" was written with "Lưu game" off, and did not count while every game's was on
        assertFalse(AgvnSaveKeeper.on("0", null));
        assertTrue(AgvnSaveKeeper.on("0", true));
    }

    /** Every start leaves the mark, and every way back to the library looks for it; nothing is copied as a game closes. */
    @Test
    public void whereItIsCalled() throws Exception {
        String src = "src/main/java/com/winlator/cmod/";
        for (String screen : new String[]{"MainActivity.java", "BigPictureActivity.java"})
            assertTrue(screen, read(new File(src + screen)).contains("AgvnSaveKeeper.onResume(this);"));
        assertTrue(read(new File(src + "agvn/AgvnPlayTime.java")).contains("AgvnSaveKeeper.starts(app, id, card);"));
        String start = read(new File(src + "XServerDisplayActivity.java"));
        assertTrue(start.contains("AgvnPlayTime.startedLight(this);") && start.contains("AgvnPlayTime.started(this, shortcut);"));
        assertFalse(start.contains("ackup("));
        assertTrue(read(new File(src + "SettingsFragment.java")).contains("getBoolean(\"game_saves_all_shortcuts\", true)"));
    }

    /** A card that "Thêm game" made names no environment: its game was taken for one that is gone, and never copied. */
    @Test
    public void theGameIsFoundByWhereItsCardLies() throws Exception {
        assertFalse(read(new File("src/main/java/com/winlator/cmod/agvn/AgvnSaveKeeper.java")).contains("containerIdIn"));
        File desktop = folder.newFolder("xuser-2", "Desktop"), card = new File(desktop, "Kana.desktop");
        Files.write(card.toPath(), "[Desktop Entry]\nExec=wine x\n\n[Extra Data]\nuuid=a\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(0, AgvnHtmlGame.containerIdIn(card));
        assertEquals(1, AgvnStartContainer.owner(new File[]{folder.newFolder("xuser-1", "Desktop"), desktop}, card));
        assertTrue("a link on the way", AgvnRelaunch.sameFolder(desktop, new File(folder.getRoot(), "xuser-1/../xuser-2/Desktop")));
        assertFalse(AgvnRelaunch.sameFolder(desktop, new File(folder.getRoot(), "xuser-1/Desktop")));
    }

    @Test
    public void theListSaysWhatEachCopyIs() throws Exception {
        int own = AgvnSaveScreen.label("save"), kinds = 0;
        for (File file : new File("src/main/java/com/winlator/cmod/agvn").listFiles())
            for (Matcher m = Pattern.compile("newZip\\(\\w+, \"([a-z-]+)\"\\)").matcher(read(file)); m.find(); kinds++) {
                assertEquals(m.group(1), m.group(1).equals("save"), AgvnSaveScreen.label(m.group(1)) == own);
                assertEquals(m.group(1), AgvnSaveBackups.kind("Kana_" + m.group(1) + "_20261229-010203.zip"));
            }
        assertTrue(kinds >= 6);
        assertEquals(R.string.agvn_nc_luu_kind_auto, AgvnSaveScreen.label(AgvnSaveBackups.kind("Kana_" + AgvnSaveKeeper.KIND + "_20261229-010203.zip")));
        assertEquals(R.string.agvn_nc_luu_kind_auto, AgvnSaveScreen.label(AgvnSaveBackups.kind("auto-latest.zip")));
    }
}
