/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "agvn.io" can be tapped in the About screen and after a log was sent, in every language, and nowhere else. */
public class AgvnSiteLinkTest {
    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static String text(String values, String file, String name) throws IOException {
        Matcher m = Pattern.compile("<string name=\"" + name + "\">(.*?)</string>")
                .matcher(read(new File("src/main/res/" + values, file)));
        assertTrue(values + " " + name, m.find());
        return m.group(1);
    }

    @Test
    public void everyLanguageHasTheNameToTap() throws IOException {
        for (String values : new String[]{"values", "values-en", "values-in", "values-th", "values-tl", "values-zh-rCN"}) {
            String about = text(values, "agvn_strings.xml", "agvn_about_message");
            for (String s : new String[]{about, text(values, "agvn_ui_nc_sualoi_strings.xml", "agvn_nc_log_help")})
                assertEquals(values + ": " + s, 2, s.split(Pattern.quote(AgvnSiteLink.SITE), -1).length);
            assertTrue(values + ": where the source code is", about.contains("https://github.com/son242537-gif/agvn-player"));
        }
        assertTrue(AgvnSiteLink.HELP.startsWith("https://" + AgvnSiteLink.SITE + "/"));
    }

    @Test
    public void onlyTheAboutScreenAndASentLogHaveIt() throws IOException {
        List<String> uses = new ArrayList<>();
        File[] files = new File("src/main/java/com/winlator/cmod/agvn").listFiles((dir, name) -> name.endsWith(".java"));
        for (File file : files) if (read(file).contains("AgvnSiteLink.set(")) uses.add(file.getName());
        Collections.sort(uses);
        assertEquals(Arrays.asList("AgvnAbout.java", "AgvnLogSent.java"), uses);
    }
}
