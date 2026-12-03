/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Which game on EasyRPG Player is offered the RTP of RPG Maker 2000 or 2003: read from the game's own files. */
public class AgvnEasyRpgRtpTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** RPG_RT.ldb: "LcfDataBase", then numbered chunks; {@code ldbId} 0 leaves the field out, as RPG Maker 2000. */
    private static byte[] database(int ldbId) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(11);
        out.write("LcfDataBase".getBytes(StandardCharsets.US_ASCII), 0, 11);
        out.write(0x0B); // actors: 300 bytes, a length of two bytes
        out.write(0x82);
        out.write(0x2C);
        out.write(new byte[300], 0, 300);
        byte[] with = {0x0B, 1, 'x', 0x0A, 2, (byte) 0x8F, 0x53, 0}; // field 0x0A: 2003, in two bytes
        byte[] system = ldbId == 0 ? new byte[] {0x0B, 1, 'x', 0} : with;
        out.write(0x16);
        out.write(system.length);
        out.write(system, 0, system.length);
        out.write(0);
        return out.toByteArray();
    }

    @Test
    public void whichRtpAGameAsksForIsReadFromTheGame() throws Exception {
        File game = tmp.newFolder("Game"), root = tmp.newFolder("RTP");
        assertEquals(0, AgvnEasyRpgRtp.maker(game));
        assertNull("no database, no ini", AgvnEasyRpgRtp.wanted(game, root));
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(0));
        assertEquals(2000, AgvnEasyRpgRtp.maker(game));
        assertFalse("no ini: nothing says the game wants an RTP", AgvnEasyRpgRtp.asksForRtp(game));
        File ini = new File(game, "rpg_rt.INI");
        Files.write(ini.toPath(), "[RPG_RT]\r\nGameTitle=Thử\r\nMapEditMode=2\r\n".getBytes(StandardCharsets.UTF_8));
        assertTrue(AgvnEasyRpgRtp.asksForRtp(game));
        assertEquals("2000", AgvnEasyRpgRtp.wanted(game, root));
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(2003));
        assertEquals(2003, AgvnEasyRpgRtp.maker(game));
        assertEquals("2003", AgvnEasyRpgRtp.wanted(game, root));
        // the RTP is on the phone: nothing to offer
        assertTrue(new File(root, "2003/System").mkdirs());
        assertNull(AgvnEasyRpgRtp.wanted(game, root));
        assertTrue(new File(root, "2000").mkdirs()); // an empty folder is no RTP
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(0));
        assertEquals("2000", AgvnEasyRpgRtp.wanted(game, root));
        // a full package brings its own files
        byte[] full = "[RPG_RT]\r\nGameTitle=x\r\n FullPackageFlag = 1 \r\n".getBytes(StandardCharsets.UTF_8);
        Files.write(ini.toPath(), full);
        assertFalse(AgvnEasyRpgRtp.asksForRtp(game));
        assertNull(AgvnEasyRpgRtp.wanted(game, root));
        // a database the app cannot read: no offer
        Files.write(ini.toPath(), "[RPG_RT]\r\nFullPackageFlag=0\r\n".getBytes(StandardCharsets.UTF_8));
        assertTrue(AgvnEasyRpgRtp.asksForRtp(game));
        Files.write(new File(game, "RPG_RT.ldb").toPath(), "not a database".getBytes(StandardCharsets.US_ASCII));
        assertEquals(0, AgvnEasyRpgRtp.maker(game));
        assertNull(AgvnEasyRpgRtp.wanted(game, root));
    }

    @Test
    public void aGameThatCarriesTheRtpsFilesIsNotAsked() throws Exception {
        AgvnRtpRecipe r = AgvnRtpRecipe.parse("id=2000\nname=2000\nkind=nsis\nfile=a.exe\nsize=9\nsha256="
                + new String(new char[64]).replace('\0', 'a') + "\nstream=900\n10\t1\t00000000\tBackdrop/Bridge.png\n"
                + "20\t1\t00000000\tSound/Absorb1.wav\n30\t1\t00000000\tSystem/System.png\n"
                + "40\t1\t00000000\tMusic/Airship.mid\n50\t1\t00000000\tTitle/Title1.png\n");
        File game = tmp.newFolder("Own");
        assertEquals(0, AgvnEasyRpgRtp.own(game, r));
        assertTrue(new File(game, "backdrop").mkdir() && new File(game, "Sound").mkdir());
        Files.write(new File(game, "backdrop/BRIDGE.xyz").toPath(), new byte[1]); // another type, another letter case
        Files.write(new File(game, "Sound/Absorb1.wav").toPath(), new byte[1]);
        Files.write(new File(game, "Sound/Other.wav").toPath(), new byte[1]);
        assertEquals(40, AgvnEasyRpgRtp.own(game, r));
        assertTrue(AgvnEasyRpgRtp.OWN_PERCENT > 40 && AgvnEasyRpgRtp.OWN_PERCENT <= 100);
    }

    @Test
    public void saidNoToItComesBackOnceWhenTheGameMissedFiles() throws Exception {
        assertTrue(AgvnEasyRpgRtp.asks(null, false) && AgvnEasyRpgRtp.asks("", false));
        assertFalse("said no, and the game ran with all it needed", AgvnEasyRpgRtp.asks("1", false));
        assertTrue("said no, and its log names files it could not find", AgvnEasyRpgRtp.asks("1", true));
        assertFalse("said no twice", AgvnEasyRpgRtp.asks("2", true));
        File log = new File(tmp.newFolder(), "easyrpg-player.log");
        assertFalse(AgvnEasyRpgRtp.missedFiles(log) || AgvnEasyRpgRtp.missedFiles(null));
        Files.write(log.toPath(), "[12:00:01] Debug: Loading Map 1\n".getBytes(StandardCharsets.UTF_8));
        assertFalse(AgvnEasyRpgRtp.missedFiles(log));
        byte[] missed = "Debug: Loading Map 1\nDebug: Cannot find: CharSet/hero1\n".getBytes(StandardCharsets.UTF_8);
        Files.write(log.toPath(), missed);
        assertTrue(AgvnEasyRpgRtp.missedFiles(log));
        // the words are the ones EasyRPG Player's patched source writes
        assertEquals("Cannot find: ", AgvnEasyRpgRtp.NOT_FOUND);
    }

    @Test
    public void theOfferIsMadeBeforeAStartAndSaysWhatItIs() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String check = new String(Files.readAllBytes(new File(dir + "PreLaunchCheck.java").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(check.contains("AgvnEasyRpgRtp.prepare(activity, shortcut,"));
        for (String lang : new String[] {"", "-en", "-in", "-th", "-tl", "-zh-rCN"}) {
            String strings = new String(Files.readAllBytes(
                    new File("src/main/res/values" + lang + "/agvn_strings.xml").toPath()), StandardCharsets.UTF_8);
            assertTrue(lang, strings.contains("name=\"agvn_easyrpg_rtp_ask\"") && strings.contains("%1$s"));
            assertTrue(lang, strings.contains("name=\"agvn_easyrpg_rtp_skip\""));
        }
    }
}
