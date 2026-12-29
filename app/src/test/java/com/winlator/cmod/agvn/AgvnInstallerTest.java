/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnUnpackedKind.Kind;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** A folder that holds only an installer is told apart from a game, and a game with a setup.exe stays a game. */
public class AgvnInstallerTest {
    private static final String INNO = "name=\"JR.Inno.Setup\"", NSIS = "name=\"Nullsoft.NSIS.exehead\"";
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    /** A program of one section named {@code section} that says {@code text}, {@code packed} bytes behind it. */
    private static byte[] exe(String section, String text, int packed) {
        ByteBuffer b = ByteBuffer.allocate(0x600 + packed).order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, 0x80);
        b.putInt(0x80, 0x4550).putShort(0x84, (short) 0x14c).putShort(0x86, (short) 1).putShort(0x94, (short) 0xe0);
        b.putShort(0x98, (short) 0x10b);
        int table = 0x98 + 0xe0;
        for (int i = 0; i < section.length(); i++) b.put(table + i, (byte) section.charAt(i));
        b.putInt(table + 16, 0x200).putInt(table + 20, 0x400);
        byte[] said = text.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < said.length; i++) b.put(0x480 + i, said[i]);
        return b.array();
    }

    private File dir(String name, Object... files) throws IOException {
        File dir = tmp.newFolder(name);
        for (int i = 0; i < files.length; i++) {
            byte[] data = i + 1 < files.length && files[i + 1] instanceof byte[] ? (byte[]) files[i + 1] : new byte[]{'x'};
            File f = new File(dir, (String) files[i]);
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), data);
            if (i + 1 < files.length && files[i + 1] instanceof byte[]) i++;
        }
        return dir;
    }

    private static String in(File dir) {
        File f = AgvnInstaller.in(dir);
        return f != null ? f.getName() : null;
    }

    @Test
    public void byItsNameOrItsMaker() throws Exception {
        assertEquals("setup.exe", in(dir("a", "setup.exe", "data1.cab", "data1.hdr", "layout.bin")));
        assertEquals("Setup_v1.2.exe", in(dir("b", "Setup_v1.2.exe", "readme.txt")));
        assertEquals("Hoa.msi", in(dir("c", "Hoa.msi")));
        assertEquals("Hoa v1.exe", in(dir("d", "Hoa v1.exe", exe(".rsrc", INNO, 900), "Hoa v1-1.bin")));
        assertEquals("Hoa.exe", in(dir("e", "Hoa.exe", exe(".rsrc", NSIS, 900))));
        assertEquals("Hoa.exe", in(dir("f", "Hoa.exe", exe(".wixburn", "", 0))));
        assertEquals("with what Windows needs beside it", "setup.exe", in(dir("g", "setup.exe", "autorun.exe", "_Redist/tool.exe", "vcredist_2010_x86.exe")));
        assertNull("it can take itself apart, but holds nothing", in(dir("h", "Hoa.exe", exe(".rsrc", INNO, 0))));
        assertNull(in(dir("i", "Hoa.exe", exe(".rsrc", "Hoa", 900))));
        assertNull("no game either", in(dir("j", "unins000.exe", exe(".rsrc", INNO, 900), "vc_redist.x64.exe", exe(".wixburn", "", 9))));
        assertNull(in(dir("k")));
        assertNull("a tool of the game", in(dir("l", "SetupTool.exe")));
    }

    @Test
    public void aGameInOneFileCanStillBeAdded() throws Exception {
        File dir = dir("a", "Hoa.exe", exe(".rsrc", NSIS, 900), "Hoa Setup.exe", exe(".rsrc", NSIS, 900), "setup.exe", exe(".rsrc", NSIS, 900),
                "Mai.exe", exe(".rsrc", INNO, 900), "Lan.exe", exe(".wixburn", NSIS, 900), "Cuc.exe");
        assertTrue(AgvnInstaller.mayRun(new File(dir, "Hoa.exe")));
        for (String sure : new String[]{"setup.exe", "Mai.exe", "Lan.exe", "Cuc.exe"}) assertFalse(sure, AgvnInstaller.mayRun(new File(dir, sure)));
        File alone = dir("b", "Hoa.exe", exe(".rsrc", NSIS, 900), "readme.txt");
        assertEquals("what \"Vẫn thêm\" adds", "Hoa.exe", AgvnGameImporter.load(alone).exe);
    }

    @Test
    public void anotherProgramThereMayBeTheGame() throws Exception {
        assertNull(in(dir("a", "setup.exe", "Hoa.exe")));
        assertNull("below it too", in(dir("b", "Play.exe", exe(".rsrc", NSIS, 900), "bin/hoa.exe")));
        assertEquals("another installer is not", "setup.exe", in(dir("c", "setup.exe", "Patch/setup.exe")));
    }

    private static AgvnGameScanner.Found scan(File dir) {
        return AgvnGameScanner.find(Arrays.asList(new AgvnGameScanner.Root(dir, 4)));
    }

    @Test
    public void theListKeepsItApartFromGames() throws Exception {
        File all = dir("AGVN", "Hoa/setup.exe", "Hoa/data1.cab", "Hoa/ISSetup.dll", "Mai/Mai.exe", exe(".rsrc", INNO, 900), "Mai/Mai-1.bin",
                "Lan/setup.exe", "Lan/Lan.exe", "Lan/Data.wolf", "Cuc/play.exe", "Cuc/data.pak",
                "Dao/setup.exe", "Dao/web/www/index.html", "Dao/web/www/js/rpg_core.js", "Dao/web/package.json");
        AgvnGameScanner.Found found = scan(all);
        assertEquals("a game with a setup.exe is a game, wherever it is", Arrays.asList(new File(all, "Dao/web"), new File(all, "Lan")), found.games);
        assertEquals(Arrays.asList(new File(all, "Cuc")), found.unsure);
        assertEquals("{" + new File(all, "Hoa") + "=" + new File(all, "Hoa/setup.exe") + ", " + new File(all, "Mai") + "="
                + new File(all, "Mai/Mai.exe") + "}", found.installers.toString());
        assertTrue("Download itself, with a setup.exe somebody left there", scan(dir("Download", "setup.exe")).installers.isEmpty());
    }

    @Test
    public void anArchiveOfOneIsNotCalledAPatch() throws Exception {
        AgvnUnpackedKind k = AgvnUnpackedKind.classify(dir("a", "Hoa/Disc 1/Hoa.exe", exe(".rsrc", INNO, 900), "Hoa/Disc 1/Hoa-1.bin", "Hoa/readme.txt"));
        assertEquals(Kind.INSTALLER, k.kind);
        assertEquals("Hoa.exe", k.file.getName());
        assertEquals("what is packed beside a part of Windows is the game", Kind.INNER_ARCHIVE,
                AgvnUnpackedKind.classify(dir("b", "runtime.msi", "game.rar")).kind);
        assertEquals(Kind.GAME, AgvnUnpackedKind.classify(dir("c", "setup.exe", "Game.exe", "Data.wolf")).kind);
        assertEquals(Kind.NOTHING, AgvnUnpackedKind.classify(dir("d", "data/Map001.json", "readme.txt")).kind);
    }

    @Test
    public void aTapOnItExplainsAndOnePickedByHandCanStillBeAdded() throws Exception {
        assertTrue(AgvnGamePlaceTest.read("AgvnUnpackCheck").contains("case INSTALLER:"));
        String missing = AgvnGamePlaceTest.read("AgvnGameMissing");
        assertTrue(missing.contains("AgvnInstaller.words(a, exe)"));
        assertFalse(AgvnGamePlaceTest.read("AgvnImportDialog").contains("AgvnInstaller"));
    }
}
