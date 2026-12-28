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
        assertEquals(0, AgvnEasyRpgDatabase.maker(game));
        assertNull("no database, no ini", AgvnEasyRpgRtp.wanted(game, root));
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(0));
        assertEquals(2000, AgvnEasyRpgDatabase.maker(game));
        assertFalse("no ini: nothing says the game wants an RTP", AgvnEasyRpgRtp.asksForRtp(game));
        File ini = new File(game, "rpg_rt.INI");
        Files.write(ini.toPath(), "[RPG_RT]\r\nGameTitle=Thử\r\nMapEditMode=2\r\n".getBytes(StandardCharsets.UTF_8));
        assertTrue(AgvnEasyRpgRtp.asksForRtp(game));
        assertEquals("2000", AgvnEasyRpgRtp.wanted(game, root));
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(2003));
        assertEquals(2003, AgvnEasyRpgDatabase.maker(game));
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
        assertEquals(0, AgvnEasyRpgDatabase.maker(game));
        assertNull(AgvnEasyRpgRtp.wanted(game, root));
    }

    @Test
    public void aGameThatCarriesTheRtpsFilesIsNotAsked() throws Exception {
        AgvnRtpRecipe r = AgvnRtpRecipe.parse(RECIPE);
        File game = tmp.newFolder("Own");
        assertEquals(0, AgvnEasyRpgRtp.own(game, r));
        assertTrue(new File(game, "backdrop").mkdir() && new File(game, "Sound").mkdir());
        Files.write(new File(game, "backdrop/BRIDGE.xyz").toPath(), new byte[1]); // another type, another letter case
        Files.write(new File(game, "Sound/Absorb1.wav").toPath(), new byte[1]);
        Files.write(new File(game, "Sound/Other.wav").toPath(), new byte[1]);
        assertEquals(40, AgvnEasyRpgRtp.own(game, r));
        assertTrue(AgvnEasyRpgRtp.OWN_PERCENT > 40 && AgvnEasyRpgRtp.OWN_PERCENT <= 100);
    }

    private static final String RECIPE = "id=2000\nname=2000\nkind=nsis\nfile=a.exe\nsize=9\nsha256="
            + new String(new char[64]).replace('\0', 'a') + "\nstream=900\n10\t1\t00000000\tBackdrop/Bridge.png\n"
            + "20\t1\t00000000\tSound/Absorb1.wav\n30\t1\t00000000\tSystem/System.png\n"
            + "40\t1\t00000000\tMusic/Airship.mid\n50\t1\t00000000\tTitle/Title1.png\n";

    private File log(String... lines) throws Exception {
        File log = new File(tmp.newFolder(), "easyrpg-player.log");
        Files.write(log.toPath(), String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        return log;
    }

    @Test
    public void onlyAFileOfTheRtpCountsAsMissed() throws Exception {
        AgvnRtpRecipe r = AgvnRtpRecipe.parse(RECIPE);
        assertFalse(AgvnEasyRpgRtp.missed(null, r) || AgvnEasyRpgRtp.missed(new File(tmp.getRoot(), "none"), r));
        // what every run of EasyRPG Player writes, with or without an RTP: its fonts, which no RTP has
        String fonts = "[12:00:01] Debug: Cannot find: Font/Font", fonts2 = "[12:00:01] Debug: Cannot find: Font/Font2";
        assertFalse(AgvnEasyRpgRtp.missed(log("Debug: Loading Map 1", fonts, fonts2), r));
        // a file of the game's own that is not there is no matter of the RTP
        assertFalse(AgvnEasyRpgRtp.missed(log(fonts, "Debug: Cannot find: Music/MyOwnSong"), r));
        // EasyRPG Player's own warning for a picture of the RTP's list, under any name (here a Japanese one)
        String warned = "Warning: Cannot find: CharSet/\u4e3b\u4eba\u516c1. Install RTP 2000 to resolve this warning.";
        assertTrue(AgvnEasyRpgRtp.missed(log(fonts, warned), r));
        // a tune or a sound gets no warning: its name is looked up in the RTP's list
        assertTrue(AgvnEasyRpgRtp.missed(log(fonts, "Debug: Cannot find: Music/Airship"), r));
        assertTrue(AgvnEasyRpgRtp.missed(log(fonts, "Debug: Cannot find: sound/absorb1 [3x]\r"), r));
        assertEquals("Cannot find: ", AgvnEasyRpgRtp.NOT_FOUND);
        assertEquals(". Install RTP ", AgvnEasyRpgRtp.RTP_MISSED);
        // the words are EasyRPG Player's (0.8.1.1, src/filefinder.cpp and src/filefinder_rtp.cpp); checked against
        // its source wherever the engine has been built
        File source = new File("../build/agvn-easyrpg/src/player/src");
        org.junit.Assume.assumeTrue("EasyRPG Player's source is not here", source.isDirectory());
        String finder = new String(Files.readAllBytes(new File(source, "filefinder.cpp").toPath()),
                StandardCharsets.UTF_8);
        String rtp = new String(Files.readAllBytes(new File(source, "filefinder_rtp.cpp").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(finder.contains("Output::Debug(\"Cannot find: {}/{}\", dir, name)"));
        assertTrue(rtp.contains("\"Cannot find: {}/{}. \""));
        assertTrue(rtp.contains("\"Install RTP {} to resolve this warning.\""));
    }

    @Test
    public void aGameThatRanIsAskedOnlyForWhatItsLastRunMissed() throws Exception {
        AgvnRtpRecipe r = AgvnRtpRecipe.parse(RECIPE);
        File game = tmp.newFolder("Partial"), never = new File(tmp.getRoot(), "no-log");
        File clean = log("Debug: Cannot find: Font/Font"), missed = log("Debug: Cannot find: Music/Airship");
        // not run on EasyRPG Player yet: asked, unless its own folders hold most of the RTP
        assertTrue(AgvnEasyRpgRtp.offers(game, r, "", never));
        assertTrue(AgvnEasyRpgRtp.offers(game, r, "", null));
        // it ran, and its log names nothing of the RTP: a game that runs well is never asked
        assertFalse(AgvnEasyRpgRtp.offers(game, r, "", clean));
        assertTrue(AgvnEasyRpgRtp.offers(game, r, "", missed));
        // said no, or the download failed, once: back only when the run after it missed a file of the RTP
        assertFalse(AgvnEasyRpgRtp.offers(game, r, "1", clean));
        assertFalse("no log of a run: nothing shows a need", AgvnEasyRpgRtp.offers(game, r, "1", never));
        assertTrue(AgvnEasyRpgRtp.offers(game, r, "1", missed));
        // twice: never again
        assertFalse(AgvnEasyRpgRtp.offers(game, r, "2", missed) || AgvnEasyRpgRtp.offers(game, r, "2", never));
        // a game that brings the RTP's files is not asked before its first run either
        File own = tmp.newFolder("Whole");
        for (AgvnRtpRecipe.Item item : r.items) {
            File f = new File(own, item.path);
            assertTrue(f.getParentFile().isDirectory() || f.getParentFile().mkdirs());
            Files.write(f.toPath(), new byte[1]);
        }
        assertEquals(100, AgvnEasyRpgRtp.own(own, r));
        assertFalse(AgvnEasyRpgRtp.offers(own, r, "", never));
    }

    /**
     * A game added before EasyRPG Player was in the app has no runner in its file until the start that moves it there.
     * The checks before that start read the file, so the game opened without its RTP and was asked one start late.
     */
    @Test
    public void anOlderGameIsAskedBeforeTheVeryStartThatMovesIt() throws Exception {
        File game = tmp.newFolder("Older");
        Files.write(new File(game, "RPG_RT.ldb").toPath(), database(0));
        Files.write(new File(game, "RPG_RT.lmt").toPath(), new byte[1]);
        Files.write(new File(game, "RPG_RT.ini").toPath(), "[RPG_RT]\r\n".getBytes(StandardCharsets.UTF_8));
        String saved = "", maker = GameExeResolver.Engine.RPGMAKER.name();
        assertEquals(AgvnHtmlGame.RUNNER_EASYRPG, AgvnLightRecheck.runner(saved, maker, null, game));
        assertEquals("2000", AgvnEasyRpgRtp.wanted(game, tmp.newFolder("NoRtp")));
        assertTrue(AgvnEasyRpgRtp.offers(game, AgvnRtpRecipe.parse(RECIPE), "", null));
        // so the runner of this start is worked out once, before the checks, and each of them goes by it
        String dir = "src/main/java/com/winlator/cmod/agvn/", check = source(dir + "PreLaunchCheck.java");
        assertTrue(check.contains("String runner = AgvnLightRecheck.runner(shortcut);"));
        assertTrue(check.contains("AgvnEasyRpgRtp.prepare(activity, shortcut, runner, () -> checks("));
        assertTrue(check.contains("RamGuard.getRequiredRamMb(runner, pool)"));
        assertTrue(check.contains("AgvnGameFilesCheck.run(activity, shortcut, runner, () -> check("));
        assertTrue(source(dir + "AgvnEasyRpgRtp.java").contains("AgvnHtmlGame.RUNNER_EASYRPG.equals(runner)"));
        for (String file : new String[] {"PreLaunchCheck", "AgvnEasyRpgRtp", "AgvnGameFilesCheck"}) {
            assertFalse(file, source(dir + file + ".java").contains("getExtra(AgvnHtmlGame.EXTRA_RUNNER)"));
        }
    }

    @Test
    public void theOfferIsMadeBeforeAStartAndSaysWhatItIs() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String check = source(dir + "PreLaunchCheck.java");
        assertTrue(check.contains("AgvnEasyRpgRtp.prepare(activity, shortcut,"));
        for (String lang : new String[] {"", "-en", "-in", "-th", "-tl", "-zh-rCN"}) {
            String strings = source("src/main/res/values" + lang + "/agvn_strings.xml");
            int at = strings.indexOf("name=\"agvn_easyrpg_rtp_ask\"");
            assertTrue(lang, at > 0 && strings.substring(at, strings.indexOf('\n', at)).contains("%1$s"));
            assertTrue(lang, strings.contains("name=\"agvn_easyrpg_rtp_skip\""));
        }
        // a download that did not bring the RTP counts as a no: the offer is not made at every start
        String offer = source(dir + "AgvnEasyRpgRtp.java");
        assertTrue(offer.contains("AgvnRtpDialog.offer(a, r, new File(root, r.name), next, no)"));
        assertTrue(offer.contains(".setNegativeButton(R.string.agvn_easyrpg_rtp_skip, (d, w) -> no.run())"));
        // and a game added again keeps it
        assertTrue(java.util.Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).contains(AgvnEasyRpgRtp.EXTRA_DECLINED));
        // "Hủy" on the download: its box stays until the download has stopped, then the game starts; nothing is
        // started from a screen that is gone
        String box = source(dir + "AgvnRtpDialog.java");
        assertTrue(box.contains("box.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener("));
        assertFalse(box.contains(".setNegativeButton(R.string.agvn_cancel, (d, w) -> cancel.set(true))"));
        assertTrue(box.contains("if (a.isFinishing() || a.isDestroyed()) return; // nothing to go back to"));
    }

    @Test
    public void theLicensesShownAreTextOnly() throws Exception {
        File[] files = new File("src/main/assets/agvn/rtp").listFiles((d, n) -> n.endsWith("-license.txt"));
        assertTrue(files != null && files.length >= 5); // XP, VX, VX Ace, 2000, 2003
        for (File f : files) {
            for (byte b : Files.readAllBytes(f.toPath())) {
                boolean mark = b >= 0 && b < ' ' && b != '\n' && b != '\r' && b != '\t';
                assertFalse(f.getName() + " holds the control byte " + b, mark);
            }
        }
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
