/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNoException;

import com.winlator.cmod.core.FileUtils;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The tests with real links need a system that lets a program make one: Linux (GitHub), not a plain Windows account. */
public class AgvnWineLinksTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();
    private File wine, root;

    @Before
    public void folders() throws IOException {
        wine = tmp.newFolder("opt", "proton", "lib", "wine", "aarch64-windows");
        root = tmp.newFolder("home", "xuser-2");
        for (String folder : new String[]{"system32", "syswow64"})
            assertTrue(new File(root, ".wine/drive_c/windows/" + folder).mkdirs());
    }

    private File there(String name) {
        return new File(root, ".wine/drive_c/windows/system32/" + name);
    }

    private File dll(String name) throws IOException {
        File f = new File(wine, name);
        Files.write(f.toPath(), ("Wine's " + name).getBytes(StandardCharsets.UTF_8));
        return f;
    }

    /** Wine's file, linked to from system32; skips the test where links cannot be made. */
    private File linked(String name) throws IOException {
        File f = dll(name);
        Files.write(new File(root, AgvnWineLinks.MARK).toPath(), new byte[0]);
        try {
            Files.createSymbolicLink(tmp.getRoot().toPath().resolve("try-" + name), f.toPath());
        } catch (IOException | RuntimeException e) {
            assumeNoException(e);
        }
        assertTrue(AgvnWineLinks.link(f, root, there(name)));
        assertTrue(AgvnWineLinks.is(there(name)));
        return f;
    }

    private void untouched(File wineFile) throws IOException {
        assertEquals("Wine's " + wineFile.getName(), read(wineFile));
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void knowsWinesOwnFiles() {
        String at = "/data/user/0/com.agvn.player/files/imagefs/opt/proton-9.0-arm64ec/lib/wine/";
        assertTrue(AgvnWineLinks.wineFile(at + "aarch64-windows/d3d9.dll"));
        assertTrue(AgvnWineLinks.wineFile(at + "i386-windows/iexplore.exe"));
        assertFalse(AgvnWineLinks.wineFile(at + "aarch64-unix/ntdll.so"));
        assertFalse(AgvnWineLinks.wineFile(at + "aarch64-windows/"));
        assertFalse(AgvnWineLinks.wineFile(at + "aarch64-windows/a/b.dll"));
        assertFalse(AgvnWineLinks.wineFile("/storage/emulated/0/Download/Game/d3d9.dll"));
        assertFalse(AgvnWineLinks.wineFile(null));
    }

    @Test
    public void onlyTheWinesTheLibraryWasReadAgainst() {
        assertTrue(AgvnWineLinks.reads("proton-9.0-arm64ec"));
        assertTrue(AgvnWineLinks.reads("Proton-10.0-4-arm64ec-9"));
        assertFalse(AgvnWineLinks.reads("Proton-10.0-4-arm64ec-21"));
        assertFalse(AgvnWineLinks.reads("Proton-11.0-3-arm64ec-18"));
        assertFalse(AgvnWineLinks.reads("proton-9.0-x86_64"));
        assertFalse(AgvnWineLinks.reads(null));
    }

    @Test
    public void anEnvironmentWithoutTheMarkIsAsBefore() throws IOException {
        File from = dll("d3d9.dll");
        assertFalse(AgvnWineLinks.link(from, root, there("d3d9.dll")));
        assertFalse(there("d3d9.dll").exists());
        assertEquals("a.so", AgvnWineLinks.preload("a.so", tmp.getRoot().getPath(), root));
        assertNull(AgvnWineLinks.takeNote());
    }

    @Test
    public void aMarkedOneStartsWithTheLibrary() throws IOException {
        Files.write(new File(root, AgvnWineLinks.MARK).toPath(), new byte[0]);
        File lib = tmp.newFile(AgvnWineLinks.LIB);
        assertEquals("a.so:" + lib.getPath(), AgvnWineLinks.preload("a.so", tmp.getRoot().getPath(), root));
        assertTrue(AgvnWineLinks.takeNote().contains("dùng chung file của Wine"));
    }

    @Test
    public void withoutTheLibraryItGetsItsCopies() throws IOException {
        File from = linked("d3d9.dll");
        assertEquals("a.so", AgvnWineLinks.preload("a.so", tmp.getRoot().getPath(), root));
        assertFalse(Files.isSymbolicLink(there("d3d9.dll").toPath()));
        untouched(there("d3d9.dll"));
        untouched(from);
        assertFalse(AgvnWineLinks.marked(root));
    }

    @Test
    public void theAppCopiesOverTheLinkNotThroughIt() throws IOException {
        File from = linked("d3d9.dll"), dxvk = tmp.newFile("dxvk.dll");
        Files.write(dxvk.toPath(), "DXVK".getBytes(StandardCharsets.UTF_8));
        assertTrue(FileUtils.copy(dxvk, there("d3d9.dll")));
        assertEquals("DXVK", read(there("d3d9.dll")));
        untouched(from);
    }

    /** "Restore Wine's DLLs" (WineD3D) copied Wine's file onto a link to itself: that would empty it for every game. */
    @Test
    public void puttingWinesOwnBackLeavesTheLink() throws IOException {
        File from = linked("d3d9.dll");
        assertTrue(FileUtils.copy(from, there("d3d9.dll")));
        untouched(from);
        assertTrue(AgvnWineLinks.is(there("d3d9.dll")));
    }

    @Test
    public void bytesAreWrittenOverTheLink() throws IOException {
        File from = linked("mfurl.dll");
        assertTrue(FileUtils.write(there("mfurl.dll"), new byte[]{1, 2}));
        assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(there("mfurl.dll").toPath()));
        untouched(from);
    }

    @Test
    public void aPartIsChangedInACopy() throws IOException {
        File from = linked("d3d11.dll");
        AgvnWineLinks.own(there("d3d11.dll"));
        assertFalse(AgvnWineLinks.is(there("d3d11.dll")));
        untouched(there("d3d11.dll"));
        untouched(from);
    }

    @Test
    public void aDuplicateHasTheLinksToo() throws IOException {
        File from = linked("d3d9.dll"), copy = tmp.newFolder("home", "xuser-3");
        assertTrue(FileUtils.copy(root, copy));
        File there = new File(copy, ".wine/drive_c/windows/system32/d3d9.dll");
        assertFalse("FileUtils.copy leaves links out", there.exists());
        AgvnWineLinks.duplicate(root, copy);
        assertTrue(AgvnWineLinks.is(there));
        assertTrue(AgvnWineLinks.marked(copy));
        assertEquals(from.getAbsolutePath(), AgvnWineLinks.target(there));
    }

    @Test
    public void aFileOfWinesWrittenLaterIsCounted() throws IOException {
        File from = linked("d3d9.dll");
        linked("dxgi.dll");
        long made = new File(root, AgvnWineLinks.MARK).lastModified();
        for (File f : wine.listFiles()) assertTrue(f.setLastModified(made - 60_000));
        assertEquals("0/2", AgvnWineLinks.changed(root));
        assertTrue(from.setLastModified(made + 60_000));
        assertEquals("1/2", AgvnWineLinks.changed(root));
    }

    @Test
    public void deletingTheEnvironmentKeepsWinesFiles() throws IOException {
        File from = linked("d3d9.dll");
        assertTrue(FileUtils.delete(root));
        untouched(from);
    }
}
