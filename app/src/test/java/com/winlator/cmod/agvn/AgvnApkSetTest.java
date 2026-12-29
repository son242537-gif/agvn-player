/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class AgvnApkSetTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    /** Each entry holds its own name. */
    private File zip(String name, String... entries) throws IOException {
        File file = new File(tmp.getRoot(), name);
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(file))) {
            for (String entry : entries) {
                out.putNextEntry(new ZipEntry(entry));
                out.write(AgvnUnpackFixtures.bytes(entry));
            }
        }
        return file;
    }

    private List<File> files(String dir, String... names) throws IOException {
        File folder = tmp.newFolder(dir);
        List<File> out = new ArrayList<>();
        for (String name : names) {
            File file = new File(folder, name);
            AgvnUnpackFixtures.write(file, AgvnUnpackFixtures.bytes(name));
            if (!name.endsWith(".json")) out.add(file);
        }
        return out;
    }

    private static List<String> names(AgvnApkSet set) {
        List<String> out = new ArrayList<>();
        for (AgvnApkSet.Part part : set.parts) out.add(part.name);
        Collections.sort(out);
        return out;
    }

    @Test
    public void aPackageGivesAllItsParts() throws Exception {
        // an asset pack has a name of its own: without it the game installs and does not start
        AgvnApkSet set = AgvnApkSet.ofPackage(zip("Hoa.xapk", "manifest.json", "icon.png", "com.hoa.apk", "config.arm64_v8a.apk", "UnityDataAssetPack.apk"));
        assertEquals(Arrays.asList("UnityDataAssetPack.apk", "com.hoa.apk", "config.arm64_v8a.apk"), names(set));
        assertFalse(set.data);
        assertEquals("com.hoa.apk".length() + "config.arm64_v8a.apk".length() + "UnityDataAssetPack.apk".length(), set.bytes());
        try (AgvnApkSet.Reader reader = set.open()) {
            for (AgvnApkSet.Part part : set.parts) {
                byte[] read = new byte[(int) part.size];
                assertEquals(read.length, reader.read(part).read(read));
                assertArrayEquals(AgvnUnpackFixtures.bytes(part.name), read);
            }
        }
    }

    @Test
    public void theSameAppIsNotInstalledTwice() throws Exception {
        AgvnApkSet set = AgvnApkSet.ofPackage(zip("Hoa.apks", "toc.pb", "splits/base-master.apk", "splits/base-en.apk", "standalones/standalone-xhdpi.apk"));
        assertEquals(Arrays.asList("splits/base-en.apk", "splits/base-master.apk"), names(set));
    }

    @Test
    public void dataOfItsOwnIsSeen() throws Exception {
        assertTrue(AgvnApkSet.ofPackage(zip("Hoa.xapk", "com.hoa.apk", "Android/obb/com.hoa/main.1.com.hoa.obb")).data);
        assertTrue(AgvnApkSet.of(files("loose", "base.apk", "config.vi.apk"), true).data);
    }

    @Test
    public void aBrokenOrEmptyPackageSaysSo() throws Exception {
        File broken = new File(tmp.getRoot(), "half.xapk");
        AgvnUnpackFixtures.write(broken, AgvnUnpackFixtures.bytes("PK half a download"));
        for (File file : new File[]{broken, zip("none.xapk", "manifest.json")}) {
            try {
                AgvnApkSet.ofPackage(file);
                fail(file.getName());
            } catch (IOException expected) {
                // told to the player
            }
            assertNull(AgvnApkSet.of(Collections.singletonList(file), false));
        }
    }

    @Test
    public void looseApksAreOneAppOnlyWhenTheySaySo() throws Exception {
        assertEquals(1, AgvnApkSet.of(files("one", "hoa.apk"), false).parts.size());
        assertEquals(3, AgvnApkSet.of(files("splits", "base.apk", "split_config.arm64_v8a.apk", "split_config.vi.apk"), false).parts.size());
        assertNotNull("an unpacked .xapk", AgvnApkSet.of(files("xapk", "com.hoa.apk", "UnityDataAssetPack.apk", "manifest.json"), false));
        assertNull("two games", AgvnApkSet.of(files("two", "a.apk", "b.apk"), false));
        assertNull("a game and a package", AgvnApkSet.of(files("mixed", "a.apk", "b.xapk"), false));
        assertNull(AgvnApkSet.of(Collections.emptyList(), true));
    }

    @Test
    public void thePlayerPicksAPackageButIsNotAskedAboutOne() {
        assertTrue(AgvnArchiveKind.isArchiveName("Hoa.XAPK"));
        assertFalse(AgvnArchiveKind.isArchiveName("Hoa.apk"));
        long now = 1_800_000_000_000L, hour = 3_600_000L;
        List<AgvnNewArchives.Entry> files = Collections.singletonList(new AgvnNewArchives.Entry("Hoa.apks", 1L << 30, now - hour));
        assertEquals(1, AgvnNewArchives.newestFirst(files).size());
        assertNull(AgvnNewArchives.decide(files, Collections.emptySet(), false, now).offer);
    }
}
