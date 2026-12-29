/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** An exe that starts with a protection layer the app cannot run is told by the one DLL it loads. */
public class AgvnGuardedTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    /** A 64-bit exe of one section (RVA 0x1000, file 0x400) whose import table names {@code dll}. */
    private File exe(String name, String dll) throws Exception {
        int pe = 0x80, opt = 0xf0, table = pe + 24 + opt;
        ByteBuffer b = ByteBuffer.allocate(0x800).order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, pe);
        b.put(pe, (byte) 'P').put(pe + 1, (byte) 'E');
        b.putShort(pe + 4, (short) 0x8664).putShort(pe + 6, (short) 1).putShort(pe + 20, (short) opt);
        b.putShort(pe + 24, (short) 0x20b).putInt(pe + 24 + 108, 16);
        b.putInt(pe + 24 + 112 + 8, 0x1000).putInt(pe + 24 + 112 + 12, 40); // the import directory
        b.putInt(table + 8, 0x400).putInt(table + 12, 0x1000).putInt(table + 16, 0x400).putInt(table + 20, 0x400);
        b.putInt(0x400 + 12, 0x1100);
        byte[] text = dll.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < text.length; i++) b.put(0x500 + i, text[i]);
        File f = tmp.newFile(name);
        Files.write(f.toPath(), b.array());
        return f;
    }

    @Test
    public void theLayerIsReadFromTheExe() throws Exception {
        assertEquals("gpshell.dll", AgvnGuarded.layer(exe("a.exe", "gpShell.dll")));
        assertEquals("gphackerproc.dll", AgvnGuarded.layer(exe("b.exe", "gpHackerProc.dll")));
        assertNull("a plain Unity game", AgvnGuarded.layer(exe("c.exe", "UnityPlayer.dll")));
        assertNull("no program", AgvnGuarded.layer(tmp.newFile("d.exe")));
        assertNull("not there", AgvnGuarded.layer(new File(tmp.getRoot(), "none.exe")));
    }

    @Test
    public void tuSuaLoiSaysWhyInsteadOfFixesThatCannotHelp() throws Exception {
        AgvnDoctorTest.load();
        AgvnEvidence ev = new AgvnEvidence(); // a black screen, left by the player after a minute
        ev.playerQuit = true;
        ev.seconds = 68;
        ev.guarded = true;
        ev.params.put("layer", "gpshell.dll");
        AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
        assertEquals("guarded", f.id());
        assertEquals(Arrays.asList("send-logs"), f.fixes());
        assertEquals("File chạy của game mở gpshell.dll trước", f.cause().split(",")[0]);

        ev.crashed = true; // Wine told the fault, which reads like a 32-bit emulator's
        ev.lines.add("=>0 0x0000007fe6b2e820 in ntdll (+0xce820) (0x0000000000000000)");
        assertEquals("guarded", AgvnDoctorTest.catalog.find(ev).id());
        ev.started = true; // it got past its layer and crashed later: a crash like any other
        assertEquals("crash", AgvnDoctorTest.catalog.find(ev).id());
        ev.started = false;
        ev.guarded = false;
        assertEquals("crash", AgvnDoctorTest.catalog.find(ev).id());
    }

    /** /proc/PID/stat of every process was left open at each look at the game's processes, until Java cleaned up. */
    @Test
    public void everyFileOfProcIsClosed() throws Exception {
        String source = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/core/ProcessHelper.java").toPath()),
                StandardCharsets.UTF_8);
        for (String line : source.split("\\R")) if (line.contains("new FileInputStream(")) {
            int at = source.indexOf(line);
            assertEquals(line.trim(), true, source.substring(Math.max(0, at - 160), at + line.length()).contains("try ("));
        }
    }
}
