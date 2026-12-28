/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class AgvnUnpackKeysTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File downloads, games;
    private AgvnPasswords saved;
    /** Every password the archive was tried with. */
    private final List<String> tried = new ArrayList<>();
    /** How often the player's copied text was read, and how often a try with a remembered password was told. */
    private int read, told;

    @Before
    public void folders() throws Exception {
        downloads = tmp.newFolder("Download");
        games = tmp.newFolder("AGVN");
        saved = new AgvnPasswords(new File(tmp.getRoot(), "nho.txt"));
    }

    private File locked(String name, String password) throws Exception {
        return AgvnUnpackFixtures.locked7z(new File(downloads, name), "readme.txt", AgvnUnpackFixtures.bytes("xin chào"), password, true);
    }

    private AgvnUnpackKeys keys(File archive) {
        tried.clear();
        return new AgvnUnpackKeys(key -> {
            tried.add(key);
            return AgvnUnpack.extract(archive, key, games, new AgvnUnpackFixtures.Quiet());
        }, saved);
    }

    private Supplier<String> copied(String text) {
        return () -> {
            read++;
            return text;
        };
    }

    private Reason failure(File archive, String given, String copied) {
        try {
            keys(archive).guess(given, () -> told++, copied(copied));
        } catch (AgvnUnpackException e) {
            assertEquals("nothing left behind", 0, games.list().length);
            return e.reason;
        }
        fail("unpacked");
        return null;
    }

    @Test
    public void whatThePlayerCopiedOpensItAndIsRememberedForTheNext() throws Exception {
        AgvnUnpackKeys keys = keys(locked("Mot.7z", "mật khẩu 1"));
        assertEquals("xin chào", AgvnUnpackFixtures.read(new File(keys.guess(null, () -> told++, copied(" mật khẩu 1\n")).dir, "readme.txt")));
        assertEquals("mật khẩu 1", keys.opened);
        assertEquals(1, read);
        assertEquals("nothing was remembered yet", 0, told);
        assertEquals(Collections.singletonList("mật khẩu 1"), saved.read());
        // the next one opens with it, and what was copied since is nobody's business
        keys = keys(locked("Hai.7z", "mật khẩu 1"));
        assertEquals(1, keys.guess(null, () -> told++, copied("tin nhắn riêng")).files);
        assertEquals("mật khẩu 1", keys.opened);
        assertEquals(Arrays.asList(null, "mật khẩu 1"), tried);
        assertEquals("not read again", 1, read);
        assertEquals(1, told);
    }

    @Test
    public void anArchiveWithoutAPasswordNeedsNone() throws Exception {
        saved.remember("cũ");
        AgvnUnpackKeys keys = keys(AgvnUnpackFixtures.sevenZ(new File(downloads, "Mo.7z"), "a.txt", "a"));
        assertEquals(1, keys.guess(null, () -> told++, copied("x")).files);
        assertNull(keys.opened);
        assertEquals(Collections.singletonList(null), tried);
        assertEquals(0, read + told);
    }

    @Test
    public void whenNothingFitsThePlayerIsAsked() throws Exception {
        saved.remember("cũ 1");
        saved.remember("cũ 2");
        File archive = locked("Khoa.7z", "pw");
        assertEquals(Reason.NEED_PASSWORD, failure(archive, null, "cũ 1"));
        assertEquals("each once, the last one used first", Arrays.asList(null, "cũ 2", "cũ 1"), tried);
        assertEquals(Reason.NEED_PASSWORD, failure(archive, null, "sai"));
        assertEquals(Arrays.asList(null, "cũ 2", "cũ 1", "sai"), tried);
        assertEquals("each time a remembered one was tried", 4, told);
        // the outer archive's password goes first; no text that cannot be a password is tried
        assertEquals(Reason.WRONG_PASSWORD, failure(archive, "cũ 1", "hai\ndòng"));
        assertEquals(Arrays.asList("cũ 1", "cũ 2"), tried);
        assertEquals("not tried twice", 5, told);
        failure(archive, null, String.join("", Collections.nCopies(101, "a")));
        failure(archive, null, null);
        assertEquals(Arrays.asList(null, "cũ 2", "cũ 1"), tried);
        assertEquals("only what opens an archive is remembered", Arrays.asList("cũ 2", "cũ 1"), saved.read());

        AgvnUnpackKeys keys = keys(archive);
        try {
            keys.typed("sai");
            fail();
        } catch (AgvnUnpackException e) {
            assertEquals(Reason.WRONG_PASSWORD, e.reason);
        }
        assertEquals(1, keys.typed("pw").files);
        assertEquals(Arrays.asList("pw", "cũ 2", "cũ 1"), saved.read());
    }

    @Test
    public void damageUnderTheRightPasswordIsToldNotAskedFor() throws Exception {
        saved.remember("pw");
        File archive = locked("Hong.7z", "pw");
        byte[] all = AgvnUnpackFixtures.readBytes(archive);
        all[32] ^= 0x55;
        AgvnUnpackFixtures.write(archive, all);
        assertEquals(Reason.DAMAGED, failure(archive, null, "x"));
        assertEquals(0, read);
    }
}
