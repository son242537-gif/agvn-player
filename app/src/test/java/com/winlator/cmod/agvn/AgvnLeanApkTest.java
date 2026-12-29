/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.compose.material.icons.Icons;
import androidx.compose.ui.graphics.vector.ImageVector;
import androidx.compose.ui.graphics.vector.VectorPath;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What every player downloads with every version holds nothing the app never uses. */
public class AgvnLeanApkTest {
    private static final String ICONS = "src/main/java/androidx/compose/material/icons/";

    private static String source(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    private static String allCode() throws IOException {
        StringBuilder all = new StringBuilder();
        try (Stream<Path> files = Files.walk(new File("src/main/java").toPath())) {
            for (Path p : files.filter(f -> f.toString().matches(".*\\.(java|kt)")).collect(Collectors.toList())) {
                all.append(source(p.toString())).append('\n');
            }
        }
        return all.toString();
    }

    /** 4.4 MB of a layer that checks other people's Vulkan code were unpacked on every phone, and read by nothing. */
    @Test
    public void theCodeNamesEveryLargeFileOfTheAssets() throws Exception {
        String code = allCode();
        List<String> unused = new ArrayList<>();
        for (File f : new File("src/main/assets").listFiles()) {
            String name = f.getName();
            // these two names are put together from a version
            boolean built = name.equals(AgvnWineMono.ASSET) || name.endsWith("_container_pattern.tzst")
                    && code.contains("wineVersion + \"_container_pattern.tzst\"");
            if (f.isFile() && f.length() > 100_000 && !built && !code.contains("\"" + name + "\"")) unused.add(name);
        }
        assertEquals("in the APK, but no code opens it", "[]", unused.toString());
    }

    /** The other way round: unpacking a file that is gone fails, and the start of a game then counts as cut short. */
    @Test
    public void everyPackageTheCodeUnpacksByNameIsThere() throws Exception {
        Matcher m = Pattern.compile("TarCompressorUtils\\.extract\\(\\s*TarCompressorUtils\\.Type\\.\\w+,\\s*[\\w.()]+,"
                + "\\s*\"([^\"]+)\"(?:\\s*\\+\\s*\"([^\"]+)\")?\\s*,").matcher(allCode());
        List<String> names = new ArrayList<>();
        while (m.find()) names.add(m.group(1) + (m.group(2) == null ? "" : m.group(2)));
        assertTrue(names.toString(), names.contains("graphics_driver/extra_libs.tzst"));
        names.removeIf(name -> new File("src/main/assets", name).isFile());
        assertEquals("[]", names.toString());
    }

    @Test
    public void theLibraryWithEveryIconStaysOut() throws Exception {
        String build = source("build.gradle");
        assertFalse("11,400 classes for a few icons: copy the icon into " + ICONS + "outlined/AgvnOutlinedIcons.kt",
                build.contains("androidx.compose.material:material-icons-extended"));
        assertTrue(build.contains("implementation 'androidx.compose.material:material-icons-core'"));
    }

    @Test
    public void theCopiedIconsAreDrawings() throws Exception {
        assertEquals(54, drawn("outlined/AgvnOutlinedIcons", "", Icons.Outlined.INSTANCE));
        assertEquals(1, drawn("automirrored/outlined/AgvnMirroredIcons", "AutoMirrored.",
                Icons.AutoMirrored.Outlined.INSTANCE));
    }

    private static int drawn(String file, String prefix, Object owner) throws Exception {
        Class<?> icons = Class.forName("androidx.compose.material.icons." + file.replace('/', '.') + "Kt");
        Matcher m = Pattern.compile("(?m)^val Icons\\.\\S*?Outlined\\.(\\w+): ImageVector by agvnIcon\\(\"([\\w.]+)\",")
                .matcher(source(ICONS + file + ".kt"));
        int count = 0;
        for (; m.find(); count++) {
            assertEquals(prefix + "Outlined." + m.group(1), m.group(2));
            ImageVector icon = (ImageVector) icons.getMethod("get" + m.group(1), owner.getClass()).invoke(null, owner);
            assertEquals(m.group(2), icon.getName());
            assertEquals(m.group(1), 24f, icon.getViewportWidth(), 0f);
            assertEquals(m.group(1), !prefix.isEmpty(), icon.getAutoMirror());
            assertTrue(m.group(1), icon.getRoot().getSize() > 0);
            icon.getRoot().iterator().forEachRemaining(
                    path -> assertTrue(m.group(1), ((VectorPath) path).getPathData().size() > 2));
        }
        return count;
    }

    /** The files of a new Proton 9 x86_64 environment: from the APK when they are there, else the part; no other Wine's. */
    @Test
    public void onlyTheNewEnvironmentsOfProton9X86AskForTheirPart() throws Exception {
        assertFalse(AgvnSmallParts.prefix(null, "proton-9.0-arm64ec_container_pattern.tzst", null, null));
        assertFalse(AgvnSmallParts.prefix(null, "Proton-10.0-4-arm64ec-1_container_pattern.tzst", null, null));
        String manager = source("src/main/java/com/winlator/cmod/container/ContainerManager.java");
        int asset = manager.indexOf("context, containerPattern, containerDir, onExtractFileListener)\n");
        int part = manager.indexOf("|| com.winlator.cmod.agvn.AgvnSmallParts.prefix(context, containerPattern, ");
        assertTrue(asset > 0 && part > asset && manager.indexOf("/prefixPack.txz") > part);
        assertTrue(AgvnParts.MUSIC.kept && AgvnParts.PREFIX_X86_64.kept);
    }
}
