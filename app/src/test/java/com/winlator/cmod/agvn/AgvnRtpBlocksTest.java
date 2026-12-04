/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.LZMAOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** The RTPs of RPG Maker 2000 and 2003 come out of their maker's NSIS installers, block by block, by the recipes. */
public class AgvnRtpBlocksTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final int DICT = 1 << 23;
    private final AtomicBoolean go = new AtomicBoolean();
    private final Map<String, byte[]> files = new LinkedHashMap<>();

    private static byte[] int32(int v) {
        return new byte[] {(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)};
    }

    /** A block as NSIS writes one: its length (top bit: packed), then the data, or LZMA properties and a stream. */
    private void block(ByteArrayOutputStream installer, StringBuilder lines, String path, byte[] content, boolean pack)
            throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        if (pack) {
            data.write(93);
            data.write(int32(DICT));
            LZMA2Options options = new LZMA2Options();
            options.setLcLp(3, 0);
            options.setPb(2);
            options.setDictSize(DICT);
            try (LZMAOutputStream lzma = new LZMAOutputStream(data, options, true)) { // with its end mark, as NSIS
                lzma.write(content);
            }
        } else {
            data.write(content);
        }
        if (path != null) {
            CRC32 crc = new CRC32();
            crc.update(content);
            lines.append(installer.size()).append('\t').append(content.length).append('\t')
                    .append(String.format("%08x", crc.getValue())).append('\t').append(path).append('\n');
            files.put(path, content);
        }
        installer.write(int32(pack ? data.size() | 0x80000000 : data.size()));
        installer.write(data.toByteArray());
    }

    /** An installer laid out as the maker's, and the recipe make-nsis-recipe.py would write for it. */
    private String made(File download, String entry) throws Exception {
        Random random = new Random(5);
        byte[] program = new byte[1024], sound = new byte[60_000], picture = new byte[5_000];
        random.nextBytes(program);
        random.nextBytes(picture);
        for (int i = 0; i < sound.length; i++) sound[i] = (byte) (i / 300); // packs well
        ByteArrayOutputStream installer = new ByteArrayOutputStream();
        StringBuilder lines = new StringBuilder();
        installer.write(program);
        block(installer, lines, null, new byte[900], true); // the installer's own header
        block(installer, lines, null, program, true); // $PLUGINSDIR/InstallOptions.dll, which the recipe leaves
        block(installer, lines, "Backdrop/Bridge.png", picture, false);
        block(installer, lines, "Sound/Absorb1.wav", sound, true);
        block(installer, lines, "Music/Airship.mid", new byte[] {'M', 'T', 'h', 'd'}, true);
        block(installer, lines, null, program, true); // uninst.exe
        block(installer, lines, "System/System.png", picture, false);
        byte[] exe = installer.toByteArray(), bytes = exe;
        if (!entry.isEmpty()) { // as RPG Maker 2003's download: the installer inside a .zip
            ByteArrayOutputStream zip = new ByteArrayOutputStream();
            try (ZipOutputStream out = new ZipOutputStream(zip)) {
                out.putNextEntry(new ZipEntry(entry));
                out.write(exe);
            }
            bytes = zip.toByteArray();
        }
        Files.write(download.toPath(), bytes);
        StringBuilder sha = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) sha.append(String.format("%02x", b));
        long total = 5_000 + 60_000 + 4 + 5_000;
        return "id=2000\nname=2000\nkind=nsis\nfile=made.exe\nsize=" + bytes.length + "\nsha256=" + sha + "\nentry="
                + entry + "\nprops=93\ndict=" + DICT + "\nstream=" + exe.length + "\nbytes=" + total + "\n" + lines;
    }

    @Test
    public void theFilesComeOutOfTheBlocksOfAnInstallerAndOfOneInAZip() throws Exception {
        for (String entry : new String[] {"", "setup.exe"}) {
            files.clear();
            File download = new File(tmp.newFolder(), "made.bin"), target = new File(tmp.newFolder(), "2000");
            AgvnRtpRecipe r = AgvnRtpRecipe.parse(made(download, entry));
            assertTrue(r.blocks());
            long[] told = new long[2];
            AgvnRtpUnpack.unpack(download, r, target, (done, total) -> {
                told[0] = done;
                told[1] = total;
            }, go);
            for (Map.Entry<String, byte[]> f : files.entrySet()) {
                assertArrayEquals(f.getKey(), f.getValue(), Files.readAllBytes(new File(target, f.getKey()).toPath()));
            }
            assertTrue(files.size() == 4 && told[0] == r.bytes && told[1] == r.bytes);
            assertFalse(new File(target.getPath() + ".part").exists());
        }
    }

    @Test
    public void anInstallerThatIsNotTheRecipesLeavesNothingBehind() throws Exception {
        File download = new File(tmp.newFolder(), "made.bin");
        String good = made(download, "");
        String[] bad = {good.replace("dict=" + DICT, "dict=" + (DICT / 2)), good.replace("props=93", "props=94"),
                good.replaceFirst("\t5000\t", "\t4999\t"), good.replaceFirst("\n(\\d+)\t5000\t", "\n1030\t5000\t"),
                good.replaceFirst("\t60000\t[0-9a-f]{8}", "\t60000\t00000000")};
        for (String recipe : bad) {
            File target = new File(tmp.newFolder(), "2000");
            try {
                AgvnRtpUnpack.unpack(download, AgvnRtpRecipe.parse(recipe), target, (done, total) -> { }, go);
                fail("unpacked by a recipe that is not this installer's");
            } catch (IOException expected) {
                assertFalse(target.exists() || new File(target.getPath() + ".part").exists());
            }
        }
    }

    private static AgvnRtpRecipe recipe(String id) throws IOException {
        File file = new File("src/main/assets/agvn/rtp/" + id + ".txt");
        return AgvnRtpRecipe.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void theAppsTwoRecipesAreWhole() throws Exception {
        Properties pins = new Properties();
        try (Reader in = Files.newBufferedReader(new File("../scripts/agvn/pins.txt").toPath())) {
            pins.load(in);
        }
        String[][] known = {{"2000", "rpg2000_rtp_installer.exe", "", "465"},
                {"2003", "rpg2003_rtp_installer.zip", "rpg2003_rtp_installer.exe", "675"}};
        for (String[] k : known) {
            AgvnRtpRecipe r = recipe(k[0]);
            assertEquals(k[0], r.id);
            assertEquals("the folder EasyRPG Player looks in, AGVN-Player/RTP/" + k[0], k[0], r.name);
            assertTrue(r.blocks());
            assertEquals(k[1], r.file);
            assertEquals(k[2], r.entry);
            assertEquals(pins.getProperty("rtp_" + k[0] + "_sha256"), r.sha256);
            assertEquals(Integer.parseInt(k[3]), r.items.size());
            long bytes = 0;
            for (AgvnRtpRecipe.Item item : r.items) {
                bytes += item.size;
                assertTrue(item.path, item.path.matches("[A-Za-z0-9]+/[^/]+\\.(png|wav|mid)")); // data, never a program
            }
            assertEquals(r.bytes, bytes);
            String license = new String(Files.readAllBytes(
                    new File("src/main/assets/agvn/rtp/" + k[0] + "-license.txt").toPath()), StandardCharsets.UTF_8);
            assertTrue(license.contains("RPG MAKER " + k[0] + " Runtime Package - End User License Agreement"));
        }
    }

    /** With AGVN_RTP_DOWNLOADS naming a folder that holds the maker's downloads: each unpacks by its recipe. */
    @Test
    public void theMakersInstallersUnpackByTheRecipes() throws Exception {
        String folder = System.getenv("AGVN_RTP_DOWNLOADS");
        Assume.assumeTrue("AGVN_RTP_DOWNLOADS is not set", folder != null && !folder.isEmpty());
        int unpacked = 0;
        for (String id : new String[] {"2000", "2003"}) {
            AgvnRtpRecipe r = recipe(id);
            File download = new File(folder, r.file);
            if (!download.isFile()) continue;
            assertTrue(r.file, AgvnPartFetch.verify(download, r.size, r.sha256, go));
            File target = new File(tmp.newFolder(), r.name);
            AgvnRtpUnpack.unpack(download, r, target, (done, total) -> { }, go);
            long bytes = 0;
            for (AgvnRtpRecipe.Item item : r.items) bytes += new File(target, item.path).length();
            assertEquals(r.bytes, bytes);
            assertTrue(new File(target, "System").isDirectory());
            assertEquals(100, AgvnEasyRpgRtp.own(target, r));
            unpacked++;
        }
        Assume.assumeTrue("no download of the maker in " + folder, unpacked > 0);
    }
}
