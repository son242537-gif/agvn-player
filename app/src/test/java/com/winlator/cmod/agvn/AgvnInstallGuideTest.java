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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The guide for installing the app, read before the app is there: it says what the app and the phone show today. */
public class AgvnInstallGuideTest {
    private static final File GUIDE = new File("../docs/agvn/release/HUONG-DAN-CAI-AGVN-PLAYER.txt");
    /** Holds the text for the download page. */
    private static final File PAGE = new File("../docs/agvn/cap-nhat-ung-dung.md");
    /** What Android and Play Protect say, not the app. */
    private static final List<String> ANDROID = Arrays.asList("Cho phép cài ứng dụng từ nguồn này?", "Chi tiết",
            "Vẫn cài đặt", "gói có vẻ không hợp lệ", "sự cố khi phân tích cú pháp gói",
            "không tương thích với điện thoại", "+");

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

    /** Android 9 (28) and 64-bit ARM only: what the APK is built for. */
    @Test
    public void namesThePhonesThatCannotInstall() throws IOException {
        String gradle = read(new File("build.gradle"));
        assertTrue(gradle.matches("(?s).*minSdkVersion 28\\s.*abiFilters 'arm64-v8a'\\s.*"));
        for (File file : Arrays.asList(GUIDE, PAGE)) {
            String text = read(file);
            assertTrue(file.getName(), text.contains("Android 9 trở lên, bản 64-bit"));
            assertTrue(file.getName(), text.contains("Android 8 trở xuống, và máy chạy Android 32-bit"));
        }
    }

    /** Some phones count 1024 KB to a MB: who reads the smaller number must not take the file for a cut-off one. */
    @Test
    public void bothNameTheSameSize() throws IOException {
        Pattern size = Pattern.compile("khoảng (\\d+) MB\\W+có máy ghi (\\d+) MB");
        Matcher guide = size.matcher(read(GUIDE)), page = size.matcher(read(PAGE));
        assertTrue(guide.find() && page.find());
        assertEquals(guide.group(), page.group().replace("**", ""));
        assertEquals(Integer.parseInt(guide.group(1)) * 1e6 / (1 << 20), Integer.parseInt(guide.group(2)), 5);
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
