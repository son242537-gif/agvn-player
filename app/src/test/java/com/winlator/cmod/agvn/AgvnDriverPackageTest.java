/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** A driver's package is installed whole or not at all, and nothing of a broken one stays. */
public class AgvnDriverPackageTest {
    private static final String META = "{\"schemaVersion\":1,\"name\":\"Turnip 26.2\",\"driverVersion\":\"1.4\",\"libraryName\":\"vulkan.so\"}";
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File drivers;

    @Before
    public void folder() throws IOException {
        drivers = tmp.newFolder("contents", "adrenotools");
    }

    /** {@code files}: name, content, name, content...; a name with "/" at its end is a folder. */
    private static byte[] zip(String... files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < files.length; i += 2) {
                zip.putNextEntry(new ZipEntry(files[i]));
                zip.write(files[i + 1].getBytes(StandardCharsets.UTF_8));
            }
        }
        return out.toByteArray();
    }

    private String install(byte[] zip) {
        try {
            return AgvnDriverPackage.install(new ByteArrayInputStream(zip), drivers);
        } catch (IOException e) { // AdrenotoolsManager takes it for "not installed" too
            return "";
        }
    }

    private void refused(String why, byte[] zip) {
        String[] before = drivers.list();
        assertEquals(why, "", install(zip));
        assertArrayEquals(why + ": something of it stayed", before, drivers.list());
        assertArrayEquals(why + ": written outside", new String[]{"adrenotools"}, new File(tmp.getRoot(), "contents").list());
    }

    @Test
    public void aWholePackageIsInstalled() throws IOException {
        assertEquals("Turnip 26.2", install(zip("docs/", "", "docs/readme.txt", "hi", "vulkan.so", "ELF", "meta.json", META)));
        assertArrayEquals(new String[]{"Turnip 26.2"}, drivers.list());
        File driver = new File(drivers, "Turnip 26.2");
        assertEquals("ELF", new String(Files.readAllBytes(new File(driver, "vulkan.so").toPath()), StandardCharsets.UTF_8));
        assertTrue(new File(driver, "docs/readme.txt").isFile());

        refused("there already", zip("vulkan.so", "another", "meta.json", META));
        assertEquals("ELF", new String(Files.readAllBytes(new File(driver, "vulkan.so").toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void aBrokenPackageLeavesNothing() throws IOException {
        byte[] whole = zip("meta.json", META, "vulkan.so", String.join("", java.util.Collections.nCopies(999, "driver")));
        refused("cut short", Arrays.copyOf(whole, whole.length / 2));
        refused("no ZIP", "Not Found".getBytes(StandardCharsets.UTF_8));
        refused("empty", new byte[0]);
        refused("no meta.json", zip("vulkan.so", "ELF"));
        refused("no JSON", zip("vulkan.so", "ELF", "meta.json", "<html>"));
        refused("no library", zip("meta.json", META));
        refused("no name", zip("vulkan.so", "ELF", "meta.json", "{\"libraryName\":\"vulkan.so\"}"));
        for (String name : new String[]{"", ".", "..", "tmp", "../../lib", "a/b"})
            refused("name " + name, zip("vulkan.so", "ELF", "meta.json", META.replace("Turnip 26.2", name)));
    }

    @Test
    public void aPackageThatWritesOutsideIsRefused() throws IOException {
        for (String name : new String[]{"../evil.so", "../../evil.so", "a/../../evil.so", "../Another driver/vulkan.so"})
            refused(name, zip("meta.json", META, "vulkan.so", "ELF", name, "evil"));
    }

    /** What an older version of the app left in "tmp" does not get into the next driver. */
    @Test
    public void nothingOfAnEarlierPackageIsMixedIn() throws IOException {
        File left = new File(drivers, "tmp/sub");
        assertTrue(left.mkdirs());
        Files.write(new File(left, "old.so").toPath(), new byte[3]);
        Files.write(new File(drivers, "tmp/meta.json").toPath(), META.getBytes(StandardCharsets.UTF_8));
        refusedButCleaned(zip("vulkan.so", "ELF"));
        assertEquals("Turnip 26.2", install(zip("vulkan.so", "ELF", "meta.json", META)));
        assertArrayEquals(new String[]{"meta.json", "vulkan.so"}, sorted(new File(drivers, "Turnip 26.2").list()));
    }

    private void refusedButCleaned(byte[] zip) {
        assertEquals("", install(zip));
        assertFalse(new File(drivers, "tmp").exists());
    }

    private static String[] sorted(String[] names) {
        Arrays.sort(names);
        return names;
    }
}
