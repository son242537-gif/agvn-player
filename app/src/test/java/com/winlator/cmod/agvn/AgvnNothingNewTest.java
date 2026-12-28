/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.winlator.cmod.core.WineRegistryEditor;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** What a start finds as the last one left it is not written again. */
public class AgvnNothingNewTest {
    private static final long LONG_AGO = 1_000_000_000_000L;
    private static final String X11 = "Software\\Wine\\X11 Driver", PAD = "Software\\Wine\\DirectInput\\Joysticks";
    private static final String REG = "WINE REGISTRY Version 2\n;; All keys relative to \\\\User\\\\S-1-5-21-0-0-0-1000\n\n#arch=win64\n\n"
            + "[Control Panel\\\\Desktop\\\\WindowMetrics] 1700000000\n#time=1da1\n\"CaptionFont\"=hex:f5,ff,ff,ff,00,00,00,00,00,00,00,00,00,00,00,00,bc,02,00,\\\n"
            + "  00,00,00,00\n\"IconFont\"=\"a \\\"b\\\" C:\\\\x\"\n\n"
            + "[Software\\\\Wine\\\\DirectInput\\\\Joysticks] 1700000000\n#time=1da1\n\"Generic HID Gamepad 0\"=\"override\"\n\"ric HID Gamepad 0\"=\"override\"\n\n"
            + "[Software\\\\Wine\\\\X11 Driver] 1700000000\n#time=1da1\n\"EmulateModelist\"=\"Y\"\n\"EmulateModeset\"=\"Y\"\n\"Depth\"=dword:00000018\n";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File registry() throws IOException {
        File reg = tmp.newFile("user.reg");
        Files.write(reg.toPath(), REG.getBytes(StandardCharsets.UTF_8));
        assertEquals(true, reg.setLastModified(LONG_AGO));
        return reg;
    }

    /** As every start does (WineUtils.setJoystickRegistryKeys, applyGameRefreshRateUnlock). */
    @Test
    public void theRegistryKeepsItsFileWhenTheValuesAreThere() throws IOException {
        File reg = registry();
        try (WineRegistryEditor editor = new WineRegistryEditor(reg)) {
            editor.setStringValue(PAD, "Generic HID Gamepad 0", "override");
            editor.setStringValue(PAD, "ric HID Gamepad 0", "override");
            editor.setStringValue(X11, "EmulateModelist", "Y");
            editor.setStringValue(X11, "EmulateModeset", "Y");
            editor.setDwordValue(X11, "Depth", 24);
            editor.setStringValue("Control Panel\\Desktop\\WindowMetrics", "IconFont", "a \"b\" C:\\x");
        }
        assertEquals("not replaced", LONG_AGO, reg.lastModified());
        assertEquals(REG, new String(Files.readAllBytes(reg.toPath()), StandardCharsets.UTF_8));
        assertArrayEquals("no copy left beside it", new String[]{"user.reg"}, tmp.getRoot().list());
    }

    @Test
    public void anotherValueIsWritten() throws IOException {
        // WineRegistryEditor renames over existing files, which java.io.File cannot do on Windows
        Assume.assumeTrue("rename-over needs a POSIX file system", File.separatorChar == '/');
        File reg = registry();
        try (WineRegistryEditor editor = new WineRegistryEditor(reg)) {
            editor.setStringValue(X11, "EmulateModelist", "Y");
            editor.setStringValue(X11, "EmulateModeset", "N");
            editor.setStringValue(PAD, "Generic HID Gamepad 0", "over");
            editor.setStringValue(PAD, "Generic HID Gamepad 1", "disabled");
        }
        assertEquals(REG.replace("\"EmulateModeset\"=\"Y\"", "\"EmulateModeset\"=\"N\"")
                        .replace("\"Generic HID Gamepad 0\"=\"override\"", "\"Generic HID Gamepad 0\"=\"over\"")
                        .replace("\"ric HID Gamepad 0\"=\"override\"\n", "\"ric HID Gamepad 0\"=\"override\"\n\"Generic HID Gamepad 1\"=\"disabled\"\n"),
                new String(Files.readAllBytes(reg.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void aLibraryIsCopiedOnlyWhenItIsAnotherOne() throws IOException {
        File src = tmp.newFile("libfakeinput.so"), dest = new File(tmp.newFolder("lib"), "libfakeinput.so");
        Files.write(src.toPath(), new byte[]{1, 2, 3, 4});
        AgvnLibCopy.update(src, dest);
        assertArrayEquals("not there yet", new byte[]{1, 2, 3, 4}, Files.readAllBytes(dest.toPath()));
        assertEquals(true, dest.setLastModified(LONG_AGO));
        AgvnLibCopy.update(src, dest);
        assertEquals("the same one", LONG_AGO, dest.lastModified());
        // the next version of the app: the same size, and an installed library's time never changes
        Files.write(src.toPath(), new byte[]{1, 2, 3, 5});
        assertEquals(true, src.setLastModified(LONG_AGO / 2));
        AgvnLibCopy.update(src, dest);
        assertArrayEquals(new byte[]{1, 2, 3, 5}, Files.readAllBytes(dest.toPath()));
    }
}
