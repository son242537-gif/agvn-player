/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The game's own page: what helps a game that runs badly is on it, and all of it is reached on every screen. */
public class AgvnGamePageTest {
    @Test
    public void itHelpsTheGameAsItsCardIsNow() throws Exception {
        String page = read("GameDetailFragment.java");
        assertTrue(page.contains("AgvnRepairDialog.pick(requireActivity(), reloadShortcut(), null);"));
        assertTrue(page.contains("AgvnQualityDialog.show(requireActivity(), reloadShortcut(), null);"));
        assertTrue(page.contains("AgvnLogShare.share(requireActivity(), reloadShortcut());"));
    }

    @Test
    public void theSameButtonsAreReachedInBothDirections() throws Exception {
        String screen = read("ui/library/GameDetailComposeHost.kt");
        for (String direction : new String[]{"Landscape", "Portrait"}) {
            String part = part(screen, "private fun " + direction + "Detail(");
            assertTrue(direction, part.contains("verticalScroll(") && part.contains("DetailActions("));
        }
        String actions = part(screen, "private fun DetailActions(");
        for (String click : new String[]{"onRepair", "onQuality", "onSendLogs", "onConfigure", "onSaves", "onArguments", "onRemove"})
            assertTrue(click, actions.contains("callbacks::" + click));
    }

    @Test
    public void whatOnlyAHelperNeedsStartsClosed() throws Exception {
        String actions = part(read("ui/library/GameDetailComposeHost.kt"), "private fun DetailActions(");
        assertTrue(actions.contains("var advanced by rememberSaveable { mutableStateOf(false) }"));
        String[] around = actions.split("        if \\(advanced\\) \\{\n");
        assertEquals(2, around.length);
        String open = around[1].substring(0, around[1].indexOf("\n        }\n"));
        assertTrue(open.contains("Text(environment") && open.contains("callbacks::onArguments"));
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
