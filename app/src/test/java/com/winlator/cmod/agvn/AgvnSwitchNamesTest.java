/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Every switch the app sends to Wine, DXVK, the processor translators and the drivers is an environment variable, and a
 * package that does not know the name does nothing, without a word: a repair or a saving that changes nothing. So each
 * name in the app's sources is looked for, whole, in the packages meant to read it. A name that is there can still do
 * nothing; that only a phone shows. Packages the build downloads are looked into where they are on the disk.
 */
public class AgvnSwitchNamesTest {
    private static final File ASSETS = new File("src/main/assets"), SOURCES = new File("src/main/java");
    private static final String WINE9 = AgvnSystemFixture.PROTON, WINE10 = AgvnWine10.ASSET, SYSTEM = AgvnSystemFixture.SYSTEM;
    private static final Set<String> DOWNLOADED = Set.of(WINE9, WINE10, SYSTEM);

    /** How names begin, and the packages meant to read them: every one whose path begins so. The first line that fits. */
    private static final String[][] READERS = {
            {"BOX64_", "box64/box64-", "wowbox64/wowbox64-"},
            {"FEX_", "fexcore/fexcore-"},
            {"DXVK_", "dxwrapper/dxvk-"},
            {"VKD3D_", "dxwrapper/vkd3d-"},
            {"CNC_DDRAW_", "ddrawrapper/cnc-ddraw"},
            {"WRAPPER_|ADRENOTOOLS_|MESA_VK_WSI_", "graphics_driver/wrapper"},
            {"TU_|FD_DEV_|IR3_|MESA_SHADER_CACHE_", "graphics_driver/adrenotools-turnip"},
            {"FD_MESA_", "graphics_driver/opengl_freedreno"},
            {"ZINK_", "graphics_driver/opengl_zink"},
            {"MESA_|GALLIUM_|vblank_mode", "graphics_driver/opengl_"},
            {"ENABLE_|VKBASALT_|BCN_|DISPLAYX_", "graphics_driver/extra_libs"},
            {"WINE|HODLL|PROTON_|ANDROID_RESOLV_", WINE9, WINE10},
            {"GST_|ALSA_|FONTCONFIG_|VK_ICD_|VK_INSTANCE_|VK_LAYER_|XDG_|SSL_|OPENSSL_|PULSE_|ANDROID_ALSA_|ANDROID_ASERVER_"
                    + "|ANDROID_SYSVSHM_", SYSTEM},
    };
    /** Sent, and not for a package: the system's own, the app's own code, and Ren'Py's start on Android. */
    private static final Set<String> ELSEWHERE = Set.of("HOME", "USER", "PATH", "PREFIX", "TMPDIR", "DISPLAY", "LC_ALL",
            "LD_LIBRARY_PATH", "LD_PRELOAD", "ANDROID_DNS_MODE", "SteamGameId", "FAKE_EVDEV_DIR", "FAKE_EVDEV_VIBRATION",
            "ANDROID_APK", "ANDROID_PRIVATE", "ANDROID_PUBLIC", "ANDROID_OLD_PUBLIC");
    /** Names a package does not know, and why. A line that is no longer true fails the test too. */
    private static final String[][] KNOWN = {
            {"DXVK_CONFIG", "dxwrapper/dxvk-1.10.3", "A FAULT: 1.10.3 reads a file only (DXVK_CONFIG_FILE), so on Mali, whose"
                    + " version it is, saving RAM (AgvnMemorySaver) and the frame latency setting change nothing"},
            {"DXVK_ASYNC|DXVK_GPLASYNCCACHE", "dxwrapper/dxvk-1.10.3.tzst", "for the async builds"},
            {"DXVK_ASYNC|DXVK_GPLASYNCCACHE", "dxwrapper/dxvk-2.3.1.tzst", "for the async builds"},
            {"DXVK_GPLASYNCCACHE", "dxwrapper/dxvk-1.10.3-arm64ec-async", "for the gplasync build"},
            {"DXVK_DISABLE_TIMELINE_SEMAPHORES", "dxwrapper/dxvk-", "only in the list of variables a player can add"},
            {"VKD3D_SHADER_MODEL", "dxwrapper/vkd3d-2.8", "only in that list; 2.14.1 has it"},
            {"WINE_FAST_YIELD", WINE9, "harmless: Proton 9 yields as it always did"},
            {"WINE_GST_NO_GL|PROTON_AUDIO_CONVERT|PROTON_VIDEO_CONVERT|PROTON_DEMUX", WINE10, "for the way Proton 9 plays movies"},
            {"WINE_NEW_MEDIA_SOURCE|WINE_OLD_MEDIA_SOURCE", WINE10, "the same (AgvnMediaFoundation)"},
            {"WINE_NEW_MEDIASOURCE", "", "how old settings spell it: AgvnMediaFoundation puts it right, no Wine ever read it"},
    };

    @Test
    public void theAppsOwnPackagesKnowTheNames() throws Exception {
        assertEquals("", unknown(false));
    }

    @Test
    public void wineAndTheSystemKnowTheNames() throws Exception {
        for (String big : DOWNLOADED)
            assumeTrue(big + " is not on this disk: gradlew downloadProton downloadWine10 downloadImageFS", new File(ASSETS, big).isFile());
        assertEquals("", unknown(true));
    }

    @Test
    public void everyVariableSentHasAReader() throws Exception {
        Set<String> sent = new TreeSet<>();
        Matcher put = Pattern.compile("\\b\\w*[eE]nv\\w*(?:\\(\\))?\\s*\\.put\\(\\s*\"([A-Z]\\w*|vblank_mode)\"\\s*,").matcher(sources());
        while (put.find()) sent.add(put.group(1)); // small letters: a setting, in a map named env too (AgvnGoodConfig)
        assertTrue(sent.toString(), sent.contains("WINEPREFIX") && sent.contains("DXVK_ASYNC") && sent.size() > 90);
        sent.removeIf(name -> name.startsWith("AGVN_") || ELSEWHERE.contains(name) || readers(name) != null);
        assertEquals("say in READERS which package reads it", Set.of(), sent);
    }

    /** One line for each name a package does not know, and for each line of KNOWN that is not true any more. */
    private static String unknown(boolean downloaded) throws Exception {
        assumeTrue("tar cannot unpack .tar.zst here", unpacks(new File(ASSETS, "ddrawrapper/cnc-ddraw.tzst")));
        Set<String> names = names();
        StringBuilder out = new StringBuilder();
        List<String> packages = files(ASSETS).stream().map(p -> ASSETS.toPath().relativize(p).toString().replace('\\', '/'))
                .collect(Collectors.toList());
        for (String[] readers : READERS) {
            for (String start : Arrays.copyOfRange(readers, 1, readers.length)) {
                if (downloaded != DOWNLOADED.contains(start)) continue;
                Set<String> meant = names.stream().filter(name -> readers(name) == readers).collect(Collectors.toCollection(TreeSet::new));
                if (packages.stream().noneMatch(p -> p.startsWith(start))) out.append("no package ").append(start).append('\n');
                for (String file : packages) {
                    Set<String> found = file.startsWith(start) ? found(new File(ASSETS, file), meant) : null;
                    if (found != null) for (String name : meant) {
                        String why = known(name, file);
                        if (found.contains(name) == (why != null))
                            out.append(name).append(why == null ? " is not in " : ": take it out of KNOWN, it is in ").append(file).append('\n');
                        else if (why != null) System.out.println(name + " is not in " + file + ": " + why);
                    }
                }
            }
        }
        return out.toString();
    }

    private static String[] readers(String name) {
        for (String[] line : READERS) if (Pattern.compile(line[0]).matcher(name).lookingAt()) return line;
        return null;
    }

    private static String known(String name, String file) {
        for (String[] line : KNOWN) if (name.matches(line[0]) && file.startsWith(line[1])) return line[2];
        return null;
    }

    /** Every name of such a variable in the app's sources, and in the lists its settings offer for Box64 and FEX. */
    private static Set<String> names() throws IOException {
        Set<String> names = new HashSet<>();
        String text = sources();
        for (String list : new String[]{"box64_env_vars.json", "fexcore_env_vars.json"}) text += read(new File(ASSETS, list).toPath());
        Matcher name = Pattern.compile("[\" ]([A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+|WINE[A-Z]+|HODLL|vblank_mode)(?=[=\"])").matcher(text);
        while (name.find()) names.add(name.group(1));
        return names;
    }

    private static String sources() throws IOException {
        StringBuilder text = new StringBuilder();
        for (Path file : files(SOURCES)) text.append(read(file));
        return text.toString().replaceAll("(?m)^\\s*(?:\\*|//|/\\*).*$", ""); // no lines of comments
    }

    private static List<Path> files(File folder) throws IOException {
        try (Stream<Path> all = Files.walk(folder.toPath())) {
            return all.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static boolean unpacks(File archive) throws Exception {
        try {
            return found(archive, Set.of()).isEmpty();
        } catch (IOException noTar) {
            return false;
        }
    }

    /** Which of {@code names} the files of the archive hold as a whole word, one byte or two bytes a letter (Windows). */
    private static Set<String> found(File archive, Set<String> names) throws Exception {
        String windows = System.getenv("SystemRoot"); // its tar reads .zst; the one of Git for Windows, first on PATH there, not
        Process tar = new ProcessBuilder(windows == null ? "tar" : windows + "\\System32\\tar.exe", "-xOf", archive.getPath())
                .redirectErrorStream(true).start();
        Set<String> found = new HashSet<>();
        StringBuilder[] words = {new StringBuilder(), new StringBuilder()};
        byte[] b = new byte[1 << 20];
        boolean half = false; // a letter of two bytes waits for its 0
        try (InputStream in = tar.getInputStream()) {
            for (int n; (n = in.read(b)) > 0; ) {
                for (int i = 0; i < n; i++) {
                    char c = (char) b[i];
                    boolean letter = c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c >= 'a' && c <= 'z' || c == '_';
                    if (letter) words[0].append(c);
                    else end(words[0], names, found);
                    if (c == 0 && half) {
                        half = false;
                        continue;
                    }
                    if (half || !letter) end(words[1], names, found);
                    if (letter) words[1].append(c);
                    half = letter;
                }
            }
        }
        if (tar.waitFor() != 0) throw new IOException("tar could not read " + archive);
        return found;
    }

    private static void end(StringBuilder word, Set<String> names, Set<String> found) {
        if (word.length() > 4 && word.length() < 64 && names.contains(word.toString())) found.add(word.toString());
        word.setLength(0);
    }
}
