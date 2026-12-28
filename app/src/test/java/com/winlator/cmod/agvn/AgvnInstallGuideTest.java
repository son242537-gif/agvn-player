/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The guide for installing the app, read before the app is there: it says what the app and the phone show today. */
public class AgvnInstallGuideTest {
    private static final File GUIDE = new File("../docs/agvn/release/HUONG-DAN-CAI-AGVN-PLAYER.txt");
    /** What Android and Play Protect say, not the app. */
    private static final List<String> ANDROID = Arrays.asList("Cho phép cài ứng dụng từ nguồn này?", "Chi tiết",
            "Vẫn cài đặt", "+");

    @Test
    public void quotedLabelsAreTheAppsOwn() throws IOException {
        StringBuilder app = new StringBuilder();
        for (File file : new File("src/main/res/values").listFiles((dir, name) -> name.endsWith(".xml")))
            app.append(read(file));
        // A label is a whole text, the start of one ("Đổi mức: %1$s"), or a name another text quotes.
        String texts = app.toString().replace("\\\"", "\"");
        List<String> missing = new ArrayList<>();
        Matcher quoted = Pattern.compile("\"([^\"]+)\"").matcher(read(GUIDE).replaceAll("\\s+", " "));
        while (quoted.find()) {
            String label = quoted.group(1);
            if (!ANDROID.contains(label) && !texts.contains(">" + label + "<") && !texts.contains(">" + label + ":")
                    && !texts.contains(">" + label + ",") && !texts.contains("\"" + label + "\"")) missing.add(label);
        }
        assertEquals("the guide quotes what the app does not show", new ArrayList<String>(), missing);
    }

    /** At 0.1.148 it still named the file of 0.1.0. */
    @Test
    public void namesNoVersion() throws IOException {
        assertFalse(Pattern.compile("0\\.1\\.\\d").matcher(read(GUIDE)).find());
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
