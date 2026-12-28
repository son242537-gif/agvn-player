/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import com.winlator.cmod.agvn.AgvnSystemInstall.Failure;
import com.winlator.cmod.agvn.AgvnSystemInstall.Problem;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The app's own system on a full phone, from a damaged package, closed midway, installed again and upgraded. */
public class AgvnSystemInstallTest {
    private static final long MB = 1 << 20, SPARE = 20 * MB;
    private static final String SYSTEM = "imagefs.tar.zst", PROTON = "proton-9.0-arm64ec.tar.zst", DRIVER = "graphics_driver/v863.tzst";
    /** Each package's files, "path megabytes". */
    private static final String[] IN_SYSTEM = {"usr/lib/libc.so 20", "usr/bin/box64 8", "opt/winetricks 2"},
            IN_PROTON = {"bin/wine 4", "lib/wine/ntdll.so 8"}, IN_DRIVER = {"meta.json 1", "vulkan.so 3"};

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File root, driver;
    private ImageFs image;

    @Before
    public void phone() {
        root = new File(tmp.getRoot(), "imagefs");
        driver = new File(tmp.getRoot(), "contents/adrenotools/v863");
        image = ImageFs.find(root);
    }

    /** Android takes the app away: nothing of the install runs any more. */
    private static final class Closed extends Error {}

    /** One start of the app on a phone with {@code room} MB for it. */
    private final class App extends AgvnSystemInstall {
        final long room;
        /** The files unpacked, by name; at "name" of {@link #stopAt} half of it is written and {@link #how} is thrown. */
        final List<String> written = new ArrayList<>();
        String stopAt = "";
        Throwable how;
        int replaced;

        App(long room, String boot) {
            this(room, boot, 100);
        }

        App(long room, String boot, long packed) {
            super(22, boot, Arrays.asList(AgvnSystemPart.system(SYSTEM, root, 100, 30 * MB),
                    AgvnSystemPart.in(new File(root, "opt/proton-9.0-arm64ec"), PROTON, packed, 12 * MB),
                    AgvnSystemPart.in(driver, DRIVER, 10, 4 * MB)));
            this.room = room * MB;
        }

        App stop(String at, Throwable how) {
            stopAt = at;
            this.how = how;
            return this;
        }

        @Override
        long free() {
            return room - used(tmp.getRoot());
        }

        @Override
        void unpack(AgvnSystemPart part, OnExtractFileListener each) throws IOException {
            for (String line : part.asset.equals(SYSTEM) ? IN_SYSTEM : part.asset.equals(PROTON) ? IN_PROTON : IN_DRIVER) {
                String name = line.split(" ")[0];
                long size = Long.parseLong(line.split(" ")[1]) * MB;
                boolean stop = name.equals(stopAt);
                if (stop && how instanceof IOException && !how.getMessage().contains("ENOSPC")) throw (IOException) how;
                File file = each.onExtractFile(new File(part.folder, name), size);
                if (file == null) continue;
                put(file, stop ? size / 2 : size);
                if (stop && how instanceof IOException) throw (IOException) how;
                if (stop) throw (Error) how;
                written.add(file.getName());
            }
        }

        @Override
        void replaced() {
            replaced++;
            assertFalse("the mark comes last", image.isValid());
        }
    }

    private static long used(File f) {
        File[] files = f.listFiles();
        if (files == null) return f.length();
        long sum = 0;
        for (File in : files) sum += used(in);
        return sum;
    }

    private static void put(File file, long size) throws IOException {
        file.getParentFile().mkdirs();
        try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
            f.setLength(size);
        }
    }

    private void assertWhole() {
        assertTrue(image.isValid());
        assertEquals(22, image.getVersion());
        assertEquals(20 * MB, new File(root, "usr/lib/libc.so").length());
        assertEquals(2 * MB, new File(root, "opt/winetricks").length());
        assertEquals(8 * MB, new File(root, "opt/proton-9.0-arm64ec/lib/wine/ntdll.so").length());
        assertEquals(3 * MB, new File(driver, "vulkan.so").length());
        assertFalse("nothing left to go on with", new File(root, ".winlator/.install").exists());
    }

    /** The system of the app before, {@code version}, with a game's environment and a Proton the player downloaded. */
    private void old(int version) throws IOException {
        put(new File(root, "usr/lib/old.so"), 10 * MB);
        put(new File(root, "opt/proton-9.0-arm64ec/bin/wine"), 5 * MB);
        put(new File(root, "opt/proton-10.0-5-arm64ec/bin/wine"), 6 * MB);
        put(new File(root, "home/xuser-1/.wine/drive_c/save.dat"), MB);
        image.createImgVersionFile(version);
    }

    private void assertOldStays(int version) {
        assertEquals(version, image.getVersion());
        assertEquals(10 * MB, new File(root, "usr/lib/old.so").length());
        assertEquals(5 * MB, new File(root, "opt/proton-9.0-arm64ec/bin/wine").length());
    }

    private void assertPlayersOwnStays() {
        assertEquals(6 * MB, new File(root, "opt/proton-10.0-5-arm64ec/bin/wine").length());
        assertEquals(MB, new File(root, "home/xuser-1/.wine/drive_c/save.dat").length());
    }

    @Test
    public void theFirstStartOfAPhoneWithRoom() {
        App app = new App(70, "1");
        assertNull(app.run(false, SPARE));
        assertWhole();
        assertFalse(app.cutOff);
        assertEquals(1, app.replaced);
        App next = new App(70, "1");
        assertNull(next.run(false, SPARE));
        assertTrue("all of it is there", next.written.isEmpty());
        assertEquals(0, next.replaced);
    }

    @Test
    public void aPhoneWithoutRoomIsToldHowMuchBeforeAnythingIsWritten() {
        App app = new App(60, "1");
        Failure f = app.run(false, SPARE);
        assertEquals(Problem.NO_SPACE, f.problem);
        assertEquals((30 + 12 + 4) * MB + SPARE, f.need);
        assertEquals(60 * MB, f.free);
        assertTrue(app.written.isEmpty());
        assertFalse(root.exists());
    }

    @Test
    public void fullMidwayThenOnFromThePartsThatAreDone() {
        Failure f = new App(70, "1").stop("lib/wine/ntdll.so", new IOException("write failed: ENOSPC (No space left on device)")).run(false, SPARE);
        assertEquals(Problem.NO_SPACE, f.problem);
        assertEquals(PROTON, f.asset);
        assertTrue("more than there is", f.need > f.free);
        assertFalse("half a Proton looks installed", new File(root, "opt/proton-9.0-arm64ec").exists());
        assertFalse(image.isValid());
        f = new App(45, "1").run(false, SPARE);
        assertEquals("only what is missing is asked for", 12 * MB + 4 * MB + SPARE, f.need);
        App again = new App(70, "1");
        assertNull(again.run(false, SPARE));
        assertEquals("[wine, ntdll.so, meta.json, vulkan.so]", again.written.toString());
        assertFalse("it had not been closed", again.cutOff);
        assertWhole();
    }

    @Test
    public void aDamagedPackageIsCalledThat() {
        Failure f = new App(700, "1").stop("lib/wine/ntdll.so", new IOException("Truncated source")).run(false, SPARE);
        assertEquals(Problem.DAMAGED, f.problem);
        assertEquals(PROTON, f.asset);
        assertTrue(f.detail, f.detail.contains("Truncated source"));
        assertFalse(image.isValid());
        assertFalse(new File(root, "opt/proton-9.0-arm64ec").exists());
        // the app is installed over this one, with a package that is whole: another size
        App fixed = new App(700, "1", 101);
        assertNull(fixed.run(false, SPARE));
        assertEquals("[wine, ntdll.so, meta.json, vulkan.so]", fixed.written.toString());
        assertWhole();
    }

    @Test
    public void closedMidwayGoesOnWithTheFilesThatAreThere() {
        try {
            new App(700, "7").stop("usr/bin/box64", new Closed()).run(false, SPARE);
            fail();
        } catch (Closed expected) {
        }
        assertFalse(image.isValid());
        App next = new App(700, "7");
        assertNull(next.run(false, SPARE));
        assertTrue(next.cutOff);
        assertEquals("the half one again, the one before it not", "[box64, winetricks, wine, ntdll.so, meta.json, vulkan.so]", next.written.toString());
        assertWhole();
    }

    @Test
    public void afterThePhoneWasOffTheHalfPartBeginsAgain() {
        for (String at : new String[]{"usr/bin/box64", "lib/wine/ntdll.so"}) {
            image.getImgVersionFile().delete();
            try {
                new App(700, "7").stop(at, new Closed()).run(true, SPARE);
                fail();
            } catch (Closed expected) {
            }
            App next = new App(700, "8"); // a file's last pages may never have reached the storage
            assertNull(next.run(false, SPARE));
            assertTrue(next.cutOff);
            assertEquals(at.startsWith("usr") ? "[libc.so, box64, winetricks, wine, ntdll.so, meta.json, vulkan.so]"
                    : "[wine, ntdll.so, meta.json, vulkan.so]", next.written.toString());
            assertWhole();
        }
    }

    @Test
    public void anUpgradeKeepsWhatIsThePlayers() throws Exception {
        old(21);
        App app = new App(700, "1");
        assertNull(app.run(false, SPARE));
        assertWhole();
        assertPlayersOwnStays();
        assertFalse(new File(root, "usr/lib/old.so").exists());
        assertEquals("the app's own Proton is the new one", 4 * MB, new File(root, "opt/proton-9.0-arm64ec/bin/wine").length());
        assertEquals(1, app.replaced);
    }

    @Test
    public void anUpgradeOnAFullPhoneLeavesTheSystemThatWorks() throws Exception {
        old(21);
        Failure f = new App(50, "1").run(false, SPARE);
        assertEquals(Problem.NO_SPACE, f.problem);
        assertEquals("the old one's 15 MB are free then", (30 - 10) * MB + (12 - 5) * MB + 4 * MB + SPARE, f.need, 1000);
        assertOldStays(21);
        assertPlayersOwnStays();
        // the same for a package that is not in the APK
        assertEquals(Problem.DAMAGED, new App(700, "1", 0).run(false, SPARE).problem);
        assertOldStays(21);
    }

    @Test
    public void anUpgradeFromADamagedPackageIsNotMarkedInstalled() throws Exception {
        for (String at : new String[]{"lib/wine/ntdll.so", "vulkan.so"}) { // Proton, a driver: both were passed over
            old(21);
            Failure f = new App(700, "1").stop(at, new IOException("Corrupted TAR archive.")).run(false, SPARE);
            assertEquals(Problem.DAMAGED, f.problem);
            assertFalse("the next start goes on", image.isValid());
            assertPlayersOwnStays();
            assertNull(new App(700, "1").run(false, SPARE));
            assertWhole();
            assertPlayersOwnStays();
            image.getImgVersionFile().delete();
        }
    }

    @Test
    public void installedAgainItIsAllNew() throws Exception {
        old(22);
        assertEquals(Problem.NO_SPACE, new App(50, "1").run(true, SPARE).problem);
        assertOldStays(22);
        try {
            new App(700, "1").stop("bin/wine", new Closed()).run(true, SPARE);
            fail();
        } catch (Closed expected) {
        }
        assertFalse("closed midway: not whole", image.isValid());
        App next = new App(700, "1");
        assertNull(next.run(false, SPARE));
        assertTrue(next.cutOff);
        assertFalse(next.written.contains("libc.so"));
        assertWhole();
        assertPlayersOwnStays();
        App again = new App(700, "1");
        assertNull(again.run(true, SPARE));
        assertEquals(7, again.written.size());
        assertWhole();
    }

    @Test
    public void aWholeSystemWithoutItsProtonGetsOnlyThat() throws Exception {
        assertNull(new App(700, "1").run(false, SPARE));
        assertTrue(new File(root, "opt/proton-9.0-arm64ec/bin/wine").delete());
        assertTrue(new File(root, "opt/proton-9.0-arm64ec/lib/wine/ntdll.so").delete());
        deleteEmpty(new File(root, "opt/proton-9.0-arm64ec"));
        try {
            new App(700, "1").stop("lib/wine/ntdll.so", new Closed()).run(false, SPARE);
            fail();
        } catch (Closed expected) {
        }
        assertTrue("the next start sees it", AgvnSystemInstall.stateFile(image).isFile());
        App next = new App(700, "2"); // half of it is there: not taken for a whole one
        assertNull(next.run(false, SPARE));
        assertEquals("[wine, ntdll.so]", next.written.toString());
        assertEquals("the games' environments keep their files", 0, next.replaced);
        assertWhole();
    }

    private static void deleteEmpty(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) deleteEmpty(f);
        dir.delete();
    }

    @Test
    public void aMarkCutOffAsItWasWrittenIsNoVersion() throws Exception {
        old(22);
        Files.write(image.getImgVersionFile().toPath(), new byte[0]);
        assertEquals(0, image.getVersion()); // it threw, at every start of the app
        assertNull(new App(700, "1").run(false, SPARE));
        assertWhole();
        assertPlayersOwnStays();
    }

    @Test
    public void whyItStopped() {
        long room = 1L << 30;
        assertEquals(Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("write failed: ENOSPC (No space left on device)"), room));
        assertEquals(Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("x", new IOException("open failed: EDQUOT (Quota exceeded)")), room));
        assertEquals("whatever it says, there is no room", Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("Truncated source"), 1000));
        assertEquals(Problem.OTHER, AgvnSystemInstall.problem(new IOException("write failed: EIO (I/O error)"), room));
        assertEquals(Problem.OTHER, AgvnSystemInstall.problem(new IOException("Allocation error : not enough memory"), room));
        for (String said : new String[]{"Truncated source", "Restored data doesn't match checksum", "Truncated TAR archive", "imagefs.tar.zst", null})
            assertEquals(said, Problem.DAMAGED, AgvnSystemInstall.problem(new IOException(said), room));
        assertEquals(Problem.DAMAGED, AgvnSystemInstall.problem(new IllegalArgumentException("Invalid byte 5 at offset 3"), room));
    }

    @Test
    public void anArchiveSaysWhyItStopped() throws Exception {
        File in = tmp.newFolder("in"), out = tmp.newFolder("out"), tar = new File(tmp.getRoot(), "a.tar.xz");
        byte[] text = new byte[200_000];
        new java.util.Random(7).nextBytes(text);
        Files.write(new File(in, "file.bin").toPath(), text);
        TarCompressorUtils.compress(TarCompressorUtils.Type.XZ, in, tar, 1);
        byte[] whole = Files.readAllBytes(tar.toPath());
        TarCompressorUtils.unpack(TarCompressorUtils.Type.XZ, new ByteArrayInputStream(whole), out, null);
        assertEquals(text.length, new File(out, "in/file.bin").length());
        assertTrue(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, tar, out));
        byte[] half = Arrays.copyOf(whole, whole.length / 2);
        try {
            TarCompressorUtils.unpack(TarCompressorUtils.Type.XZ, new ByteArrayInputStream(half), out, null);
            fail("cut short");
        } catch (IOException e) {
            assertEquals(Problem.DAMAGED, AgvnSystemInstall.problem(e, 1L << 30));
        }
        Files.write(tar.toPath(), half);
        assertFalse(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, tar, out));
    }

    /** Their unpacked sizes in AgvnSystemSetup were measured on these very packages: 7z x -so package | tar tv. */
    @Test
    public void thePackagesAreTheOnesMeasured() {
        File assets = new File("src/main/assets"), proton = new File(assets, PROTON);
        assumeTrue("downloaded by the build", new File(assets, SYSTEM).isFile() && proton.isFile());
        assertEquals(SYSTEM + " has changed: measure it again", AgvnSystemSetup.SYSTEM_PACKED, new File(assets, SYSTEM).length());
        assertEquals(PROTON + " has changed: measure it again", AgvnSystemSetup.PROTON_PACKED, proton.length());
    }

    @Test
    public void onlyTheEnvironmentThatWasBeingMadeIsRemoved() throws Exception {
        File home = new File(root, "home"), note = new File(tmp.getRoot(), "note");
        put(new File(home, "xuser-1/.wine/drive_c/windows/a.dll"), MB);
        AgvnFirstContainer.dropCutOff(note, home);
        assertTrue("nothing says it was being made", new File(home, "xuser-1").exists());
        for (String name : new String[]{"", ".", "..", "xuser", "../home", "xuser-2"}) {
            Files.write(note.toPath(), name.getBytes(StandardCharsets.UTF_8));
            AgvnFirstContainer.dropCutOff(note, home);
            assertTrue(name, new File(home, "xuser-1").exists());
            assertFalse(note.exists());
        }
        Files.write(note.toPath(), "xuser-1".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(home, "xuser-1/.container").toPath(), "{}".getBytes(StandardCharsets.UTF_8));
        AgvnFirstContainer.dropCutOff(note, home);
        assertTrue("it was finished", new File(home, "xuser-1").exists());
        assertTrue(new File(home, "xuser-1/.container").delete());
        Files.write(note.toPath(), "xuser-1".getBytes(StandardCharsets.UTF_8));
        AgvnFirstContainer.dropCutOff(note, home);
        assertFalse(new File(home, "xuser-1").exists());
        assertTrue(home.exists());
    }
}
