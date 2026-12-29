/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** The RTP of an RPG Maker game on Windows: found on the phone, named in Wine's registry, asked for when missing. */
public class AgvnWineRtpTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    private File game(String ini) throws Exception {
        File dir = tmp.newFolder();
        Files.write(new File(dir, "Game.ini").toPath(), ini.getBytes(StandardCharsets.US_ASCII));
        return dir;
    }

    @Test
    public void theRtpTheGameAsksFor() throws Exception {
        File ace = game("[Game]\nLibrary=System\\RGSS301.dll\nRTP=RPGVXAce\n"), root = tmp.newFolder(), c = tmp.newFolder();
        AgvnWineRtp.Wanted w = AgvnWineRtp.missing(ace, root, c);
        assertEquals("RPGVXAce", w.name);
        assertEquals(3, w.rgss);
        assertTrue(new File(root, "RPGVXAce/Graphics").mkdirs());
        assertEquals(new File(root, "RPGVXAce"), AgvnWineRtp.find(w, root, c));
        assertNull("there now", AgvnWineRtp.missing(ace, root, c));
        assertNull("a game that brings everything", AgvnWineRtp.missing(
                game("[Game]\nLibrary=System\\RGSS301.dll\nRTP=\n"), root, c));
        assertNull("no RPG Maker game", AgvnWineRtp.missing(tmp.newFolder(), root, c));
        assertNull(AgvnWineRtp.missing(null, root, c));
        // XP may name three
        AgvnWineRtp.Wanted xp = AgvnWineRtp.missing(game("[Game]\nLibrary=RGSS104E.dll\nRTP1=Standard\nRTP2=\nRTP3=\n"), root, c);
        assertEquals("Standard", xp.name);
        assertEquals(1, xp.rgss);
    }

    @Test
    public void theFolderAsWineNamesIt() throws Exception {
        File phone = tmp.newFolder(), downloads = new File(phone, "Download");
        Map<String, String> drives = new HashMap<>();
        drives.put("F", phone.getPath() + File.separator);
        drives.put("D", downloads.getPath());
        assertEquals("F:\\AGVN-Player\\RTP\\RPGVX", AgvnWineRtp.windowsPath(new File(phone, "AGVN-Player/RTP/RPGVX"), drives));
        assertEquals("the closest drive", "D:\\RTP", AgvnWineRtp.windowsPath(new File(downloads, "RTP"), drives));
        assertNull("no drive reaches it", AgvnWineRtp.windowsPath(tmp.newFolder(), drives));
        assertNull("a name that only begins alike", AgvnWineRtp.windowsPath(new File(phone.getPath() + "2/RTP"), drives));
        assertTrue(downloads.mkdirs());
        assertTrue("an installer's or the player's own", AgvnWineRtp.there("F:\\Download", drives));
        assertFalse("gone since", AgvnWineRtp.there("F:\\Old", drives));
        assertFalse(AgvnWineRtp.there("", drives));
    }

    @Test
    public void whereRpgMakerLooks() throws Exception {
        assertArrayEquals(new String[]{"Software\\Enterbrain\\RGSS\\RTP", "Software\\Wow6432Node\\Enterbrain\\RGSS\\RTP"},
                AgvnWineRtp.keys(new AgvnWineRtp.Wanted(1, "Standard")));
        assertEquals("Software\\Wow6432Node\\Enterbrain\\RGSS3\\RTP",
                AgvnWineRtp.keys(new AgvnWineRtp.Wanted(3, "RPGVXAce"))[1]);
        assertEquals("Software\\ASCII\\RPG2000", AgvnWineRtp.keys(new AgvnWineRtp.Wanted(0, "2000"))[0]);
        Assume.assumeTrue("rename-over needs a POSIX file system", File.separatorChar == '/');
        File reg = tmp.newFile("system.reg");
        Files.write(reg.toPath(), "WINE REGISTRY Version 2\n\n#arch=win64\n".getBytes(StandardCharsets.UTF_8));
        AgvnWineRtp.register(reg, new AgvnWineRtp.Wanted(2, "RPGVX"), "F:\\AGVN-Player\\RTP\\RPGVX", new HashMap<>());
        String s = new String(Files.readAllBytes(reg.toPath()), StandardCharsets.UTF_8);
        assertTrue(s, s.contains("[Software\\\\Wow6432Node\\\\Enterbrain\\\\RGSS2\\\\RTP]"));
        assertTrue(s, s.contains("\"RPGVX\"=\"F:\\\\AGVN-Player\\\\RTP\\\\RPGVX\""));
    }

    @Test
    public void itsBoxIsAProblemOfItsOwn() throws Exception {
        AgvnDoctorTest.load();
        for (String text : new String[]{"RGSS-RTP Standard not found.", "RPGVXAce RTP is required to run this game.",
                "RTP is not found.", "RGSS-RTP Standard \\x304c\\x898b\\x3064\\x304b\\x308a\\x307e\\x305b\\x3093\\x3002"}) {
            AgvnEvidence ev = box(text);
            AgvnProblemCatalog.Finding f = AgvnDoctorTest.catalog.find(ev);
            assertEquals(text, "rtp-missing", f.id());
            assertEquals("the download first", AgvnWineRtp.FIX, f.fixes().get(0));
            ev.runner = AgvnHtmlGame.RUNNER_RGSS;
            f = AgvnDoctorTest.catalog.find(ev);
            assertTrue("Chạy nhẹ has its own box", f == null || !f.id().equals("rtp-missing"));
        }
        AgvnProblemCatalog.Finding other = AgvnDoctorTest.catalog.find(box("SHORTPATH not found."));
        assertTrue(other == null || !other.id().equals("rtp-missing"));
        assertNotEquals("changes no setting: not tried by itself", true, AgvnAutoRules.FIXES.contains(AgvnWineRtp.FIX));
    }

    private static AgvnEvidence box(String text) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.windowSeen = true;
        ev.seconds = 6;
        ev.lines.add("0128:trace:msgbox:MSGBOX_OnInit L\"" + text + "\"");
        return ev;
    }
}
