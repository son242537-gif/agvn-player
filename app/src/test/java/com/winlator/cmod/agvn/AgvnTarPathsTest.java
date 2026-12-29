/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.TarCompressorUtils;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** No entry of an archive lands outside the folder it is unpacked to. */
public class AgvnTarPathsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File out;

    @Before
    public void folder() throws IOException {
        out = tmp.newFolder("contents");
    }

    /** {@code entries}: "path", or "path -> target" for a link; whether the last one is let in after the others. */
    private boolean lastIsLetIn(String... entries) throws IOException {
        AgvnTarPaths paths = new AgvnTarPaths(out);
        for (int i = 0; i < entries.length; i++) {
            String[] e = entries[i].split(" -> ");
            try {
                assertEquals(new File(out, e[0]), paths.file(e[0], e.length > 1 ? e[1] : null));
            } catch (IOException refused) {
                assertEquals("only the last one is in question", entries.length - 1, i);
                return false;
            }
        }
        return true;
    }

    @Test
    public void whatClimbsOutIsRefused() throws IOException {
        for (String name : new String[]{"../a", "..", "a/../../b", "./../a", "system32/../../../shared_prefs/x.xml", "../a -> b"})
            assertFalse(name, lastIsLetIn(name));
        for (String name : new String[]{"a", "./a", "a/../b", "a/..b", "...", "/data/data/a", "./", "a//b"})
            assertTrue(name, lastIsLetIn(name)); // java.io.File puts "/data" into the folder too
    }

    @Test
    public void nothingIsWrittenThroughALinkToOutside() throws IOException {
        assertFalse(lastIsLetIn("a -> /data/data/app/files", "a/x.so"));
        assertFalse("over the link itself", lastIsLetIn("x.so -> /data/data/app/files/x.so", "x.so"));
        assertFalse(lastIsLetIn("a -> ../..", "a/x.so"));
        assertFalse(lastIsLetIn("lib/a -> ../../x", "lib/a"));
        assertFalse("through two of them", lastIsLetIn("b -> c/d", "c/d -> /data", "b/x.so"));
        assertFalse(lastIsLetIn("b -> c", "b/a -> ../../x", "c/a/x.so"));
        assertFalse("a link made through one", lastIsLetIn("a -> /data", "a/b -> c"));
        assertFalse("a circle", lastIsLetIn("a -> b", "b -> a", "a/x.so"));
    }

    @Test
    public void linksAsTheAppsOwnArchivesHaveThemAreFine() throws IOException {
        assertTrue(lastIsLetIn("usr/lib/libc.so -> /system/lib64/libc.so", "usr/lib/libm.so -> /system/lib64/libm.so", "usr/lib/libz.so"));
        assertTrue(lastIsLetIn("./.wine/dosdevices/z: -> /", "./.wine/dosdevices/c: -> ../drive_c", "./.wine/drive_c/windows/a.dll"));
        assertTrue("a link in place of a link", lastIsLetIn("a -> /data", "a -> b", "a/x.so"));
        assertTrue(lastIsLetIn("lib64 -> lib", "lib64/x.so"));
        assertTrue(lastIsLetIn("a/b/c -> ../../d", "a/b/c/x.so"));
    }

    /** What is in every file of {@link #archive}; as a "pax" header it has a length that cannot be. */
    private static final byte[] CONTENT = "1 a=b".getBytes(StandardCharsets.US_ASCII);

    private File archive(TarArchiveEntry... entries) throws IOException {
        File file = tmp.newFile();
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new XZCompressorOutputStream(new FileOutputStream(file), 1))) {
            for (TarArchiveEntry e : entries) {
                if (e.isSymbolicLink()) {
                    tar.putArchiveEntry(e);
                } else {
                    e.setSize(CONTENT.length);
                    tar.putArchiveEntry(e);
                    tar.write(CONTENT);
                }
                tar.closeArchiveEntry();
            }
        }
        return file;
    }

    private static TarArchiveEntry link(String name, String target) {
        TarArchiveEntry e = new TarArchiveEntry(name, TarConstants.LF_SYMLINK);
        e.setLinkName(target);
        return e;
    }

    /** What the unpacker does with such an archive: it stops there, and says that the archive is bad. */
    @Test
    public void theUnpackerStops() throws IOException {
        File climbs = archive(new TarArchiveEntry("a.dll"), new TarArchiveEntry("../evil.so"), new TarArchiveEntry("b.dll"));
        assertFalse(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, climbs, out));
        assertArrayEquals(new String[]{"a.dll"}, out.list());
        assertFalse(new File(tmp.getRoot(), "evil.so").exists());

        File linked = archive(link("lib", tmp.getRoot().getAbsolutePath().replace('\\', '/')), new TarArchiveEntry("lib/evil.so"));
        assertFalse(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, linked, out));
        assertFalse(new File(tmp.getRoot(), "evil.so").exists());

        File good = archive(link("libz.so.1", "libz.so"), new TarArchiveEntry("libz.so"));
        assertTrue(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, good, out));
        assertTrue(Arrays.asList(out.list()).contains("libz.so"));
    }

    /** The tar reader answers such a header with a NegativeArraySizeException, which ended the app. */
    @Test
    public void aBrokenHeaderIsABadArchive() throws IOException {
        File broken = archive(new TarArchiveEntry("a.dll"), new TarArchiveEntry("pax", TarConstants.LF_PAX_EXTENDED_HEADER_LC),
                new TarArchiveEntry("b.dll"));
        assertFalse(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, broken, out));
    }
}
