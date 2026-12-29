/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The menu of a game in the library: every action is in it once, and is reached on every screen with its whole label. */
public class AgvnGameMenuTest {
    private static final String SCREEN = "ui/library/BitmapComposeCompat.kt";

    @Test
    public void everyActionIsInTheMenuOnce() throws Exception {
        String menu = part(read(SCREEN), "internal fun LibraryItemMenuCompat(") + part(read(SCREEN), "private fun libraryMenuGroups(");
        Matcher action = Pattern.compile("const val (ACTION_\\w+)").matcher(read("ui/library/LibraryComposeHost.kt"));
        int actions = 0;
        while (action.find()) {
            // "Yêu thích" and "Bỏ yêu thích" are one action
            int times = action.group(1).equals("ACTION_FAVORITE") ? 2 : 1;
            assertEquals(action.group(1), times + 1, menu.split("LibraryComposeHost\\." + action.group(1) + "\\b", -1).length);
            actions++;
        }
        assertTrue(String.valueOf(actions), actions >= 16);
    }

    @Test
    public void aSmallScreenReachesTheLastOneAndNoLabelIsCut() throws Exception {
        assertTrue(part(read(SCREEN), "internal fun LibraryItemMenuCompat(").contains(".verticalScroll(rememberScrollState())"));
        assertFalse(part(read(SCREEN), "private fun LibraryActionTileCompat(").contains("maxLines"));
    }

    /** From {@code start} to the end of its function. */
    private static String part(String source, String start) {
        int from = source.indexOf(start);
        assertTrue(start, from > 0);
        return source.substring(from, source.indexOf("\n}\n", from) + 3);
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
