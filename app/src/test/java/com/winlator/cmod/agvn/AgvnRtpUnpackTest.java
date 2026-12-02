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

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

/** An RTP unpacked from its maker's installer by the app's recipe: made installers here, the real ones when given. */
public class AgvnRtpUnpackTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private final AtomicBoolean go = new AtomicBoolean();

    private File saved(AgvnRtpMade made) throws IOException {
        File f = new File(tmp.newFolder(), "made_rtp.bin");
        Files.write(f.toPath(), made.download);
        return f;
    }

    private static void same(AgvnRtpMade made, File target) throws IOException {
        for (Map.Entry<String, byte[]> e : made.files.entrySet()) {
            assertArrayEquals(e.getKey(), e.getValue(), Files.readAllBytes(new File(target, e.getKey()).toPath()));
        }
    }

    @Test
    public void theFilesComeOutOfAnInstallerAndOutOfOneInAZip() throws Exception {
        for (String entry : new String[]{"", "RTP/Setup.exe"}) {
            AgvnRtpMade made = new AgvnRtpMade(entry);
            File target = new File(tmp.newFolder(), "RTP/Standard");
            assertTrue(target.getParentFile().mkdirs());
            long[] last = {0, 0};
            AgvnRtpUnpack.unpack(saved(made), made.parsed(), target, (done, total) -> {
                last[0] = done;
                last[1] = total;
            }, go);
            same(made, target);
            assertEquals("the library and the uninstaller stay in the installer", 3, target.list().length);
            assertEquals(last[1], last[0]);
            assertEquals(130_003, last[1]);
            assertFalse(new File(target.getPath() + ".part").exists());
        }
    }

    @Test
    public void whatIsNotAsTheRecipeSaysLeavesNothingBehind() throws Exception {
        AgvnRtpMade made = new AgvnRtpMade("");
        File target = new File(tmp.newFolder(), "Standard");
        String good = made.recipe(AgvnRtpMade.CHUNK);
        String[] bad = {
                made.recipe(AgvnRtpMade.CHUNK + 1), // the mark is not there
                good.replace("props=93", "props=94"),
                good.replace("dict=" + AgvnRtpMade.DICT, "dict=" + (AgvnRtpMade.DICT * 2)),
                good.replaceFirst("\t40000\t[0-9a-f]{8}\t", "\t40000\t00000000\t"), // a file's bytes are others
                good.replace("entry=", "entry=Setup.exe"), // not a zip
        };
        for (String recipe : bad) {
            try {
                AgvnRtpUnpack.unpack(saved(made), AgvnRtpRecipe.parse(recipe), target, (done, total) -> { }, go);
                fail(recipe.substring(0, 200));
            } catch (IOException expected) {
                assertFalse(target.exists());
                assertFalse(new File(target.getPath() + ".part").exists());
            }
        }
        try {
            AgvnRtpUnpack.unpack(saved(made), made.parsed(), target, (done, total) -> { }, new AtomicBoolean(true));
            fail("stopped");
        } catch (AgvnPartFetch.Stopped expected) {
            assertFalse(target.exists());
        }
    }

    @Test
    public void whatThePlayerPutThereStays() throws Exception {
        AgvnRtpMade made = new AgvnRtpMade("");
        File target = new File(tmp.newFolder(), "Standard");
        File own = new File(target, "Graphics/Titles/001-Title01.jpg"), more = new File(target, "Graphics/mine.png");
        assertTrue(own.getParentFile().mkdirs());
        Files.write(own.toPath(), "the player's own".getBytes(StandardCharsets.UTF_8));
        Files.write(more.toPath(), new byte[]{1});
        AgvnRtpUnpack.unpack(saved(made), made.parsed(), target, (done, total) -> { }, go);
        assertEquals("the player's own", new String(Files.readAllBytes(own.toPath()), StandardCharsets.UTF_8));
        assertTrue(more.isFile());
        assertArrayEquals(made.files.get("Audio/BGM/001-Battle01.mid"),
                Files.readAllBytes(new File(target, "Audio/BGM/001-Battle01.mid").toPath()));
        assertTrue(new File(target, "Graphics/Windowskins/001-Blue01.png").isFile());
        assertFalse(new File(target.getPath() + ".part").exists());

        File empty = new File(tmp.newFolder(), "Standard"); // a folder made and never filled is replaced
        assertTrue(empty.mkdirs());
        AgvnRtpUnpack.unpack(saved(made), made.parsed(), empty, (done, total) -> { }, go);
        same(made, empty);
    }

    @Test
    public void aRecipeMustKeepItsFilesInTheRtpFolder() throws Exception {
        AgvnRtpMade made = new AgvnRtpMade("");
        String good = made.recipe(AgvnRtpMade.CHUNK);
        assertEquals(4, AgvnRtpRecipe.parse(good).items.size());
        assertEquals("https://assets.rpgmakerweb.com/made_rtp.bin", AgvnRtpRecipe.parse(good).url());
        String[] bad = {
                good.replace("Fonts/empty.ttf", "../Fonts/empty.ttf"), good.replace("Fonts/empty.ttf", "/sdcard/x"),
                good.replace("Fonts/empty.ttf", "Fonts\\..\\..\\x"), good.replace("Fonts/empty.ttf", "C:/x"),
                good.replace("name=Standard", "name=../Standard"), good.replace("name=Standard", "name=a/b"),
                good.replace("file=made_rtp.bin", "file=../made_rtp.bin?x"), good.replace("sha256=", "sha256=zz"),
                good.replaceFirst("\n1000\t", "\n1000000\t"), // files out of order: the stream is read once
                good.replaceFirst("stream=\\d+", "stream=5"), good + "what is this\n",
                good.replace("chunk=777", "chunk=x"),
                "", "id=made\nname=Standard\n",
        };
        for (String recipe : bad) {
            try {
                AgvnRtpRecipe.parse(recipe);
                fail(recipe.length() > 300 ? recipe.substring(recipe.length() - 300) : recipe);
            } catch (IOException expected) {
                // refused
            }
        }
    }

    /** The three recipes of the app are whole, and name the maker's files as scripts/agvn/pins.txt has them. */
    @Test
    public void theAppsRecipesAreWhole() throws Exception {
        Properties pins = new Properties();
        try (Reader in = Files.newBufferedReader(new File("../scripts/agvn/pins.txt").toPath())) {
            pins.load(in);
        }
        String[][] known = {{"xp", "Standard", "xp_rtp104e.exe", "881"}, {"vx", "RPGVX", "vx_rtp102e.zip", "440"},
                {"ace", "RPGVXAce", "RPGVXAce_RTP.zip", "779"}};
        for (String[] k : known) {
            AgvnRtpRecipe r = recipe(k[0]);
            assertEquals(k[0], r.id);
            assertEquals(k[1], r.name);
            assertEquals(k[2], r.file);
            assertEquals(pins.getProperty("rtp_" + k[0] + "_sha256"), r.sha256);
            assertEquals(Integer.parseInt(k[3]), r.items.size());
            long bytes = 0;
            boolean graphics = false;
            for (AgvnRtpRecipe.Item item : r.items) {
                bytes += item.size;
                graphics |= item.path.startsWith("Graphics/"); // what makes a folder an RTP (AgvnRgssGame.findRtp)
                assertTrue(item.path, item.path.matches("(Graphics|Audio|Fonts)/.+"));
            }
            assertTrue(graphics);
            assertEquals(r.bytes, bytes);
            assertTrue(new File("src/main/assets/agvn/rtp/" + k[0] + "-license.txt").length() > 3000);
        }
    }

    private static AgvnRtpRecipe recipe(String id) throws IOException {
        File file = new File("src/main/assets/agvn/rtp/" + id + ".txt");
        return AgvnRtpRecipe.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    /** With AGVN_RTP_DOWNLOADS naming a folder that holds the maker's downloads: each unpacks by its recipe. */
    @Test
    public void theMakersInstallersUnpackByTheRecipes() throws Exception {
        String folder = System.getenv("AGVN_RTP_DOWNLOADS");
        Assume.assumeTrue("AGVN_RTP_DOWNLOADS is not set", folder != null && !folder.isEmpty());
        int unpacked = 0;
        for (String id : new String[]{"xp", "vx", "ace"}) {
            AgvnRtpRecipe r = recipe(id);
            File download = new File(folder, r.file);
            if (!download.isFile()) continue;
            assertTrue(r.file, AgvnPartFetch.verify(download, r.size, r.sha256, go));
            File target = new File(tmp.newFolder(), r.name);
            AgvnRtpUnpack.unpack(download, r, target, (done, total) -> { }, go);
            long bytes = 0;
            for (AgvnRtpRecipe.Item item : r.items) bytes += new File(target, item.path).length();
            assertEquals(r.bytes, bytes);
            assertTrue(new File(target, "Graphics").isDirectory());
            unpacked++;
        }
        Assume.assumeTrue("no download of the maker in " + folder, unpacked > 0);
    }
}
