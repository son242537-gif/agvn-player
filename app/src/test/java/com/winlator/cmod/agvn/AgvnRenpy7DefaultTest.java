/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.zip.Deflater;

/** Which new Ren'Py 6 or 7 games "Thêm game" may put on "Chạy nhẹ" by itself, once {@link AgvnRenpy7Default#ON}. */
public class AgvnRenpy7DefaultTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** A compiled script as Ren'Py 6.18 to 7.8 writes it: its first slot at byte 46, a pickle under zlib. */
    private static byte[] rpyc(int firstByte) {
        byte[] pickle = {(byte) firstByte, 2, '}', 'q', 1, '.'};
        byte[] packed = zlib(pickle);
        ByteBuffer out = ByteBuffer.allocate(46 + packed.length).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RENPY RPC2".getBytes(StandardCharsets.US_ASCII)).putInt(1).putInt(46).putInt(packed.length);
        out.position(46);
        out.put(packed);
        return out.array();
    }

    private static byte[] zlib(byte[] data) {
        Deflater deflater = new Deflater();
        deflater.setInput(data);
        deflater.finish();
        byte[] out = new byte[data.length + 64];
        return Arrays.copyOf(out, deflater.deflate(out));
    }

    private static void write(File dir, String path, byte[] data) throws Exception {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
    }

    /** A Ren'Py archive with the one file {@code name}, which holds {@code data}. */
    private static byte[] rpa(String name, byte[] data) throws Exception {
        ByteArrayOutputStream index = new ByteArrayOutputStream();
        index.write(new byte[]{(byte) 0x80, 2, '}', 'X', (byte) name.length(), 0, 0, 0});
        index.write(name.getBytes(StandardCharsets.US_ASCII));
        index.write(new byte[]{']', '(', 'K', 25, 'M', (byte) data.length, (byte) (data.length >> 8), 'U', 0, 't', 'a', 's', '.'});
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(String.format("RPA-2.0 %016x\n", 25 + data.length).getBytes(StandardCharsets.US_ASCII));
        out.write(data);
        out.write(zlib(index.toByteArray()));
        return out.toByteArray();
    }

    /** What a build of Ren'Py 7.3 or 7.4 has: loose scripts, pictures in an archive. */
    private File game(String name, String version) throws Exception {
        File dir = tmp.newFolder(name);
        write(dir, "Mau.exe", new byte[]{'M', 'Z'});
        write(dir, "Mau.py", new byte[0]);
        write(dir, "lib/windows-i686/python.exe", new byte[0]);
        if (version != null) write(dir, "game/script_version.txt", version.getBytes(StandardCharsets.US_ASCII));
        write(dir, "game/script.rpyc", rpyc(0x80));
        write(dir, "game/tl/vietnamese/script.rpyc", rpyc(0x80));
        write(dir, "game/images.rpa", rpa("images/bg.png", new byte[300]));
        write(dir, "game/helper.py", new byte[0]);
        write(dir, "game/LICENSE", new byte[0]);
        return dir;
    }

    @Test
    public void aPlainGameOfRenpy6Or7Fits() throws Exception {
        for (String version : new String[]{"(6, 99, 14)", "(7, 3, 5)", "(7, 4, 11)", "(7, 8, 7)\n"})
            assertTrue(version, AgvnRenpy7Default.fits(game("g" + version.replaceAll("\\D", ""), version)));
        File packed = game("packed", "(7, 4, 4)");
        write(packed, "game/scripts.rpa", rpa("script.rpyc", rpyc(0x80)));
        assertTrue(AgvnRenpy7Default.fits(packed));
        File sources = game("sources", "(7, 7, 3)");
        assertTrue(new File(sources, "game/script.rpyc").delete());
        assertTrue("scripts not compiled yet: Ren'Py does it", AgvnRenpy7Default.fits(sources));
    }

    @Test
    public void aVersionThatIsNotToldOrLaterStaysOnWindows() throws Exception {
        assertFalse("Ren'Py would run it as one made with 7.8.7", AgvnRenpy7Default.fits(game("none", null)));
        assertFalse(AgvnRenpy7Default.fits(game("later", "(7, 9, 0)")));
        assertFalse(AgvnRenpy7Default.fits(game("eight", "(8, 3, 7)")));
        assertFalse(AgvnRenpy7Default.fits(tmp.newFolder("empty")));
    }

    @Test
    public void whatOnlyTheGamesOwnRenpyReadsStaysOnWindows() throws Exception {
        File script = game("script", "(7, 4, 4)");
        write(script, "game/tl/vietnamese/script.rpyc", rpyc('x'));
        assertFalse("a script packed once more than Ren'Py does", AgvnRenpy7Default.fits(script));
        write(script, "game/tl/vietnamese/script.rpyc", "OWN RPC200000000000000000000000000000000000000000".getBytes());
        assertFalse(AgvnRenpy7Default.fits(script));
        write(script, "game/tl/vietnamese/script.rpyc", "RENPY RPC2".getBytes());
        assertFalse("cut short", AgvnRenpy7Default.fits(script));
        File archive = game("archive", "(7, 4, 4)");
        write(archive, "game/images.rpa", "an archive of the game's own kind".getBytes());
        assertFalse(AgvnRenpy7Default.fits(archive));
        File packed = game("inside", "(7, 4, 4)");
        write(packed, "game/scripts.rpa", rpa("script.rpyc", rpyc('x')));
        assertFalse(AgvnRenpy7Default.fits(packed));
        assertTrue("an old one: the pickle under zlib alone", AgvnRenpy7Default.compiled(zlib(new byte[]{(byte) 0x80, 2, '.'})));
        assertFalse(AgvnRenpy7Default.compiled(null));
    }

    @Test
    public void whatNeedsWindowsStaysOnWindows() throws Exception {
        File live2d = game("live2d", "(7, 4, 4)");
        write(live2d, "game/images/nv/nv.moc3", new byte[0]);
        assertFalse("no Live2D library here", AgvnRenpy7Default.fits(live2d));
        File packed = game("live2dpacked", "(7, 4, 4)");
        write(packed, "game/images.rpa", rpa("images/nv/nv.moc3", new byte[300]));
        assertFalse(AgvnRenpy7Default.fits(packed));
        for (String file : new String[]{"game/steam/steam_api.dll", "game/_ssl.PYD", "game/python-packages/six.py"}) {
            File dir = game("f" + file.length(), "(7, 4, 4)");
            write(dir, file, new byte[0]);
            assertFalse(file, AgvnRenpy7Default.fits(dir));
        }
    }

    /** Only a game new to the library is looked at, and none while the switch is off. */
    @Test
    public void onlyANewGameWithNoWordAgainstIt() throws Exception {
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(game("new", "(7, 4, 4)"));
        assertEquals(GameExeResolver.Engine.RENPY, c.engine);
        assertTrue(AgvnRenpy7Default.asks(true, c, false));
        assertFalse("the switch is off", AgvnRenpy7Default.asks(false, c, false));
        assertFalse("in the library already", AgvnRenpy7Default.asks(true, c, true));
        c.profile.runner = AgvnHtmlGame.RUNNER_WINE;
        assertFalse("its profile says Windows", AgvnRenpy7Default.asks(true, c, false));
        File bat = game("bat", "(7, 4, 4)");
        write(bat, "start.bat", new byte[0]);
        assertFalse("a .bat the player picked", AgvnRenpy7Default.asks(true,
                AgvnGameImporter.load(bat, AgvnProfileCatalog.EMPTY, "start.bat"), false));
    }
}
