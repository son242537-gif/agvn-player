/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A profile with a wrong entry loses that entry, not the rest of it nor the game (T23). */
public class AgvnProfileMendTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String RIGHT = "\"schemaVersion\":1,\"name\":\"My Game\",\"resolution\":\"1280x720\",\"fpsLimit\":30";

    private final Map<String, String> wrong = new LinkedHashMap<>();

    private File game() throws Exception {
        File dir = tmp.newFolder("My-Game");
        assertTrue(new File(dir, "Game.exe").createNewFile());
        return dir;
    }

    /** The profile RIGHT with {@code entry} beside it, checked by all the rules. */
    private AgvnProfile with(File dir, String entry) throws Exception {
        wrong.clear();
        AgvnProfile p = AgvnProfileMend.read("{" + RIGHT + "," + entry + "}", dir, wrong);
        AgvnProfileValidator.validate(p, dir);
        assertEquals(entry, "My Game", p.name);
        assertEquals(entry, 30, p.getFpsLimit());
        return p;
    }

    @Test
    public void aRightProfileIsReadAsItIs() throws Exception {
        File dir = game();
        String json = "{" + RIGHT + ",\"exe\":\"Game.exe\",\"args\":[\"-dx11\"],\"env\":{\"A\":\"1\"},\"dllOverrides\":{\"winmm\":\"n,b\"},"
                + "\"settings\":{\"dxwrapper\":\"dxvk\"},\"controls\":\"rpg\",\"locale\":\"ja_JP\",\"runner\":\"wine\","
                + "\"weakDevice\":{\"fpsLimit\":24},\"ueEngineIni\":{\"SystemSettings\":{\"r.X\":\"1\"}},\"note\":\"any other word\"}";
        assertEquals(AgvnProfile.parse(json).toJson(), AgvnProfileMend.read(json, dir, wrong).toJson());
        assertTrue(wrong.toString(), wrong.isEmpty());
    }

    @Test
    public void eachKindOfWrongEntryIsLeftOutAlone() throws Exception {
        File dir = game();
        String[][] entries = { // the entry, what is named of it
                {"\"texturePool\":8192", "texturePool"}, {"\"texturePool\":\"much\"", "texturePool"},
                {"\"weakDevice\":{\"resolution\":\"1x1\"}", "weakDevice"}, {"\"controls\":\"gamepad\"", "controls"},
                {"\"controls\":\"keys.icp\"", "controls"}, {"\"runner\":\"dosbox\"", "runner"},
                {"\"locale\":\"Japanese\"", "locale"}, {"\"exe\":\"Other.exe\"", "exe"}, {"\"exe\":\"../x.exe\"", "exe"},
                {"\"env\":7", "env"}, {"\"env\":{\"A B\":\"1\"}", "env"}, {"\"args\":\"-dx11\"", "args"},
                {"\"settings\":{\"graphicsDriver\":\"x\"}", "settings"}, {"\"dllOverrides\":{\"winmm\":\"x\"}", "dllOverrides"},
                {"\"ueEngineIni\":{\"[Evil]\":{\"a\":\"b\"}}", "ueEngineIni"}, {"\"simulatedTouchscreen\":{}", "simulatedTouchscreen"}};
        for (String[] e : entries) {
            with(dir, e[0]);
            assertEquals(e[0], Collections.singleton(e[1]), wrong.keySet());
            assertFalse(e[0], wrong.get(e[1]).isEmpty());
        }
        assertNull("the game's own exe is found instead", with(dir, "\"exe\":\"Other.exe\"").exe);
        wrong.clear();
        assertEquals("a profile for a newer app: what this one knows of it", 30,
                AgvnProfileMend.read("{\"schemaVersion\":2,\"name\":\"G\",\"fpsLimit\":30}", dir, wrong).getFpsLimit());
        assertTrue(wrong.containsKey("schemaVersion"));
    }

    @Test
    public void insideAnEntryTheRightOnesStay() throws Exception {
        File dir = game();
        assertEquals("{A=1, C=3}", with(dir, "\"env\":{\"A\":\"1\",\"B\":\"x y\",\"C\":\"3\"}").env.toString());
        assertEquals("[env.B]", wrong.keySet().toString());
        AgvnProfile p = with(dir, "\"weakDevice\":{\"resolution\":\"854x480\",\"fpsLimit\":5}");
        assertEquals("854x480", p.weakDevice.resolution);
        assertNull(p.weakDevice.fpsLimit);
        p = with(dir, "\"ueEngineIni\":{\"[Evil]\":{\"a\":\"b\"},\"SystemSettings\":{\"r.X\":\"1\",\"r.Y\":\"a b\"}}");
        assertEquals("{SystemSettings={r.X=1}}", p.ueEngineIni.toString());
        assertEquals("[ueEngineIni.[Evil], ueEngineIni.SystemSettings.r.Y]", wrong.keySet().toString());
        // an option goes with its wrong value, or it would take the next argument for it
        assertEquals("[-dx11, -windowed]", with(dir, "\"args\":[\"-dx11\",\"-logFile\",\"C:\\\\My Games\\\\log.txt\",\"-windowed\"]").args.toString());
        assertEquals("[args -logFile C:\\My Games\\log.txt]", wrong.keySet().toString());
        assertEquals("[-dx11]", with(dir, "\"args\":[\"-dx11\",\"-x;y\"]").args.toString());
    }

    @Test
    public void aNameIsNeverWhatKeepsAGameOut() throws Exception {
        File dir = game();
        assertEquals("the folder's", "My Game", AgvnProfileMend.read("{\"fpsLimit\":30}", dir, wrong).name);
        String name = new String(new char[90]).replace('\0', 'x');
        AgvnProfile p = AgvnProfileMend.read("{\"name\":\"" + name + "\"}", dir, wrong);
        AgvnProfileValidator.validate(p, dir);
        assertEquals(80, p.name.length());
        assertTrue(wrong.isEmpty());
    }

    @Test
    public void theGameIsAddedWithWhatIsRight() throws Exception {
        File dir = game(), file = new File(dir, AgvnProfile.FILE_NAME);
        Files.write(file.toPath(), ("{" + RIGHT + ",\"controls\":\"VN\"}").getBytes(StandardCharsets.UTF_8));
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir);
        assertEquals("Game.exe", c.exe);
        assertEquals("1280x720", c.profile.resolution);
        assertEquals("[controls]", c.wrong.toString());
        // cut short, or a comma too many: no entry can be told, so the game gets the app's own settings, and it is said
        Files.write(file.toPath(), "{\"schemaVersion\":1,\"name\":".getBytes(StandardCharsets.UTF_8));
        c = AgvnGameImporter.load(dir);
        assertEquals("My Game", c.profile.name);
        assertNull(c.profile.resolution);
        assertEquals("[agvn-profile.json]", c.wrong.toString());
        Files.write(file.toPath(), new byte[0]);
        assertTrue("an empty file says nothing", AgvnGameImporter.load(dir).wrong.isEmpty());
        assertTrue(file.delete());
        assertTrue(AgvnGameImporter.load(dir).wrong.isEmpty());
    }

    @Test
    public void theExeAProfileNamesIsNamedWhenThereIsNone() throws Exception {
        File dir = tmp.newFolder("Half copied");
        Files.write(new File(dir, AgvnProfile.FILE_NAME).toPath(), "{\"exe\":\"Hero.exe\"}".getBytes(StandardCharsets.UTF_8));
        try {
            AgvnGameImporter.load(dir);
            fail("nothing to start");
        } catch (AgvnProfileException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("Hero.exe"));
        }
    }

    @Test
    public void atAStartTheFilesItNamesAreNotLookedFor() throws Exception {
        AgvnProfile p = AgvnProfileMend.read("{\"exe\":\"Other.exe\",\"controls\":\"keys.icp\",\"env\":{\"A\":\"1\",\"B\":\"x y\"}}", null, wrong);
        assertEquals("Other.exe", p.exe);
        assertEquals("A=1", AgvnProfileEnv.given(p));
        assertEquals("[env.B]", wrong.keySet().toString());
        assertTrue(wrong.get("env.B"), wrong.get("env.B").contains("không có dấu cách"));
        assertNull("nothing left: the game keeps what it has", AgvnProfileMend.read("{\"env\":7}", null, new LinkedHashMap<>()));
        assertEquals("emptied by its maker: it gives nothing any more", "", AgvnProfileEnv.given(AgvnProfileMend.read("{}", null, new LinkedHashMap<>())));
    }
}
