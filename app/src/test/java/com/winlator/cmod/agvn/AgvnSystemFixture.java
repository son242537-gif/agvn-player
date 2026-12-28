/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.xenvironment.ImageFs;

import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A phone with the app's own system: packages of three parts, a start of the app that installs them, and what must be there. */
public abstract class AgvnSystemFixture {
    static final long MB = 1 << 20, SPARE = 20 * MB;
    static final String SYSTEM = "imagefs.tar.zst", PROTON = "proton-9.0-arm64ec.tar.zst", DRIVER = "graphics_driver/v863.tzst";
    /** Each package's files, "path megabytes". */
    private static final String[] IN_SYSTEM = {"usr/lib/libc.so 20", "usr/bin/box64 8", "opt/winetricks 2"},
            IN_PROTON = {"bin/wine 4", "lib/wine/ntdll.so 8"}, IN_DRIVER = {"meta.json 1", "vulkan.so 3"};

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    File root, driver;
    ImageFs image;

    @Before
    public void phone() {
        root = new File(tmp.getRoot(), "imagefs");
        driver = new File(tmp.getRoot(), "contents/adrenotools/v863");
        image = ImageFs.find(root);
    }

    /** Android takes the app away: nothing of the install runs any more. */
    static final class Closed extends Error {}

    /** One start of the app on a phone with {@code room} MB for it. */
    final class App extends AgvnSystemInstall {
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

    static void put(File file, long size) throws IOException {
        file.getParentFile().mkdirs();
        try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
            f.setLength(size);
        }
    }

    void assertWhole() {
        assertTrue(image.isValid());
        assertEquals(22, image.getVersion());
        assertEquals(20 * MB, new File(root, "usr/lib/libc.so").length());
        assertEquals(2 * MB, new File(root, "opt/winetricks").length());
        assertEquals(8 * MB, new File(root, "opt/proton-9.0-arm64ec/lib/wine/ntdll.so").length());
        assertEquals(3 * MB, new File(driver, "vulkan.so").length());
        assertFalse("nothing left to go on with", new File(root, ".winlator/.install").exists());
    }

    /** The system of the app before, {@code version}, with a game's environment and a Proton the player downloaded. */
    void old(int version) throws IOException {
        put(new File(root, "usr/lib/old.so"), 10 * MB);
        put(new File(root, "opt/proton-9.0-arm64ec/bin/wine"), 5 * MB);
        put(new File(root, "opt/proton-10.0-5-arm64ec/bin/wine"), 6 * MB);
        put(new File(root, "home/xuser-1/.wine/drive_c/save.dat"), MB);
        image.createImgVersionFile(version);
    }

    void assertOldStays(int version) {
        assertEquals(version, image.getVersion());
        assertEquals(10 * MB, new File(root, "usr/lib/old.so").length());
        assertEquals(5 * MB, new File(root, "opt/proton-9.0-arm64ec/bin/wine").length());
    }

    void assertPlayersOwnStays() {
        assertEquals(6 * MB, new File(root, "opt/proton-10.0-5-arm64ec/bin/wine").length());
        assertEquals(MB, new File(root, "home/xuser-1/.wine/drive_c/save.dat").length());
    }
}
