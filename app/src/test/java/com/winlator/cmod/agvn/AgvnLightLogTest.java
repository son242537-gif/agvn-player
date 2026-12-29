/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.FileUtils;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Properties;

/** Each "Chạy nhẹ" game keeps the logs of its own last runs: a game opened since took the place of the only one. */
public class AgvnLightLogTest {
    private static final long START = 1766000000000L;
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static Properties run(String game, long start) {
        Properties p = new Properties();
        p.setProperty(AgvnLightSession.NAME, game);
        p.setProperty(AgvnLightSession.RUNNER, AgvnHtmlGame.RUNNER_HTML);
        p.setProperty(AgvnLightSession.GAME_DIR, "/storage/emulated/0/AGVN/" + game);
        p.setProperty(AgvnLightSession.START, String.valueOf(start));
        p.setProperty(AgvnLightSession.STARTED, "1");
        return p;
    }

    private static String stamp(long time) {
        return new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date(time));
    }

    private static String said(File dir) {
        return FileUtils.readString(new File(dir, AgvnSessionLog.SUMMARY));
    }

    @Test
    public void eachGameKeepsItsOwnLastRuns() {
        File logs = tmp.getRoot();
        for (int i = 0; i < 7; i++) AgvnLightLog.keep(logs, run("Game A: mùa hè", START + i * 60_000L), null);
        AgvnLightLog.keep(logs, run("Game B", START + 3600_000L), null);
        File a = new File(logs, "Game A_ mùa hè"); // the folder "Gửi nhật ký" of that game takes
        assertEquals("the newest ones", AgvnLogFolders.KEEP, a.list().length);
        assertTrue(new File(a, stamp(START + 6 * 60_000L)).isDirectory());
        assertFalse(new File(a, stamp(START)).exists());
        assertEquals(1, new File(logs, "Game B").list().length);
    }

    @Test
    public void theRunSaysHowItWent() {
        Properties p = run("Game A", START);
        p.setProperty(AgvnLightSession.ERROR, "ReferenceError: x is not defined");
        p.setProperty(AgvnLightSession.MISSING, "/img/a.png (not-found in img) | /img/b.png (not-found in img)");
        File dir = AgvnLightLog.keep(tmp.getRoot(), p, null);
        assertEquals(stamp(START), dir.getName());
        assertEquals("runner=WebView (HTML)\ngame=/storage/emulated/0/AGVN/Game A\nprocess=\nstarted=true\n"
                + "error=ReferenceError: x is not defined\n"
                + "missing=/img/a.png (not-found in img) | /img/b.png (not-found in img)\n", said(dir));
        AgvnLightLog.add(dir, "end=crash: CRASH_NATIVE (x)\n"); // Android's word, a moment later
        assertTrue(said(dir), said(dir).endsWith("in img)\nend=crash: CRASH_NATIVE (x)\n"));
        Properties quit = run("Game C", START);
        quit.setProperty(AgvnLightSession.ENDED, "1");
        assertTrue(said(AgvnLightLog.keep(tmp.getRoot(), quit, null)).contains("\nstarted=true\nend=người chơi thoát"));
        assertTrue("Ren'Py's own error file says more", said(AgvnLightLog.keep(tmp.getRoot(), run("Game D", START),
                "NameError: name 'q'\n  is not defined\n")).contains("\nerror=NameError: name 'q' / is not defined\n"));
    }

    /** mkxp-z and EasyRPG keep a folder of their own for an error, named by when it came: one run, one folder. */
    @Test
    public void aRunnersOwnErrorFolderIsTheRuns() {
        File game = new File(tmp.getRoot(), "Game A");
        File before = new File(game, stamp(START - 5000)), own = new File(game, stamp(START + 5000));
        for (File dir : new File[]{before, own}) {
            assertTrue(dir.mkdirs());
            FileUtils.writeString(new File(dir, AgvnSessionLog.SUMMARY), "runner=rgss (mkxp-z)\nend=error\n");
            FileUtils.writeString(new File(dir, AgvnLightLog.RUNNER_ERROR), "NoMethodError");
        }
        assertEquals(own, AgvnLightLog.keep(tmp.getRoot(), run("Game A", START), null));
        assertEquals("as the runner wrote it", "runner=rgss (mkxp-z)\nend=error\n", said(own));
        assertEquals(2, game.list().length);
        assertEquals("a later run without an error has its own", stamp(START + 60_000),
                AgvnLightLog.keep(tmp.getRoot(), run("Game A", START + 60_000), null).getName());
    }

    @Test
    public void aRunThatNamesNoGameIsLeftAlone() {
        Properties p = run("Game A", START);
        p.remove(AgvnLightSession.NAME);
        assertNull(AgvnLightLog.keep(tmp.getRoot(), p, null));
        assertNull(AgvnLightLog.keep(tmp.getRoot(), run("Game A", 0), null));
        assertEquals(0, tmp.getRoot().list().length);
    }

    @Test
    public void onlyTheLastLinesOfTheLogcatStay() {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        byte[] line = "12-17 20:33:20.000 I AGVN: a line of the runner\n".getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < 2 * AgvnLightLog.LOGCAT_BYTES / line.length; i++) all.write(line, 0, line.length);
        AgvnLightLog.keepTail(all);
        assertTrue(all.size() <= AgvnLightLog.LOGCAT_BYTES && all.size() > AgvnLightLog.LOGCAT_BYTES - line.length);
        assertEquals("whole lines", 0, all.size() % line.length);
        int size = all.size();
        AgvnLightLog.keepTail(all);
        assertEquals("short enough: as it is", size, all.size());
    }
}
