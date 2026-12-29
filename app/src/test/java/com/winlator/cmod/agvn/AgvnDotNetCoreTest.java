/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The two variables a game of .NET 5 or newer gets as it is added, and which games those are. */
public class AgvnDotNetCoreTest {
    private static final String BOTH = "DOTNET_SYSTEM_GLOBALIZATION_USENLS=true DOTNET_EnableWriteXorExecute=0";
    /** As in ilspycmd.exe, Il2CppDumper.exe (net6), UndertaleModCli.exe and one-file Il2CppInspector (net8). */
    private static final String MARK = "8b1202b96a612038727b930214d7a03213f5b9e6efae3318ee3b2dce24b36aae";
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** A 64-bit PE with a .text and a .data section; {@code mark}: with .NET's mark at 0x120 of its .data. */
    private static byte[] pe(boolean mark) {
        int peAt = 0x80, optSize = 0xf0, table = peAt + 24 + optSize;
        ByteBuffer b = ByteBuffer.allocate(0x800).order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, peAt);
        b.put(peAt, (byte) 'P').put(peAt + 1, (byte) 'E');
        b.putShort(peAt + 4, (short) 0x8664).putShort(peAt + 6, (short) 2).putShort(peAt + 20, (short) optSize);
        b.putShort(peAt + 24, (short) 0x20b);
        section(b, table, ".text", 0x1000, 0x400);
        section(b, table + 40, ".data", 0x2000, 0x600);
        for (int i = 0; mark && i < 32; i++)
            b.put(0x600 + 0x120 + i, (byte) Integer.parseInt(MARK.substring(i * 2, i * 2 + 2), 16));
        return b.array();
    }

    private static void section(ByteBuffer b, int at, String name, int va, int raw) {
        byte[] n = name.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < n.length; i++) b.put(at + i, n[i]);
        b.putInt(at + 8, 0x200).putInt(at + 12, va).putInt(at + 16, 0x200).putInt(at + 20, raw);
    }

    private File write(String path, byte[] data) throws IOException {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
        return f;
    }

    @Test
    public void theExeDotNetMakesIsKnownByItsMark() throws IOException {
        File exe = write("mono/Game.exe", pe(true)); // MonoGame or FNA, one-file or with its DLLs beside it
        assertEquals(exe.getParentFile(), AgvnDotNetCore.runtime(exe));
        assertEquals(BOTH, AgvnDotNetCore.env("", exe));
        assertEquals("WINEDLLOVERRIDES=winmm=n,b DXVK_HUD=0 " + BOTH,
                AgvnDotNetCore.env("WINEDLLOVERRIDES=winmm=n,b DXVK_HUD=0", exe));
        assertFalse("it needs no Wine Mono", AgvnWineMono.isDotNet(exe));
    }

    @Test
    public void aGameThatLoadsDotNetItselfIsKnownByItsFolder() throws IOException {
        File godot = write("godot/Game.exe", pe(false));
        write("godot/data_Game_windows_x86_64/coreclr.dll", pe(false));
        assertEquals(BOTH, AgvnDotNetCore.env("", godot));
        File unity = write("unity/Game.exe", pe(false)); // BepInEx 6 in an IL2CPP game
        write("unity/dotnet/coreclr.dll", pe(false));
        assertEquals("dotnet", AgvnDotNetCore.runtime(unity).getName());
        File beside = write("beside/Game.exe", pe(false));
        write("beside/coreclr.dll", pe(false));
        assertEquals(BOTH, AgvnDotNetCore.env("", beside));
    }

    @Test
    public void everyOtherGameKeepsItsVariables() throws IOException {
        File exe = write("other/Game.exe", pe(false));
        write("other/Game_Data/Managed/mscorlib.dll", pe(false)); // Unity's own Mono
        write("other/UnityPlayer.dll", pe(false));
        assertNull(AgvnDotNetCore.runtime(exe));
        assertEquals("WINEDLLOVERRIDES=winhttp=n,b", AgvnDotNetCore.env("WINEDLLOVERRIDES=winhttp=n,b", exe));
        assertEquals("", AgvnDotNetCore.env("", new File(tmp.getRoot(), "gone/Game.exe")));
        assertEquals("", AgvnDotNetCore.env("", write("bat/Game.bat", "start game".getBytes(StandardCharsets.US_ASCII))));
    }

    @Test
    public void theProfilesValuesAndTheGamesOwnIcuStay() throws IOException {
        File exe = write("own/Game.exe", pe(true));
        assertEquals("DOTNET_SYSTEM_GLOBALIZATION_USENLS=false DOTNET_EnableWriteXorExecute=1",
                AgvnDotNetCore.env("DOTNET_SYSTEM_GLOBALIZATION_USENLS=false DOTNET_EnableWriteXorExecute=1", exe));
        write("own/icuuc72.dll", pe(false));
        assertEquals("DOTNET_EnableWriteXorExecute=0", AgvnDotNetCore.env("", exe));
    }

    /** Given as a game is added and by "Về cấu hình gốc", never kept as the profile's (AgvnProfileEnv would take them off). */
    @Test
    public void addingAGameAndGoingBackGiveThem() throws IOException {
        String add = source("AgvnGameImporter"), back = source("AgvnFixApply");
        assertTrue(add.contains("putExtra(\"envVars\", AgvnDotNetCore.env(buildEnvVars(p.env, dlls), new File(c.gameDir, c.exe)))"));
        assertTrue(back.contains("AgvnDotNetCore.env(AgvnGameImporter.buildEnvVars(p.env, dlls), exe)"));
        assertFalse(source("AgvnProfileEnv").contains("AgvnDotNetCore"));
        assertEquals("a profile edited later leaves them", "A=2 " + BOTH, AgvnProfileEnv.apply("A=1 " + BOTH, "A=1", "A=2"));
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java").toPath()),
                StandardCharsets.UTF_8);
    }
}
