/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

public class AgvnSessionLogTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void unityLogsComeFromTheWindowsUserFolder() throws Exception {
        File game = tmp.newFolder("game"), profile = tmp.newFolder("xuser");
        File exe = new File(game, "WithTheDevilishHer.exe");
        new File(game, "WithTheDevilishHer_Data").mkdirs();
        Files.write(new File(game, "WithTheDevilishHer_Data/app.info").toPath(), "Studio\nWith The Devilish Her".getBytes(StandardCharsets.UTF_8));
        List<File> logs = AgvnEngineLogs.candidates(exe, game, "UNITY", profile);
        File dir = new File(profile, "AppData/LocalLow/Studio/With The Devilish Her");
        assertTrue(logs.contains(new File(dir, "Player.log")));
        assertTrue(logs.contains(new File(dir, "Player-prev.log")));
        assertTrue("DxLib's Log.txt is always looked for", logs.contains(new File(game, "Log.txt")));
    }

    @Test
    public void renpyAndDxLibLogsSitNextToTheExe() throws Exception {
        File game = tmp.newFolder("vn");
        List<File> logs = AgvnEngineLogs.candidates(new File(game, "Game.exe"), game, "RENPY", tmp.getRoot());
        assertTrue(logs.contains(new File(game, "traceback.txt")));
        assertTrue(logs.contains(new File(game, "log.txt")));
    }

    @Test
    public void dxvkOneLogsSitNextToTheExe() throws Exception {
        // Rj01608199, 16/10/2026: DXVK 1.10.3 left Game_d3d10.log, Game_d3d11.log and Game_dxgi.log in the game folder
        File game = tmp.newFolder("rj");
        List<File> logs = AgvnEngineLogs.candidates(new File(game, "Game.EXE"), game, "", tmp.getRoot());
        for (String name : new String[]{"Game_dxgi.log", "Game_d3d11.log", "Game_d3d10.log", "Game_d3d9.log"}) {
            assertTrue(name, logs.contains(new File(game, name)));
        }
    }

    @Test
    public void aGamesOwnLogsBesideItsExeComeToo() throws Exception {
        // The Agnietta (cocos2d-x), 17/10/2026: it closed by itself, and its action_log.txt and thread.log stayed behind
        File game = tmp.newFolder("agnietta");
        for (String name : new String[]{"action_log.txt", "thread.log", "Game_d3d11.log", "LOG.TXT", "readme.txt", "changelog.txt"}) {
            Files.write(new File(game, name).toPath(), "x".getBytes(StandardCharsets.UTF_8));
        }
        List<File> logs = AgvnEngineLogs.candidates(new File(game, "Game.exe"), game, "UNKNOWN", tmp.getRoot());
        assertTrue(logs.contains(new File(game, "action_log.txt")));
        assertTrue(logs.contains(new File(game, "thread.log")));
        assertFalse(logs.contains(new File(game, "readme.txt")));
        assertFalse("a game's notes", logs.contains(new File(game, "changelog.txt")));
        int d3d11 = 0;
        for (File f : logs) if (f.getName().equals("Game_d3d11.log")) d3d11++;
        assertEquals("a name already looked for is not listed twice", 1, d3d11);
        assertTrue("DxLib's log as it is named on disk", logs.contains(new File(game, "LOG.TXT"))
                || logs.contains(new File(game, "Log.txt")) && new File(game, "Log.txt").isFile());
    }

    @Test
    public void bigLogsKeepTheirStartAndEnd() throws Exception {
        File small = tmp.newFile("small.log");
        Files.write(small.toPath(), "short".getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AgvnEngineLogs.copyShortened(small, out);
        assertEquals("short", out.toString("UTF-8"));

        File big = tmp.newFile("big.log");
        byte[] data = new byte[(int) AgvnEngineLogs.MAX_BYTES + 5000];
        Arrays.fill(data, (byte) 'x');
        data[0] = 'S';
        data[data.length - 1] = 'E';
        Files.write(big.toPath(), data);
        out.reset();
        AgvnEngineLogs.copyShortened(big, out);
        String copied = out.toString("UTF-8");
        assertTrue(copied.startsWith("S"));
        assertTrue(copied.endsWith("E"));
        assertTrue(copied.contains("bỏ bớt 5000 byte"));
        assertTrue(out.size() < AgvnEngineLogs.MAX_BYTES + 200);
    }

    @Test
    public void notesNameTheLogsAndAPlayersSwipe() throws Exception {
        File roaming = tmp.newFolder("Roaming"), godot = new File(roaming, "PartyMe/logs/godot.log");
        assertTrue(godot.getParentFile().mkdirs());
        Files.write(godot.toPath(), "Godot Engine v4.3.stable.official".getBytes(StandardCharsets.UTF_8));
        String notes = "start=1\ngame=Rebirth Pub\nlog=/g/Player.log\nlogscan=" + roaming.getPath() + "\n";
        assertEquals(Arrays.asList(new File("/g/Player.log"), godot), AgvnSessionNotes.engineLogs(notes, 0));
        assertFalse(AgvnSessionNotes.removedByPlayer(notes));
        // swiped away from the recent apps: AGVN ends itself (SIGKILL), and nothing is asked about it
        assertTrue(AgvnSessionNotes.removedByPlayer(notes + AgvnSessionNotes.REMOVED + "=1791035699000\n"));
    }

    @Test
    public void onlyGraphicsAndWineVariablesAreKept() {
        EnvVars env = new EnvVars("WRAPPER_EMULATE_BCN=0 HOME=/home/xuser DXVK_HUD=fps WINEDEBUG=-all PATH=/usr/bin");
        assertEquals("DXVK_HUD=fps\nWINEDEBUG=-all\nWRAPPER_EMULATE_BCN=0\n", AgvnSessionLog.graphicsEnv(env));
    }

    @Test
    public void theLaunchIsWrittenAsWineGotIt() {
        // an Electron game, 26/10/2026: did --disable-gpu and ELECTRON_ENABLE_LOGGING=1 reach Wine?
        EnvVars env = new EnvVars("ELECTRON_ENABLE_LOGGING=1 WINEDEBUG=-all");
        String note = AgvnLaunchNote.text(env, "WINEDEBUG=-all", "ELECTRON_ENABLE_LOGGING=1 NO_SUCH=1", null, " --disable-gpu ",
                "wine explorer /desktop=shell,1280x720 winhandler.exe /dir F:\\Game \"Game.exe\" --disable-gpu");
        assertTrue(note, note.contains("\nELECTRON_ENABLE_LOGGING=1\nNO_SUCH=(Wine không nhận)\nWINEDEBUG=-all\n"));
        assertTrue(note, note.contains("# agvn-profile.json (env, dllOverrides) cho game: (không có)\n"));
        assertTrue(note, note.contains("# Tham số chạy của game (Cài đặt game): --disable-gpu\n"));
        assertTrue(note, note.endsWith("\"Game.exe\" --disable-gpu\n"));
        String none = AgvnLaunchNote.text(env, "", null, "", "", null);
        assertTrue(none, none.contains("(không có)\n# agvn-profile.json đã đọc lúc mở game: (game không có tệp hồ sơ)\n"
                + "# agvn-profile.json (env, dllOverrides) cho game: (không có)\n"
                + "# Tham số chạy của game (Cài đặt game): (không có)\n# Lệnh chạy Wine: ?\n"));
    }

    @Test
    public void theProfileReadAndWhyItsEnvWasRefusedAreWritten() throws Exception {
        // Wizard School Exchange Student, 01/12/2026: an env value with a Windows path was refused for its backslashes
        // and moi-truong.txt said only "(không có)", so the game's maker took the profile for one the app never read
        String json = "{\"schemaVersion\":1,\"name\":\"Wizard School Exchange Student Player\",\"env\":"
                + "{\"AGVN_WSES_KIEM\":\"F:\\\\AGVN\\\\WIZARD-SCHOOL-EXCHANGE-STUDENT-AGVN-PLAYER\\\\_kiem\"}}";
        AgvnProfile p = AgvnProfile.parse(json);
        AgvnProfileValidator.checkEnv(p); // a Windows path is taken now
        String given = AgvnProfileEnv.given(p);
        assertEquals("AGVN_WSES_KIEM=F:\\AGVN\\WIZARD-SCHOOL-EXCHANGE-STUDENT-AGVN-PLAYER\\_kiem", given);
        assertEquals("as Wine gets it", "F:\\AGVN\\WIZARD-SCHOOL-EXCHANGE-STUDENT-AGVN-PLAYER\\_kiem",
                new EnvVars(AgvnProfileEnv.apply("", "", given)).get("AGVN_WSES_KIEM"));
        p.env.put("TWO", "a b"); // a space would start another variable
        String why = null;
        try {
            AgvnProfileValidator.checkEnv(p);
        } catch (AgvnProfileException e) {
            why = e.getMessage();
        }
        assertTrue(why, why != null && why.contains("TWO") && why.contains("không có dấu cách"));
        String note = AgvnLaunchNote.text(new EnvVars(""), "", "", "", "", "wine explorer",
                "/sdcard/AGVN-Player/profiles/Wizard/agvn-profile.json", why);
        assertTrue(note, note.contains("# agvn-profile.json đã đọc lúc mở game: /sdcard/AGVN-Player/profiles/Wizard/"
                + "agvn-profile.json\n# agvn-profile.json (env, dllOverrides) cho game: KHÔNG ÁP ĐƯỢC: "
                + "Biến môi trường"));
    }

    @Test
    public void theProfilesVariablesAreMarked() {
        // a .NET game, 07/11/2026: did the profile's WINEDEBUG and {"mlang": "d"} reach Wine?
        EnvVars env = new EnvVars("WINEDEBUG=-all,err+module,+seh WINEDLLOVERRIDES=mlang=d;winmm=n,b");
        String note = AgvnLaunchNote.text(env, "WINEDEBUG=-all", "WINEDEBUG=-all,err+module,+seh WINEDLLOVERRIDES=mlang=d",
                "WINEDLLOVERRIDES=mlang=d WINEDEBUG=-all,err+module,+seh", "", "wine explorer");
        assertTrue(note, note.contains("\nWINEDEBUG=-all,err+module,+seh   <- agvn-profile.json: -all,err+module,+seh\n"));
        assertTrue(note, note.contains("\nWINEDLLOVERRIDES=mlang=d;winmm=n,b   <- agvn-profile.json: mlang=d\n"));
        assertTrue(note, note.contains("# agvn-profile.json (env, dllOverrides) cho game: WINEDLLOVERRIDES=mlang=d "
                + "WINEDEBUG=-all,err+module,+seh\n"));
    }

    @Test
    public void keepsTheFiveNewestSessions() throws Exception {
        File gameLogs = tmp.newFolder("logs");
        for (int i = 1; i <= 7; i++) new File(gameLogs, "2026100" + i + "-120000").mkdirs();
        AgvnLogFolders.prune(gameLogs);
        String[] left = gameLogs.list();
        Arrays.sort(left);
        assertArrayEquals(new String[]{"20261003-120000", "20261004-120000", "20261005-120000", "20261006-120000", "20261007-120000"}, left);
        assertEquals("A_B_ C", AgvnLogFolders.safeName("A/B: C"));
        assertEquals("game", AgvnLogFolders.safeName("  "));
    }
}
