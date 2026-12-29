/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AgvnFixHelpTest {
    /** Their own words say it all, and they change no game. */
    private static final List<String> PLAIN = Arrays.asList("send-logs", "power-save-settings", "app-settings",
            AgvnStartHang.FIX);
    private static final Pattern LABEL = Pattern.compile("<string name=\"(agvn_(?:nc_)?fix_\\w+)\">(.*?)</string>");
    /** The button of "present-sync" goes by the switch in "Cấu hình". */
    private static final Pattern SYNC = Pattern.compile("<string name=\"(agvn_ui_container_sync_frame)\">(.*?)</string>");
    private static final Pattern QUOTED = Pattern.compile("[\"“]([^\"“”]+)[\"”]");
    /** Words of the app's parts a player does not know; DXVK, Gmem... stay as a mark in brackets for the maintainer. */
    private static final Pattern JARGON = Pattern.compile(
            "LRZ|UBWC|BCn|shader|texture|Esync|renderer|Turnip|Input System|sysmem|dựng hình|raw input|GLES");

    @Test
    public void everyFixOfTheListIsExplained() throws IOException {
        AgvnDoctorTest.load();
        Set<String> ids = new HashSet<>();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) ids.addAll(p.fixes);
        assertTrue(ids.size() > 40);
        for (String id : ids) {
            if (PLAIN.contains(id)) assertEquals(id, 0, AgvnFixHelp.text(id));
            else assertNotEquals("no explanation: " + id, 0, AgvnFixHelp.text(id));
        }
    }

    @Test
    public void aButtonSaysItInPlainWords() throws IOException {
        int labels = 0;
        for (String file : new String[]{"agvn_strings", "agvn_repair_strings", "agvn_ui_nc_sualoi_strings"}) {
            Matcher m = LABEL.matcher(new String(Files.readAllBytes(
                    new File("src/main/res/values/" + file + ".xml").toPath()), StandardCharsets.UTF_8));
            for (; m.find(); labels++) assertFalse(m.group(1) + ": " + m.group(2), JARGON.matcher(m.group(2)).find());
        }
        assertTrue(labels > 50);
    }

    /** What a box quotes of its buttons reads as they do, in every language: a player looks for that name below it. */
    @Test
    public void theBoxNamesItsButtonsAsTheyRead() throws IOException {
        String[][] languages = {{"", "values"}, {"-en", "values-en"}, {"-in", "values-in"}, {"-th", "values-th"},
                {"-tl", "values-tl"}, {"-zh", "values-zh-rCN"}};
        for (String[] language : languages) {
            List<String> labels = new ArrayList<>();
            for (String file : new String[]{"agvn_strings", "agvn_repair_strings", "agvn_ui_nc_sualoi_strings"})
                labels(labels, LABEL, language[1], file);
            labels(labels, SYNC, language[1], "agvn_ui_container_strings");
            AgvnProblemCatalog catalog;
            try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath())) {
                catalog = AgvnProblemCatalog.parse(in);
            }
            if (!language[0].isEmpty()) try (Reader in = Files.newBufferedReader(
                    new File("src/main/assets/agvn/game-problems" + language[0] + ".json").toPath())) {
                catalog.localize(in);
            }
            for (String id : Arrays.asList("swapchain-frozen", "report-artifacts", "parts-changed", "dotnet-crash")) {
                int quoted = 0;
                for (Matcher m = QUOTED.matcher(catalog.byId(id).cause); m.find(); ) {
                    if (m.group(1).length() == 1) continue; // the letters "ắ" and "ệ"
                    quoted++;
                    assertTrue(language[1] + " " + id + ": no button " + m.group(1),
                            labels.stream().anyMatch(label -> label.startsWith(m.group(1))));
                }
                assertEquals(language[1] + " " + id, id.equals("swapchain-frozen") ? 2 : 1, quoted);
            }
        }
    }

    private static void labels(List<String> all, Pattern label, String values, String file) throws IOException {
        Matcher m = label.matcher(new String(Files.readAllBytes(
                new File("src/main/res/" + values + "/" + file + ".xml").toPath()), StandardCharsets.UTF_8));
        while (m.find()) all.add(m.group(2).replace("\\", ""));
    }
}
