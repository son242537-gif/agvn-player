/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** MFC, OpenAL and PhysX out of the installer in the game's folder (AgvnRuntimeFiles and what it is made of). */
public class AgvnRuntimeFilesTest {
    private static final int X86 = 0x14c, X64 = 0x8664;
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void onlyTheThreeLibrariesNoWineBrings() {
        for (String dll : new String[]{"MFC100.dll", "mfc140u.dll", "mfc42.dll", "mfcm90u.dll", "mfc110ENU.dll"})
            assertEquals(dll, AgvnRuntimeKind.MFC, AgvnRuntimeKind.of(dll));
        assertEquals(AgvnRuntimeKind.OPENAL, AgvnRuntimeKind.of("OpenAL32.dll"));
        assertEquals(AgvnRuntimeKind.PHYSX, AgvnRuntimeKind.of("PhysXLoader64.dll"));
        for (String dll : new String[]{"MSVCP140.dll", "d3dx9_43.dll", "fmod.dll", "PhysX3_x64.dll", "mfc100ud.dll"})
            assertNull(dll, AgvnRuntimeKind.of(dll));
        assertTrue(AgvnRuntimeKind.MFC.goesWith("mfc100.dll", "MFC100u.dll"));
        assertFalse("of another Visual C++", AgvnRuntimeKind.MFC.goesWith("mfc90u.dll", "mfc100u.dll"));
        assertFalse(AgvnRuntimeKind.MFC.goesWith("msvcr100.dll", "mfc100u.dll"));
        assertTrue(AgvnRuntimeKind.OPENAL.goesWith("wrap_oal.dll", "OpenAL32.dll"));
    }

    @Test
    public void aMovedGameKeepsTheListOfWhatTheAppWrote() throws IOException {
        File old = tmp.newFolder("Old"), now = new File(tmp.getRoot(), "New"), was = tmp.newFolder("kept"), kept = new File(tmp.getRoot(), "kept2");
        file(was, "mfc100.dll", new byte[]{1, 2, 3});
        AgvnRuntimeKept.put(was, old);
        assertTrue(old.renameTo(now));
        AgvnRuntimeKept.moved(was, kept, old, now);
        assertFalse(was.exists());
        AgvnRuntimeKept.takeAway(kept);
        assertFalse("the app's own goes from the new place", new File(now, "mfc100.dll").exists());
    }

    @Test
    public void anUpdatedGameKeepsItsDllsAndFonts() {
        assertTrue(Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).containsAll(Arrays.asList(AgvnRuntimeFiles.EXTRA, AgvnFontConfig.EXTRA)));
    }

    @Test
    public void theInstallerIsFoundByItsNameAndVersion() throws IOException {
        File game = tmp.newFolder("Game");
        File x86 = file(game, "_CommonRedist/vcredist/2010/vcredist_x86.exe", exe(9));
        File ten = file(game, "Redist/VCRedist 2010 (x86).exe", exe(10));
        File x64 = file(game, "Engine/Extras/Redist/en-us/vc_redist.x64.exe", exe(14));
        file(game, "Engine/Extras/Redist/en-us/vc_redist.arm64.exe", exe(14));
        file(game, "vcredist.txt", new byte[9]);
        File old = file(game, "Support/vcredist_x86.exe", exe(6)); // 2005's own version says nothing
        File oal = file(game, "Support/oalinst.exe", exe(1));
        assertEquals(Arrays.asList(ten, old), AgvnRuntimeKind.MFC.installers(game, "MFC100.dll", false));
        assertEquals(Arrays.asList(old, x86), AgvnRuntimeKind.MFC.installers(game, "mfc90u.dll", false));
        assertEquals(Collections.singletonList(x64), AgvnRuntimeKind.MFC.installers(game, "mfc140u.dll", true));
        assertEquals(Collections.singletonList(oal), AgvnRuntimeKind.OPENAL.installers(game, "openal32.dll", true));
        assertTrue(AgvnRuntimeKind.PHYSX.installers(game, "physxloader.dll", false).isEmpty());
        assertTrue(AgvnRuntimeKind.MFC.installers(new File(game, "none"), "mfc90.dll", false).isEmpty());
    }

    @Test
    public void onlyForTheProgramTheGameStarts() {
        String line = "0024:err:module:import_dll Library MFC100.dll (which is needed by L\"D:\\\\Game\\\\%s\") not found";
        assertTrue(AgvnRuntimeFiles.neededHere(Collections.singletonList(String.format(line, "Game.exe")), "MFC100.dll", "game.exe"));
        assertTrue(AgvnRuntimeFiles.neededHere(Collections.singletonList(String.format(line, "bin\\\\sound.dll")), "MFC100.dll", "game.exe"));
        assertFalse(AgvnRuntimeFiles.neededHere(Collections.singletonList(String.format(line, "tool\\\\setup.exe")), "MFC100.dll", "game.exe"));
        assertEquals("mfc100.dll", AgvnRuntimeFiles.with("", "mfc100.dll"));
        assertEquals("mfc100.dll,openal32.dll", AgvnRuntimeFiles.with("mfc100.dll", "openal32.dll"));
        assertEquals("mfc100.dll", AgvnRuntimeFiles.with("mfc100.dll", "mfc100.dll"));
        assertTrue("goes back with the others", AgvnRepair.keys().contains(AgvnRuntimeFiles.EXTRA));
        for (AgvnRuntimeKind kind : AgvnRuntimeKind.values())
            assertFalse(kind.fix, AgvnFixes.fits(kind.fix, AgvnHtmlGame.RUNNER_HTML));
    }

    @Test
    public void aDllTellsItsOwnNameAndVersion() throws IOException {
        File dll = file(tmp.getRoot(), "F_CENTRAL_mfc100_x86", dll("MFC100.dll", X86, 10));
        assertEquals("mfc100.dll", AgvnPeName.dll(dll, X86));
        assertEquals("a 64-bit game cannot load it", "", AgvnPeName.dll(dll, X64));
        assertEquals(10, AgvnPeName.major(dll));
        assertEquals("a program", "", AgvnPeName.dll(file(tmp.getRoot(), "a.exe", exe(10)), X86));
        byte[] cut = Arrays.copyOf(dll("MFC100.dll", X86, 10), 1500);
        assertEquals("cut short", "", AgvnPeName.dll(file(tmp.getRoot(), "cut", cut), X86));
        assertEquals("", AgvnPeName.dll(file(tmp.getRoot(), "text", new byte[2000]), X86));
        assertEquals(0, AgvnPeName.major(new File(tmp.getRoot(), "none")));
    }

    @Test
    public void besideTheExeAndAwayAgain() throws IOException {
        File found = file(tmp.getRoot(), "w/F_CENTRAL_mfc100_x86", dll("mfc100.dll", X86, 10));
        File own = file(tmp.getRoot(), "w/x", dll("mfc100u.dll", X86, 10));
        Map<String, File> files = new java.util.HashMap<>();
        files.put("mfc100u.dll", own);
        File kept = new File(tmp.getRoot(), "kept"), game = tmp.newFolder("G");
        assertFalse("not the one the game asked for", AgvnRuntimeKept.keep(files, "mfc100.dll", kept));
        assertFalse(kept.exists());
        files.put("mfc100.dll", found);
        assertTrue(AgvnRuntimeKept.keep(files, "mfc100.dll", kept));
        file(game, "mfc100u.dll", new byte[]{1, 2, 3}); // the game's own
        AgvnRuntimeKept.put(kept, game);
        assertArrayEquals(dll("mfc100.dll", X86, 10), Files.readAllBytes(new File(game, "mfc100.dll").toPath()));
        assertEquals("never replaced", 3, new File(game, "mfc100u.dll").length());
        AgvnRuntimeKept.takeAway(kept);
        assertArrayEquals(new String[]{"mfc100u.dll"}, game.list());
        assertFalse(kept.exists());
    }

    @Test
    public void aFileOfTheGameStaysThoughItIsTheVerySame() throws IOException {
        byte[] same = dll("mfc100u.dll", X86, 10);
        Map<String, File> files = new java.util.HashMap<>();
        files.put("mfc100.dll", file(tmp.getRoot(), "w/a", dll("mfc100.dll", X86, 10)));
        files.put("mfc100u.dll", file(tmp.getRoot(), "w/b", same));
        File kept = new File(tmp.getRoot(), "kept"), game = tmp.newFolder("G");
        assertTrue(AgvnRuntimeKept.keep(files, "mfc100.dll", kept));
        file(game, "mfc100u.dll", same);
        AgvnRuntimeKept.put(kept, game);
        String again = AgvnRuntimeKept.put(kept, game); // every start
        assertTrue(again, again.endsWith("[mfc100.dll], game có sẵn: [mfc100u.dll]"));
        assertFalse("the list is no DLL", new File(game, AgvnRuntimeKept.WRITTEN).exists());
        AgvnRuntimeKept.takeAway(kept);
        assertArrayEquals(new String[]{"mfc100u.dll"}, game.list());
        assertArrayEquals(same, Files.readAllBytes(new File(game, "mfc100u.dll").toPath()));

        assertTrue(AgvnRuntimeKept.keep(files, "mfc100.dll", kept));
        AgvnRuntimeKept.put(kept, game);
        file(game, "mfc100.dll", new byte[]{1, 2, 3}); // an update of the game brought its own since
        AgvnRuntimeKept.takeAway(kept);
        assertEquals(3, new File(game, "mfc100.dll").length());
    }

    @Test
    public void theCopiesGoWithTheLastEntryOfTheFolder() throws IOException {
        File kept = tmp.newFolder("kept"), game = tmp.newFolder("G"), other = tmp.newFolder("H");
        file(kept, "mfc100.dll", new byte[9]);
        file(game, "mfc100.dll", new byte[9]);
        AgvnRuntimeKept.forget(kept, game, Arrays.asList(other, null, new File(game.getPath())));
        assertTrue("another entry of the same folder", new File(kept, "mfc100.dll").isFile());
        AgvnRuntimeKept.forget(kept, game, Arrays.asList(other, null));
        assertFalse(kept.exists());
        assertTrue("the game's folder stays as it is", new File(game, "mfc100.dll").isFile());
    }

    /** As Visual C++ 2012 and newer are made: a first cabinet of texts, a second whose files are cabinets again. */
    @Test
    public void outOfTheSecondCabinetOfAnInstaller() throws Exception {
        assumeTrue("no 7-Zip on this machine", Agvn7zzHost.program() != null);
        byte[] libraries = cabinet("mfc140.dll_amd64", dll("mfc140.dll", X64, 14), "mfc140u.dll_amd64",
                dll("mfc140u.dll", X64, 14), "mfc140.dll_arm64", dll("mfc140.dll", 0xaa64, 15), "vcomp140.dll_amd64",
                dll("vcomp140.dll", X64, 14));
        ByteArrayOutputStream exe = new ByteArrayOutputStream();
        exe.write(exe(14));
        exe.write(cabinet("u0", new byte[3000]));
        exe.write("MSCF is not always a cabinet".getBytes(StandardCharsets.US_ASCII));
        exe.write(cabinet("a0", new byte[2000], "a1", libraries));
        File installer = file(tmp.getRoot(), "vc_redist.x64.exe", exe.toByteArray());
        Map<String, File> found = new AgvnInstallerFiles(Agvn7zzHost.program(), tmp.newFolder(), X64,
                name -> AgvnRuntimeKind.MFC.goesWith(name, "mfc140u.dll")).take(installer);
        assertEquals(new java.util.TreeSet<>(Arrays.asList("mfc140.dll", "mfc140u.dll")), new java.util.TreeSet<>(found.keySet()));
        assertArrayEquals(dll("mfc140.dll", X64, 14), Files.readAllBytes(found.get("mfc140.dll").toPath()));
        assertTrue("a 32-bit game's", new AgvnInstallerFiles(Agvn7zzHost.program(), tmp.newFolder(), X86, name -> true)
                .take(installer).isEmpty());
    }

    @Test
    public void theDoctorOffersThemForAMissingDll() throws IOException {
        AgvnDoctorTest.load();
        List<String> fixes = AgvnDoctorTest.catalog.byId("missing-dll").fixes;
        for (AgvnRuntimeKind kind : AgvnRuntimeKind.values()) {
            assertTrue(kind.fix, fixes.indexOf(kind.fix) >= 0 && fixes.indexOf(kind.fix) < fixes.indexOf("send-logs"));
            assertEquals(kind, AgvnRuntimeKind.byFix(kind.fix));
        }
    }

    static File file(File dir, String path, byte[] data) throws IOException {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
        return f;
    }

    private static byte[] exe(int major) {
        return dll(null, X86, major);
    }

    /** A PE file of one section, with a version and, for a DLL, its name in the export table; no name: a program. */
    private static byte[] dll(String name, int machine, int major) {
        boolean plus = machine != X86;
        int dirs = plus ? 112 : 96, optional = dirs + 128, rva = 0x1000, raw = 0x400;
        ByteBuffer b = ByteBuffer.allocate(0x800).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort(0, (short) 0x5a4d).putInt(0x3c, 0x40).putInt(0x40, 0x4550);
        b.putShort(0x44, (short) machine).putShort(0x46, (short) 1).putShort(0x54, (short) optional);
        b.putShort(0x56, (short) (name != null ? 0x2002 : 0x0002)).putShort(0x58, (short) (plus ? 0x20b : 0x10b));
        if (name != null) {
            b.putInt(0x58 + dirs, rva).putInt(0x58 + dirs + 4, 40);
            b.putInt(raw + 12, rva + 64);
            for (int i = 0; i < name.length(); i++) b.put(raw + 64 + i, (byte) name.charAt(i));
        }
        b.putInt(0x58 + dirs + 16, rva + 0x100).putInt(0x58 + dirs + 20, 0x100);
        b.putInt(raw + 0x120, 0xfeef04bd).putInt(raw + 0x128, major << 16);
        int section = 0x58 + optional;
        b.putInt(section + 8, 0x400).putInt(section + 12, rva).putInt(section + 16, 0x400).putInt(section + 20, raw);
        return b.array();
    }

    /** A cabinet that stores its files as they are: name, bytes, name, bytes... */
    private static byte[] cabinet(Object... files) throws IOException {
        ByteArrayOutputStream names = new ByteArrayOutputStream(), all = new ByteArrayOutputStream();
        for (int i = 0; i < files.length; i += 2) {
            byte[] data = (byte[]) files[i + 1];
            ByteBuffer entry = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
            entry.putInt(data.length).putInt(all.size()).putShort((short) 0).putShort((short) 0x5a21).putShort((short) 0)
                    .putShort((short) 0x20);
            names.write(entry.array());
            names.write((files[i] + "\0").getBytes(StandardCharsets.US_ASCII));
            all.write(data);
        }
        byte[] data = all.toByteArray();
        ByteArrayOutputStream blocks = new ByteArrayOutputStream();
        int count = 0, dataAt = 36 + 8 + names.size();
        for (int at = 0; at < data.length; at += 0x8000, count++) {
            int n = Math.min(0x8000, data.length - at);
            blocks.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(0).putShort((short) n).putShort((short) n).array());
            blocks.write(data, at, n);
        }
        ByteBuffer head = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        head.put("MSCF".getBytes(StandardCharsets.US_ASCII)).putInt(0).putInt(dataAt + blocks.size()).putInt(0).putInt(44)
                .putInt(0).put((byte) 3).put((byte) 1).putShort((short) 1).putShort((short) (files.length / 2))
                .putShort((short) 0).putShort((short) 0).putShort((short) 0).putInt(dataAt).putShort((short) count).putShort((short) 0);
        names.write(blocks.toByteArray());
        return ByteBuffer.allocate(44 + names.size()).put(head.array()).put(names.toByteArray()).array();
    }
}
