/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/** Which game cannot read the name of its own folder: an old program, and a letter its code page lacks. */
public class AgvnAnsiPathTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static Set<String> set(String... functions) {
        return new HashSet<>(Arrays.asList(functions));
    }

    /** What the programs of the maintainer's own games import (29/12/2026), of the functions the rule looks at. */
    @Test
    public void anOldProgramIsToldByWhatItImports() {
        assertTrue("a visual novel, Visual C++ 2010", AgvnAnsiPath.old(set("GetCommandLineA", "GetModuleFileNameA",
                "GetModuleFileNameW", "GetCurrentDirectoryA", "CreateFileA", "CreateFileW", "RegisterClassExA", "CreateWindowExA")));
        assertTrue("the same by a newer compiler, whose start reads both", AgvnAnsiPath.old(set("GetCommandLineA",
                "GetCommandLineW", "GetModuleFileNameA", "GetModuleFileNameW", "RegisterClassExA")));
        assertTrue("its runtime in a DLL", AgvnAnsiPath.old(set("_get_narrow_winmain_command_line", "GetModuleFileNameA",
                "RegisterClassA")));
        assertTrue("its window in another file", AgvnAnsiPath.old(set("__getmainargs", "_acmdln", "GetModuleFileNameA")));

        assertFalse("Unity", AgvnAnsiPath.old(set("GetCommandLineA", "GetCommandLineW", "GetModuleFileNameA", "GetModuleFileNameW")));
        assertFalse("a Unicode game that begins the old way", AgvnAnsiPath.old(set("GetCommandLineA", "GetModuleFileNameA",
                "GetModuleFileNameW", "GetCurrentDirectoryW", "RegisterClassExW", "CreateWindowExW")));
        assertFalse("Ren'Py 7, which asks for no folder", AgvnAnsiPath.old(set("__p__acmdln", "LoadLibraryA", "SetDllDirectoryA")));
        assertFalse("a packed one hides it", AgvnAnsiPath.old(set("LoadLibraryA", "GetProcAddress", "ExitProcess")));
        assertFalse("no program", AgvnAnsiPath.old(Collections.emptySet()));
    }

    @Test
    public void aGameThatRanWellKeepsItsPath() {
        Properties fresh = new Properties(), ran = new Properties();
        ran.setProperty(AgvnGoodConfig.HAS_GOOD, "1");
        assertFalse("from its own path until now", AgvnAnsiPath.linked(ran, false));
        assertEquals("and nothing is noted", 1, ran.size());
        assertTrue(AgvnAnsiPath.linked(fresh, false));
        AgvnGoodConfig.setGood(fresh, Collections.singletonMap("screenSize", "1280x720"));
        assertTrue("a good run through the link says nothing of the game's own path", AgvnAnsiPath.linked(fresh, false));
    }

    /** Proton 9 runs a Japanese game in Shift-JIS, Proton 10 build 9 in 1252, where its own folder is "???". */
    @Test
    public void aGoodRunCountsInItsOwnCodePageOnly() {
        String folder = "/storage/emulated/0/ゲーム";
        boolean onNine = AgvnAnsiPath.codePage("ja_JP.UTF-8").newEncoder().canEncode(folder);
        boolean onTen = AgvnAnsiPath.codePage("").newEncoder().canEncode(folder);
        Properties state = new Properties();
        state.setProperty(AgvnGoodConfig.HAS_GOOD, "1"); // played there before the app had the link
        assertFalse("its own path, which it can read", AgvnAnsiPath.linked(state, onNine));
        AgvnGoodConfig.setGood(state, Collections.singletonMap("screenSize", "1280x720"));
        assertFalse(AgvnAnsiPath.linked(state, onNine));
        assertTrue("moved to Proton 10", AgvnAnsiPath.linked(state, onTen));
        assertFalse("and back", AgvnAnsiPath.linked(state, onNine));
    }

    @Test
    public void eachLanguageHasItsLetters() {
        String[][] rows = { // LC_ALL, a name it writes, one it does not
                {"ja_JP.UTF-8", "遊戯 ゲーム", "Trò chơi"}, {"ja_JP", "日本語", "游戏"}, {"zh_CN.UTF-8", "游戏", "Trò chơi"},
                {"zh_SG.UTF-8", "游戏", "게임"}, {"zh_TW.UTF-8", "遊戲", "游戏"}, {"zh_HK.UTF-8", "遊戲", "游戏"},
                {"ko_KR.UTF-8", "게임", "Trò chơi"}, {"ru_RU.UTF-8", "Игра", "ゲーム"}, {"vi_VN.UTF-8", "Đó", "Trò chơi"},
                {"ar_EG.UTF-8", "لعبة", "ゲーム"}, {"en_US.UTF-8", "Café", "Trò chơi"}, {"", "Café", "ゲーム"}, {null, "Café", "游戏"}};
        for (String[] row : rows) {
            assertTrue(row[0] + " " + row[1], AgvnAnsiPath.codePage(row[0]).newEncoder().canEncode(row[1]));
            assertFalse(row[0] + " " + row[2], AgvnAnsiPath.codePage(row[0]).newEncoder().canEncode(row[2]));
        }
    }

    @Test
    public void readsWhatAProgramImports() throws Exception {
        for (int bits : new int[]{32, 64}) {
            File exe = exe(bits, new String[]{"GetModuleFileNameA", "#17", "ExitProcess"}, new String[]{"RegisterClassExA"});
            assertEquals(bits + "-bit", set("GetModuleFileNameA", "ExitProcess", "RegisterClassExA"), AgvnAnsiPath.functions(exe));
            assertTrue(AgvnAnsiPath.old(AgvnAnsiPath.functions(exe)));
            byte[] cut = Arrays.copyOf(Files.readAllBytes(exe.toPath()), 0x410);
            Files.write(exe.toPath(), cut);
            assertEquals("cut short", Collections.emptySet(), AgvnAnsiPath.functions(exe));
        }
        File text = tmp.newFile("game.bat");
        Files.write(text.toPath(), "start game.exe".getBytes(StandardCharsets.US_ASCII));
        assertEquals(Collections.emptySet(), AgvnAnsiPath.functions(text));
        assertEquals(Collections.emptySet(), AgvnAnsiPath.functions(new File(tmp.getRoot(), "none.exe")));
    }

    /**
     * A program that imports the functions of each of {@code dlls} ("#17": by its number), in one section at 0x400 of the
     * file and 0x1000 of its memory. The last DLL's list is given the second way only, as Borland's linker does.
     */
    private File exe(int bits, String[]... dlls) throws IOException {
        int pe = 0x80, optional = bits == 64 ? 0xf0 : 0xe0, dirs = pe + 24 + (bits == 64 ? 112 : 96), size = bits / 8;
        ByteBuffer b = ByteBuffer.allocate(0x1000).order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, pe).put(pe, (byte) 'P').put(pe + 1, (byte) 'E');
        b.putShort(pe + 4, (short) (bits == 64 ? 0x8664 : 0x14c)).putShort(pe + 6, (short) 1).putShort(pe + 20, (short) optional);
        b.putShort(pe + 24, (short) (bits == 64 ? 0x20b : 0x10b)).putInt(dirs + 8, 0x1000).putInt(dirs + 12, 0x100);
        int section = pe + 24 + optional, list = 0x500, text = 0x600;
        b.putInt(section + 8, 0xc00).putInt(section + 12, 0x1000).putInt(section + 16, 0xc00).putInt(section + 20, 0x400);
        for (int i = 0; i < dlls.length; i++) {
            int dll = 0x400 + i * 20;
            b.putInt(dll + (i < dlls.length - 1 ? 0 : 16), list + 0xc00).putInt(dll + 12, 0x1900); // its name is not read
            for (String function : dlls[i]) {
                if (function.startsWith("#")) {
                    b.putInt(list, Integer.parseInt(function.substring(1))).put(list + size - 1, (byte) 0x80);
                } else {
                    b.putInt(list, text + 0xc00);
                    b.position(text + 2); // after its hint
                    b.put(function.getBytes(StandardCharsets.US_ASCII));
                    text = b.position() + 1;
                }
                list += size;
            }
            list += size; // the zero that ends the list
        }
        File exe = tmp.newFile("game" + bits + ".exe");
        Files.write(exe.toPath(), b.array());
        return exe;
    }
}
