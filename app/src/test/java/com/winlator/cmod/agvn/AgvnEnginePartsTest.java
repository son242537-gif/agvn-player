/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The frame every engine the app downloads has (docs/agvn/thanh-phan-tai-khi-can.md): its size is its switch, and no app
 * that offers one is published before the release holds it, wherever in the app the part is declared.
 */
public class AgvnEnginePartsTest {
    private static final String CODE = "src/main/java/com/winlator/cmod/agvn/";
    private static final Pattern DECLARED = Pattern.compile("new AgvnParts\\.Part\\(");

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    /** The classes with a part of their own, by name; AgvnNewParts has its switches, and a test. */
    private static Map<String, String> classes() throws Exception {
        Map<String, String> out = new TreeMap<>();
        File[] files = new File(CODE).listFiles((dir, name) -> name.matches("Agvn.*\\.java") && !name.equals("AgvnNewParts.java"));
        for (File f : files) {
            String text = source(f.getPath());
            if (DECLARED.matcher(text).find()) out.put(f.getName(), text);
        }
        return out;
    }

    @Test
    public void aPartIsWholeOrOff() {
        Set<String> files = new HashSet<>();
        for (AgvnParts.Part p : AgvnParts.ALL) {
            assertTrue(p.file + " twice", files.add(p.file));
            assertTrue(p.file, p.file.matches("[A-Za-z0-9._-]+"));
            assertTrue(p.file, p.published() ? p.sha256.matches("[0-9a-f]{64}") : p.sha256.isEmpty());
        }
    }

    @Test
    public void thePublishScriptSeesEveryEngineOnceItHasASize() throws Exception {
        String script = source("../tools/agvn/dang-ban-cap-nhat.ps1");
        Matcher asks = Pattern.compile("Matches\\(\\(Get-Content -Encoding UTF8 -Raw \\$java\\.FullName\\), '([^']+)'\\)").matcher(script);
        assertTrue(asks.find());
        // in the list that is asked for on the release, and scanned for viruses, before anything goes out
        assertTrue(asks.start() > script.indexOf("$offered = @(") && asks.start() < script.indexOf("foreach ($part in $offered)"));
        Pattern on = Pattern.compile(asks.group(1));
        Map<String, String> classes = classes();
        assertTrue(classes.keySet().toString(), classes.size() >= 5);
        Set<String> known = new HashSet<>();
        for (AgvnParts.Part p : AgvnParts.ALL) known.add(p.file);
        for (Map.Entry<String, String> e : classes.entrySet()) {
            String off = e.getValue().replaceAll("(\"[^\"]+\\.\\w+\"), [\\d_]+L?, \"\\w*\"", "$1, 0, \"\"");
            assertFalse(e.getKey() + " is asked for though it is off", on.matcher(off).find());
            Matcher m = on.matcher(off.replaceAll("(\"[^\"]+\\.\\w+\"), 0, \"\"", "$1, 12_345_678L, \"ab\""));
            assertTrue(e.getKey() + " is not asked for", m.find());
            assertTrue(m.group(1) + " is not in AgvnParts.ALL", known.contains(m.group(1)));
        }
    }

    /** How each is made, put up and tried is written where the maintainer looks. */
    @Test
    public void eachHasItsStepsInThePage() throws Exception {
        String page = source("../docs/agvn/thanh-phan-tai-khi-can.md");
        Pattern file = Pattern.compile("new AgvnParts\\.Part\\([^,]+,\\s*\"([^\"]+)\"");
        int seen = 0;
        for (Map.Entry<String, String> e : classes().entrySet()) {
            Matcher m = file.matcher(e.getValue());
            assertTrue(e.getKey(), m.find());
            assertTrue(m.group(1), page.contains(m.group(1)));
            seen++;
        }
        assertEquals(classes().size(), seen);
    }
}
