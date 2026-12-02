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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** KiriKiri games on AGVN's own engine: which archives the app finds readable, and which folders are such games. */
public class AgvnKrkr2GameTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final byte[] SCRIPT = "// startup.tjs\nScripts.execStorage(\"system/Initialize.tjs\");\n"
            .getBytes(StandardCharsets.US_ASCII);
    private static final byte[] SCENARIO = "*start|\n[cm]Xin chào[l][r]\n".getBytes(StandardCharsets.UTF_8);

    /** What a key does to content: bytes of every value. */
    private static byte[] scrambled(byte[] content) {
        byte[] out = content.clone(), mask = new byte[out.length];
        new java.util.Random(7).nextBytes(mask);
        for (int i = 0; i < out.length; i++) out[i] ^= mask[i];
        return out;
    }

    private static File write(File dir, String name, byte[] archive) throws Exception {
        File out = new File(dir, name);
        Files.write(out.toPath(), archive);
        return out;
    }

    private static byte[] archive(boolean v2, boolean pack, String[] names, byte[][] contents, byte[]... kept) {
        return Xp3Fixture.archive(v2, pack, pack, names, contents, kept.length > 0 ? kept : null);
    }

    private static AgvnXp3Lock.State check(File xp3) {
        return AgvnXp3Lock.check(xp3);
    }

    @Test
    public void anArchiveStoredAsItIsIsPlain() throws Exception {
        File dir = tmp.newFolder();
        String[] names = {"startup.tjs", "scenario/first.ks"};
        byte[][] contents = {SCRIPT, SCENARIO};
        for (int form = 0; form < 4; form++) { // old and new layout, packed or not
            File xp3 = write(dir, "data" + form + ".xp3", archive((form & 1) != 0, (form & 2) != 0, names, contents));
            assertEquals("form " + form, AgvnXp3Lock.State.PLAIN, check(xp3));
            assertTrue(AgvnXp3Lock.holdsStartup(xp3));
        }
        // a Japanese file name, startup.tjs under another letter case, every file listed with its sum
        File xp3 = write(dir, "j.xp3", archive(true, true, new String[] {"シナリオ.ks", "StartUp.TJS"}, contents));
        assertEquals(AgvnXp3Lock.State.PLAIN, check(xp3));
        assertTrue(AgvnXp3Lock.holdsStartup(xp3));
        List<AgvnXp3.Entry> all = AgvnXp3.find(xp3, null);
        assertEquals(2, all.size());
        assertEquals("シナリオ.ks", all.get(0).path);
        assertTrue(all.get(0).adler != null && all.get(1).adler != null);
        // startup.tjs in a folder is not what a game starts from
        File deep = write(dir, "deep.xp3", archive(true, true, new String[] {"system/startup.tjs"}, new byte[][] {SCRIPT}));
        assertEquals(AgvnXp3Lock.State.PLAIN, check(deep));
        assertFalse(AgvnXp3Lock.holdsStartup(deep) || AgvnXp3Lock.holdsStartup(new File(dir, "missing.xp3")));
    }

    @Test
    public void anArchiveLockedWithTheGamesKeyIsFound() throws Exception {
        File dir = tmp.newFolder();
        String[] one = {"startup.tjs"};
        // the sum in the index is the real content's, what is stored is scrambled: KiriKiri's own encryption hook
        for (int form = 0; form < 4; form++) {
            byte[] locked = archive((form & 1) != 0, (form & 2) != 0, one, new byte[][] {SCRIPT}, scrambled(SCRIPT));
            assertEquals("form " + form, AgvnXp3Lock.State.LOCKED, check(write(dir, "a" + form + ".xp3", locked)));
        }
        // a tool that wrote the sum of the scrambled bytes: the start script is still not a script
        File wrongSum = write(dir, "b.xp3", archive(false, false, one, new byte[][] {scrambled(SCRIPT)}));
        assertEquals(AgvnXp3Lock.State.LOCKED, check(wrongSum));
        // one locked picture among plain files
        byte[] picture = new byte[300];
        File mixed = write(dir, "c.xp3", archive(false, true, new String[] {"startup.tjs", "bg.png"},
                new byte[][] {SCRIPT, picture}, null, scrambled(picture)));
        assertEquals(AgvnXp3Lock.State.LOCKED, check(mixed));
    }

    @Test
    public void whatTheAppCannotReadOrCheckIsToldApart() throws Exception {
        File dir = tmp.newFolder();
        File notXp3 = write(dir, "data.xp3", "MZ this is an exe, not an archive".getBytes(StandardCharsets.US_ASCII));
        assertEquals(AgvnXp3Lock.State.STRANGE, check(notXp3));
        assertEquals(AgvnXp3Lock.State.STRANGE, check(new File(dir, "missing.xp3")));
        byte[] whole = archive(false, false, new String[] {"startup.tjs"}, new byte[][] {SCRIPT});
        File cut = write(dir, "cut.xp3", java.util.Arrays.copyOf(whole, whole.length - 20)); // a download that stopped
        assertEquals(AgvnXp3Lock.State.STRANGE, check(cut));
        // nothing to unpack for a check: an archive of empty files
        File empty = write(dir, "empty.xp3", archive(true, true, new String[] {"a.txt"}, new byte[][] {new byte[0]}));
        assertEquals(AgvnXp3Lock.State.UNCHECKED, check(empty));
    }

    @Test
    public void aGameTheEngineCanRead() throws Exception {
        File game = tmp.newFolder("Game");
        assertNull(AgvnKrkr2Game.startup(game));
        assertFalse(AgvnKrkr2Game.canRun(game) || AgvnKrkr2Game.canRun(null));
        File data = write(game, "Data.XP3", archive(true, true, new String[] {"startup.tjs"}, new byte[][] {SCRIPT}));
        assertEquals(data, AgvnKrkr2Game.startup(game));
        assertTrue(AgvnKrkr2Game.canRun(game));
        write(game, "empty.xp3", archive(true, true, new String[] {"a.txt"}, new byte[][] {new byte[0]}));
        write(game, "voice.xp3", archive(false, true, new String[] {"a0001.ogg"}, new byte[][] {new byte[2000]}));
        assertTrue(AgvnKrkr2Game.canRun(game));
        // one archive of the game is locked: the game stays on Windows
        File patch = write(game, "patch.xp3", archive(true, true, new String[] {"title.ks"}, new byte[][] {SCENARIO},
                scrambled(SCENARIO)));
        assertFalse(AgvnKrkr2Game.canRun(game));
        assertTrue(patch.delete() && AgvnKrkr2Game.canRun(game));
        // so does one that is not KiriKiri's own kind of archive
        File odd = write(game, "extra.xp3", "not an archive".getBytes(StandardCharsets.US_ASCII));
        assertFalse(AgvnKrkr2Game.canRun(game));
        assertTrue(odd.delete());
        // the archive it starts from must hold startup.tjs, and hold it as it is
        File other = tmp.newFolder("Other");
        write(other, "data.xp3", archive(true, true, new String[] {"first.ks"}, new byte[][] {SCENARIO}));
        assertFalse(AgvnKrkr2Game.canRun(other));
        File locked = tmp.newFolder("Locked");
        write(locked, "data.xp3", archive(true, true, new String[] {"startup.tjs"}, new byte[][] {SCRIPT},
                scrambled(SCRIPT)));
        assertFalse(AgvnKrkr2Game.canRun(locked));
        // a game kept unpacked: data/startup.tjs
        File open = tmp.newFolder("Open");
        assertTrue(new File(open, "data").mkdir());
        assertNull(AgvnKrkr2Game.startup(open));
        Files.write(new File(open, "data/Startup.tjs").toPath(), SCRIPT);
        assertEquals(new File(open, "data"), AgvnKrkr2Game.startup(open));
        assertTrue(AgvnKrkr2Game.canRun(open));
    }

    @Test
    public void whatAScriptLooksLike() {
        assertTrue(AgvnKrkr2Game.looksLikeScript(SCRIPT));
        assertTrue(AgvnKrkr2Game.looksLikeScript(Xp3Fixture.config(1280, 720))); // UTF-16 with its mark
        assertTrue(AgvnKrkr2Game.looksLikeScript(Xp3Fixture.scrambled("; x", 1))); // KiriKiri's own packed text
        assertTrue(AgvnKrkr2Game.looksLikeScript(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, ';'}));
        byte[] japanese = "; スクリプト\r\n".getBytes(java.nio.charset.Charset.forName("Shift_JIS"));
        assertTrue(AgvnKrkr2Game.looksLikeScript(japanese));
        assertFalse(AgvnKrkr2Game.looksLikeScript(scrambled(SCRIPT)));
        assertFalse(AgvnKrkr2Game.looksLikeScript(new byte[0]) || AgvnKrkr2Game.looksLikeScript(null));
    }
}
