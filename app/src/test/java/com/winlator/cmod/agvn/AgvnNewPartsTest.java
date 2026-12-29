/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The newer files of the parts the app downloads (AgvnNewParts): the switch, the file, its pin, its address and the
 * publish script say the same, so turning a switch on is the only step left. Once a file is on this PC (gradlew
 * downloadNewParts), what is in it is looked at too.
 */
public class AgvnNewPartsTest {
    /** Each switch of AgvnNewParts, and the part it offers. */
    private static final Map<String, AgvnParts.Part> SWITCHES = new LinkedHashMap<>();
    static {
        SWITCHES.put("PROTON10", AgvnNewParts.PROTON10_21);
        SWITCHES.put("PROTON11", AgvnNewParts.PROTON11_21);
        SWITCHES.put("MONO", AgvnNewParts.MONO_10_4_1);
        SWITCHES.put("FEX", AgvnNewParts.FEXCORE_2611);
    }
    private static final Pattern SWITCH = Pattern.compile("static final boolean (\\w+) = (?:true|false); // (\\S+)");
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theSwitchTheFileItsPinAndItsAddressAreOneSet() throws Exception {
        Map<String, String> files = new LinkedHashMap<>();
        Matcher m = SWITCH.matcher(source("src/main/java/com/winlator/cmod/agvn/AgvnNewParts.java"));
        while (m.find()) files.put(m.group(1), m.group(2));
        assertEquals(SWITCHES.keySet(), files.keySet());

        Properties pins = new Properties();
        try (java.io.Reader in = Files.newBufferedReader(new File("../scripts/agvn/pins.txt").toPath())) {
            pins.load(in);
        }
        String gradle = source("agvn-wine.gradle").split("def newParts = \\[", 2)[1];
        for (Map.Entry<String, AgvnParts.Part> e : SWITCHES.entrySet()) {
            AgvnParts.Part part = e.getValue();
            assertEquals(part.file, files.get(e.getKey()));
            // a file of its own on the release: the older one stays there for the app versions that ask for it
            for (AgvnParts.Part old : Arrays.asList(AgvnParts.PROTON10, AgvnParts.PROTON11, AgvnParts.MONO)) {
                assertTrue(part.file, !old.file.equals(part.file) && !old.sha256.equals(part.sha256));
            }
            assertTrue(part.file + " is cleaned up as the others are", Arrays.asList(AgvnParts.ALL).contains(part));
            Matcher from = Pattern.compile(Pattern.quote("\"" + part.file + "\": [\"") + "(\\w+)\",\\s*\"(https://\\S+)\"\\]")
                    .matcher(gradle);
            assertTrue(part.file + " in downloadNewParts", from.find());
            assertEquals(part.file, part.sha256, pins.getProperty(from.group(1)));
            assertTrue(from.group(2), from.group(2).startsWith("https://github.com/"));
        }
    }

    /** No app that offers a newer file is published before the release holds it. */
    @Test
    public void thePublishScriptAsksForTheFileOfASwitchThatIsOn() throws Exception {
        String script = source("../tools/agvn/dang-ban-cap-nhat.ps1");
        int asks = script.indexOf("gh release view " + AgvnParts.TAG), reads = script.indexOf("foreach ($part in $offered)");
        assertTrue(asks > 0 && reads > asks && reads < script.indexOf("gh release create $tag"));
        Matcher on = Pattern.compile("\"AgvnNewParts\", '([^']+)'").matcher(script);
        assertTrue(on.find());
        String parts = source("src/main/java/com/winlator/cmod/agvn/AgvnNewParts.java");
        for (Map.Entry<String, AgvnParts.Part> e : SWITCHES.entrySet()) {
            String line = "static final boolean " + e.getKey() + " = ";
            String off = parts.replaceAll(" = true; //", " = false; //"), turnedOn = off.replace(line + "false;", line + "true;");
            assertTrue("only a switch that is on", !Pattern.compile(on.group(1)).matcher(off).find());
            Matcher file = Pattern.compile(on.group(1)).matcher(turnedOn);
            assertTrue(e.getKey(), file.find());
            assertEquals(e.getValue().file, file.group(1));
        }
    }

    /** The same for a part that is only a line of AgvnParts, once its size is written there. */
    @Test
    public void thePublishScriptAsksForAPartThatHasItsSize() throws Exception {
        Matcher sized = Pattern.compile("\"AgvnParts\", '([^']+)'").matcher(source("../tools/agvn/dang-ban-cap-nhat.ps1"));
        assertTrue(sized.find());
        String parts = source("src/main/java/com/winlator/cmod/agvn/AgvnParts.java");
        for (AgvnParts.Part part : new AgvnParts.Part[]{AgvnParts.SAREK, AgvnParts.RENPY86, AgvnParts.DXVK3,
                AgvnParts.VKD3D3, AgvnParts.TURNIP_26_3, AgvnParts.PANVK, AgvnParts.RADV}) {
            Matcher line = Pattern.compile("new Part\\([^)]*" + Pattern.quote(part.file) + "[^)]*\\)").matcher(parts);
            assertTrue(part.file, line.find());
            assertEquals(part.file, part.published(), Pattern.compile(sized.group(1)).matcher(line.group()).find());
            Matcher file = Pattern.compile(sized.group(1)).matcher(line.group().replaceAll("\", \\d+L?,", "\", 26_000_000L,"));
            assertTrue(part.file, file.find());
            assertEquals(part.file, file.group(1));
        }
    }

    @Test
    public void protonTenIsTheBuildTheAppLooksFor() throws Exception {
        assertEquals(AgvnNewParts.PROTON10 ? AgvnNewParts.PROTON10_21 : AgvnParts.PROTON10, AgvnWine10.PART);
        assertEquals(AgvnNewParts.PROTON10 ? 21 : 9, AgvnWine10.BUILDS.now);
        wine(AgvnNewParts.PROTON10_21, "Proton-10.0-4-arm64ec-21", AgvnWine10.UNPACKED_BYTES, AgvnWine10.NEEDED_BYTES);
    }

    @Test
    public void protonElevenIsTheBuildTheAppLooksFor() throws Exception {
        assertEquals(AgvnNewParts.PROTON11 ? AgvnNewParts.PROTON11_21 : AgvnParts.PROTON11, AgvnWine11.PART);
        assertEquals(AgvnNewParts.PROTON11 ? 21 : 18, AgvnWine11.BUILDS.now);
        wine(AgvnNewParts.PROTON11_21, "Proton-11.0-3-arm64ec-21", 456L << 20, AgvnWine11.NEEDED_BYTES);
    }

    @Test
    public void wineMonoIsTheVersionTheNewerWinesAskFor() throws Exception {
        assertEquals("wine-mono-" + AgvnWineMono.NEWER + "-x86.tar.xz", AgvnNewParts.MONO_10_4_1.file);
        long bytes = AgvnWineMonoTest.unpacked(here(AgvnNewParts.MONO_10_4_1), AgvnWineMono.NEWER);
        assertTrue(bytes + " bytes: the room asked for", bytes <= AgvnWineMono.UNPACKED_BYTES);
    }

    @Test
    public void fexIsTheVersionTheAppLooksFor() throws Exception {
        String name = "FEXCore-" + AgvnFexNew.VERSION + "-" + AgvnFexNew.CODE;
        assertEquals(name + ".wcp", AgvnNewParts.FEXCORE_2611.file);
        File file = here(AgvnNewParts.FEXCORE_2611);
        String profile = tar("-xOf", file.getPath(), "profile.json");
        assertEquals(name,
                value(profile, "type") + "-" + value(profile, "versionName") + "-" + value(profile, "versionCode"));
        assertTrue("ContentsManager takes no package without one", profile.contains("\"description\""));
        for (String dll : new String[] {"libarm64ecfex.dll", "libwow64fex.dll"}) {
            assertTrue(dll, profile.contains("\"${system32}/" + dll + "\""));
        }
        long bytes = 0;
        for (String line : tar("-tvf", file.getPath()).split("\r?\n")) {
            if (line.startsWith("-")) bytes += Long.parseLong(line.trim().split("\\s+")[4]);
        }
        assertTrue(bytes + " bytes: the room asked for", bytes <= AgvnFexNew.UNPACKED_BYTES);
    }

    /** Looks into {@code part}'s package, when it is on this PC: its name, and the room its files take. */
    private void wine(AgvnParts.Part part, String name, long unpacked, long needed) throws Exception {
        File file = here(part);
        String profile = tar("-xOf", file.getPath(), "profile.json");
        assertEquals(name, value(profile, "type") + "-" + value(profile, "versionName") + "-" + value(profile, "versionCode"));
        long kept = 0;
        for (String line : tar("-tvf", file.getPath()).split("\r?\n")) {
            String[] entry = line.trim().split("\\s+");
            if (line.startsWith("-") && !AgvnWine10.skip(entry[entry.length - 1])) kept += Long.parseLong(entry[4]);
        }
        String measured = part.file + " unpacks to " + kept + " bytes, " + (kept >> 20) + " MB";
        assertTrue(measured + ": the progress counts " + (unpacked >> 20), Math.abs(kept - unpacked) < unpacked / 10);
        assertTrue(measured + ": with a container on top", needed > kept + (400L << 20));
    }

    /** {@code part}'s file where downloadNewParts leaves it, its size and SHA-256 checked; the test ends without it. */
    private static File here(AgvnParts.Part part) throws Exception {
        File file = new File("agvn-downloads/" + part.file);
        assumeTrue(file.isFile());
        assertTrue(part.file, AgvnPartFetch.verify(file, part.size, part.sha256, new AtomicBoolean()));
        return file;
    }

    /** Windows' own tar, which reads .zst; commons-compress would need a library this PC has no build of. */
    private String tar(String... args) throws Exception {
        File exe = new File(System.getenv("SystemRoot") + "\\System32\\tar.exe"), out = tmp.newFile();
        assumeTrue(exe.isFile());
        java.util.List<String> command = new java.util.ArrayList<>(Collections.singletonList(exe.getPath()));
        command.addAll(Arrays.asList(args));
        assertEquals(0, new ProcessBuilder(command).redirectOutput(out).start().waitFor());
        return new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8);
    }

    private static String value(String profile, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"?([^\",}]+)").matcher(profile);
        assertTrue(key, m.find());
        return m.group(1).trim();
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
