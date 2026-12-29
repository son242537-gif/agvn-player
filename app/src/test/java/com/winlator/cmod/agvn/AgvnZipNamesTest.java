/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Old names in a ZIP only 7-Zip can unpack. The two last tests need {@link Agvn7zzHost}, and are skipped without it. */
public class AgvnZipNamesTest {
    private static final String FILE = "ゲーム/表示ソ.txt", BIG = "ゲーム/データ/背景.bin";
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File downloads, games;
    private byte[] big;

    @Before
    public void folders() throws Exception {
        Assume.assumeTrue(FILE.equals(AgvnUnpackFixtures.name(FILE, "")));
        downloads = tmp.newFolder("Download");
        games = tmp.newFolder("AGVN");
        big = new byte[200_000];
        new Random(7).nextBytes(big);
    }

    /** A ZIP of {@code names} in {@code charset}, all with a method zip4j does not know (Deflate64's number). */
    private File zip(String charset, String... names) throws Exception {
        File file = new File(downloads, charset + ".zip");
        try (ZipArchiveOutputStream out = new ZipArchiveOutputStream(file)) {
            out.setEncoding(charset);
            out.setUseLanguageEncodingFlag(false);
            for (String name : names) {
                out.putArchiveEntry(new ZipArchiveEntry(name));
                if (!name.endsWith("/")) out.write(AgvnUnpackFixtures.bytes(name));
                out.closeArchiveEntry();
            }
        }
        byte[] all = AgvnUnpackFixtures.readBytes(file);
        for (int i = 0; i + 12 < all.length; i++) {
            if (all[i] != 'P' || all[i + 1] != 'K') continue;
            if (all[i + 2] == 1 && all[i + 3] == 2) all[i + 10] = 9;
            if (all[i + 2] == 3 && all[i + 3] == 4) all[i + 8] = 9;
        }
        return AgvnUnpackFixtures.write(file, all);
    }

    /** 7-Zip's list of it: the sizes right, the names broken. */
    private static List<AgvnUnpack7zzList.Entry> listed(String... names) {
        List<AgvnUnpack7zzList.Entry> out = new ArrayList<>();
        for (String name : names) {
            AgvnUnpack7zzList.Entry e = new AgvnUnpack7zzList.Entry();
            e.path = "?" + out.size();
            e.dir = name.endsWith("/");
            e.size = e.dir ? 0 : AgvnUnpackFixtures.bytes(name).length;
            out.add(e);
        }
        return out;
    }

    @Test
    public void theNamesAreReadWhateverTheMethodIs() throws Exception {
        String[] names = {"ゲーム/", FILE, BIG, "ゲーム/readme.txt"};
        File z = zip("windows-31j", names);
        try {
            new AgvnUnpackZip(z, null);
            fail("zip4j reads it by now: this class is not needed");
        } catch (AgvnUnpackException e) {
            assertEquals(Reason.UNSUPPORTED_METHOD, e.reason);
        }
        assertEquals(Arrays.asList(names), AgvnZipNames.read(AgvnArchiveKind.resolve(z), listed(names)));
        // another list than 7-Zip's: which name belongs to which file cannot be told
        assertNull(AgvnZipNames.read(AgvnArchiveKind.resolve(z), listed("ゲーム/", FILE, BIG)));
        List<AgvnUnpack7zzList.Entry> other = listed(names);
        other.get(1).size++;
        assertNull(AgvnZipNames.read(AgvnArchiveKind.resolve(z), other));
        // 7-Zip reads these right
        assertNull(AgvnZipNames.read(AgvnArchiveKind.resolve(zip("UTF-8", names)), listed(names)));
        assertNull(AgvnZipNames.read(AgvnArchiveKind.resolve(zip("US-ASCII", "a/", "a/b.txt")), listed("a/", "a/b.txt")));
    }

    /** 7-Zip packs the game of {@link #FILE} and {@link #BIG}, names in Shift-JIS. */
    private File pack(String name, String... switches) throws Exception {
        Assume.assumeTrue("no 7zz for this machine", Agvn7zzHost.program() != null);
        Assume.assumeTrue("only 7-Zip for Windows writes names in an old charset", File.separatorChar == '\\');
        File src = new File(tmp.getRoot(), "src");
        AgvnUnpackFixtures.write(new File(src, FILE), AgvnUnpackFixtures.bytes("hiển thị"));
        AgvnUnpackFixtures.write(new File(src, BIG), big);
        new File(src, "ゲーム/セーブ").mkdirs();
        List<String> args = new ArrayList<>(Arrays.asList("a", "-tzip", "-mm=Deflate64", "-mcp=932"));
        args.addAll(Arrays.asList(switches));
        args.addAll(Arrays.asList(new File(downloads, name).getPath(), "ゲーム"));
        Agvn7zzHost.run(src, args.toArray(new String[0]));
        return new File(downloads, name);
    }

    private AgvnUnpackException failure(File z, String password) {
        try {
            AgvnUnpack.extract(z, password, games, Agvn7zzHost.program(), new AgvnUnpackFixtures.Quiet());
        } catch (AgvnUnpackException e) {
            assertEquals("nothing left behind", 0, games.list().length);
            return e;
        }
        fail("unpacked");
        return null;
    }

    private void unpack(File z, String password) throws Exception {
        AgvnUnpackFixtures.Quiet seen = new AgvnUnpackFixtures.Quiet();
        AgvnUnpack.Result r = AgvnUnpack.extract(z, password, games, Agvn7zzHost.program(), seen);
        assertEquals(new File(games, "ゲーム"), r.dir);
        assertEquals(2, r.files);
        assertEquals("hiển thị", AgvnUnpackFixtures.read(new File(r.dir, "表示ソ.txt")));
        assertArrayEquals(big, AgvnUnpackFixtures.readBytes(new File(r.dir, "データ/背景.bin")));
        assertTrue(new File(r.dir, "セーブ").isDirectory());
        assertEquals(seen.total, seen.done);
        AgvnUnpackFixtures.delete(r.dir);
        assertEquals(0, games.list().length);
    }

    @Test
    public void theFilesGetTheirNames() throws Exception {
        unpack(pack("Hoa.zip"), null);
        pack("Bo.zip", "-v60k"); // Bo.zip.001...
        unpack(new File(downloads, "Bo.zip.002"), null);
        for (String lock : new String[]{"ZipCrypto", "AES256"}) {
            File locked = pack(lock + ".zip", "-mem=" + lock, "-pmat khau");
            assertEquals(Reason.NEED_PASSWORD, failure(locked, null).reason);
            assertEquals(Reason.WRONG_PASSWORD, failure(locked, "sai").reason);
            unpack(locked, "mat khau");
        }
    }

    @Test
    public void aBrokenFileIsNamedAndCancelLeavesNothing() throws Exception {
        File z = pack("Hoa.zip");
        byte[] bytes = AgvnUnpackFixtures.readBytes(z);
        for (int i = 100_000; i < 100_040; i++) bytes[i] ^= 0x55;
        AgvnUnpackException e = failure(AgvnUnpackFixtures.write(new File(downloads, "Hong.zip"), bytes), null);
        assertEquals(Reason.DAMAGED, e.reason);
        assertEquals(BIG, e.detail);
        try {
            AgvnUnpack.extract(z, null, games, Agvn7zzHost.program(), new AgvnUnpackFixtures.Quiet() {
                @Override
                public boolean cancelled() {
                    return done > 50_000;
                }
            });
            fail();
        } catch (AgvnUnpackException stopped) {
            assertEquals(Reason.CANCELLED, stopped.reason);
        }
        assertEquals(0, games.list().length);
    }
}
