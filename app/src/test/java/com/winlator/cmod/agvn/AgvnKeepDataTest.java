/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uninstalling the app: Android asks whether to keep the library, the settings and the saves, from Android 11 on. */
public class AgvnKeepDataTest {
    @Test
    public void androidAsksWhereItsQuestionWorks() throws Exception {
        String app = read("AndroidManifest.xml").replaceFirst("(?s).*?<application", "").replaceFirst("(?s)>.*", "");
        assertTrue(app.contains("android:hasFragileUserData=\"@bool/agvn_ask_keep_data\""));
        assertEquals("Android 9 has no question, and Android 10's stops on a phone with a memory card", "false",
                asked("values"));
        assertEquals("true", asked("values-v30"));
    }

    private static String asked(String values) throws Exception {
        Matcher m = Pattern.compile("<bool name=\"agvn_ask_keep_data\">(\\w+)</bool>").matcher(read("res/" + values + "/agvn_bools.xml"));
        assertTrue(m.find());
        return m.group(1);
    }

    private static String read(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
