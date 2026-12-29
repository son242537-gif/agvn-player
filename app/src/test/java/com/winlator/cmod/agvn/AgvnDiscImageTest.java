/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

/** The image of a game's disc (.iso), unpacked like an archive. */
public class AgvnDiscImageTest {
    private static final int SECTOR = 2048;
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** A disc with Joliet names as Windows writes them: {@code file} at the top, {@code inner} in the folder {@code dir}. */
    private static byte[] disc(String file, String dir, String inner, byte[] content) {
        int root = 19, sub = 20, data = 21;
        ByteBuffer iso = ByteBuffer.allocate((data + 2) * SECTOR);
        for (int volume = 0; volume < 3; volume++) {
            int at = (16 + volume) * SECTOR;
            iso.position(at);
            iso.put((byte) (volume == 2 ? 255 : volume + 1)).put("CD001".getBytes(StandardCharsets.US_ASCII)).put((byte) 1);
            if (volume == 2) break;
            iso.position(at + 80);
            both(iso, data + 2);
            iso.position(at + 88);
            if (volume == 1) iso.put("%/E".getBytes(StandardCharsets.US_ASCII)); // the escape that says Joliet
            iso.position(at + 120);
            both16(iso, 1);
            both16(iso, 1);
            both16(iso, SECTOR);
            iso.position(at + 156);
            iso.put(record(new byte[1], root, SECTOR, true));
            iso.put(at + 881, (byte) 1);
        }
        iso.position(root * SECTOR);
        iso.put(record(new byte[]{0}, root, SECTOR, true)).put(record(new byte[]{1}, root, SECTOR, true));
        iso.put(record(name(file + ";1"), data, content.length, false)).put(record(name(dir), sub, SECTOR, true));
        iso.position(sub * SECTOR);
        iso.put(record(new byte[]{0}, sub, SECTOR, true)).put(record(new byte[]{1}, root, SECTOR, true));
        iso.put(record(name(inner + ";1"), data + 1, content.length, false));
        iso.position(data * SECTOR);
        iso.put(content);
        iso.position((data + 1) * SECTOR);
        iso.put(content);
        return iso.array();
    }

    private static byte[] name(String text) {
        return text.getBytes(StandardCharsets.UTF_16BE);
    }

    private static byte[] record(byte[] name, int sector, int size, boolean dir) {
        ByteBuffer b = ByteBuffer.allocate((33 + name.length + 1) / 2 * 2);
        b.put((byte) b.capacity()).put((byte) 0);
        both(b, sector);
        both(b, size);
        b.put(new byte[]{104, 1, 1, 0, 0, 0, 0}).put((byte) (dir ? 2 : 0)).put(new byte[2]);
        both16(b, 1);
        b.put((byte) name.length).put(name);
        return b.array();
    }

    /** A number twice, as the disc's format has it: low byte first, then high byte first. */
    private static void both(ByteBuffer b, int n) {
        b.order(ByteOrder.LITTLE_ENDIAN).putInt(n).order(ByteOrder.BIG_ENDIAN).putInt(n);
    }

    private static void both16(ByteBuffer b, int n) {
        b.order(ByteOrder.LITTLE_ENDIAN).putShort((short) n).order(ByteOrder.BIG_ENDIAN).putShort((short) n);
    }

    private File iso(String name) throws Exception {
        return AgvnUnpackFixtures.write(new File(tmp.getRoot(), "Download/" + name), disc("ゲーム.exe", "データ", "背景.bmp", AgvnUnpackFixtures.bytes("MZ nội dung")));
    }

    @Test
    public void aDiscIsToldByItsMarkOrItsName() throws Exception {
        File z = iso("Hoa.iso");
        AgvnArchiveKind.Volumes v = AgvnArchiveKind.resolve(z);
        assertEquals(AgvnArchiveKind.Type.ISO, v.type);
        assertEquals("Hoa", v.baseName);
        assertEquals(Collections.singletonList(z.getAbsoluteFile()), v.files);
        assertEquals("opened from another app, without a name", AgvnArchiveKind.Type.ISO, AgvnArchiveKind.sniff(iso("tai-ve")));
        assertEquals("the bytes come first", AgvnArchiveKind.Type.RAR, AgvnArchiveKind.resolve(
                AgvnUnpackFixtures.write(new File(tmp.getRoot(), "Rar.iso"), new byte[]{'R', 'a', 'r', '!', 0x1A, 7, 1, 0})).type);
        assertEquals("a big file of something else", AgvnArchiveKind.Type.UNKNOWN,
                AgvnArchiveKind.sniff(AgvnUnpackFixtures.write(new File(tmp.getRoot(), "phim.mp4"), new byte[40_000])));
        assertEquals(Arrays.asList("Hoa.iso", "Hoa.zip"), AgvnArchiveKind.pickable(new String[]{"Hoa.iso", "Hoa.mdf", "Hoa.mds", "Hoa.zip"}));
    }

    /** As often one of a console's games: "Thêm từ tệp nén" lists it, the app does not ask about it by itself. */
    @Test
    public void aDiscInDownloadIsNotOffered() {
        long now = 1_000_000_000L, size = AgvnNewArchives.MIN_BYTES;
        AgvnNewArchives.Entry disc = new AgvnNewArchives.Entry("Hoa.iso", size, now - 60_000), zip = new AgvnNewArchives.Entry("Lan.zip", size, now - 90_000);
        assertNull(AgvnNewArchives.decide(Collections.singletonList(disc), Collections.emptySet(), false, now).offer);
        assertEquals(zip, AgvnNewArchives.decide(Arrays.asList(disc, zip), Collections.emptySet(), false, now).offer);
    }

    @Test
    public void aDiscIsUnpackedWithItsNames() throws Exception {
        Assume.assumeTrue("no 7zz for this machine", Agvn7zzHost.program() != null);
        Assume.assumeTrue("ゲーム".equals(AgvnUnpackFixtures.name("ゲーム", "")));
        File games = tmp.newFolder("AGVN"), z = iso("Hoa.iso");
        AgvnUnpack.Result r = AgvnUnpack.extract(z, null, games, Agvn7zzHost.program(), new AgvnUnpackFixtures.Quiet());
        assertEquals(new File(games, "Hoa"), r.dir);
        assertEquals("MZ nội dung", AgvnUnpackFixtures.read(new File(r.dir, "ゲーム.exe")));
        assertEquals("MZ nội dung", AgvnUnpackFixtures.read(new File(r.dir, "データ/背景.bmp")));
        assertTrue(new File(r.dir, AgvnUnpack.NOMEDIA).isFile());
        assertFalse(new File(r.dir, "背景.bmp").exists());
        try { // an image of a kind 7-Zip does not read (a copy program's own), named .iso
            AgvnUnpack.extract(AgvnUnpackFixtures.write(new File(tmp.getRoot(), "La.iso"), new byte[80_000]), null, games,
                    Agvn7zzHost.program(), new AgvnUnpackFixtures.Quiet());
            fail("unpacked");
        } catch (AgvnUnpackException e) {
            assertEquals(Reason.NOT_ARCHIVE, e.reason);
        }
    }
}
