/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

/** What the file manager may change: the player's files, not the app's own system. */
public class AgvnDriveZTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theSystemIsOnlyForLooking() throws Exception {
        File z = tmp.newFolder("files", "imagefs"), prefix = new File(z, "home/xuser-1/.wine"), phone = tmp.newFolder("phone");
        for (String system : new String[]{"usr", "usr/lib/libc.so.6", "home", "home/xuser-1", "home/xuser-1/.wine/system.reg",
                "home/xuser-1/.wine/dosdevices/f_", "home/xuser-1/.wine/drive_c", "opt/new folder"})
            assertTrue(system, AgvnDriveZ.holds(new File(z, system), z));
        assertFalse("the C: drive is the player's", AgvnDriveZ.holds(new File(prefix, "drive_c/Games/Hoa.exe"), z));
        assertFalse(AgvnDriveZ.holds(new File(phone, "AGVN/Hoa"), z));
        assertFalse("a name that only begins alike", AgvnDriveZ.holds(new File(z.getParentFile(), "imagefs2/usr"), z));
    }

    @Test
    public void aLinkIsJudgedByBothItsSides() throws Exception {
        File z = tmp.newFolder("files", "imagefs"), prefix = new File(z, "home/xuser-1/.wine"), phone = tmp.newFolder("phone");
        new File(phone, "AGVN/Hoa").mkdirs();
        new File(prefix, "drive_c/agvn-links").mkdirs();
        AgvnFilePasteTest.link(new File(prefix, "dosdevices/f_"), phone);
        AgvnFilePasteTest.link(new File(prefix, "drive_c/agvn-links/Hoa"), new File(phone, "AGVN/Hoa"));
        AgvnFilePasteTest.link(new File(z, "home/xuser"), new File(z, "home/xuser-1"));
        AgvnFilePasteTest.link(new File(prefix, "drive_c/z"), z);
        assertTrue("through Z: to the phone's storage: still drive Z on the screen",
                AgvnDriveZ.holds(new File(prefix, "dosdevices/f_/AGVN/Hoa"), z));
        assertFalse("through the game's link on C:", AgvnDriveZ.holds(new File(prefix, "drive_c/agvn-links/Hoa/Hoa.exe"), z));
        assertFalse("the link itself, which goes without its game", AgvnDriveZ.holds(new File(prefix, "drive_c/agvn-links/Hoa"), z));
        assertFalse(AgvnDriveZ.holds(new File(z, "home/xuser/.wine/drive_c/Games"), z));
        assertTrue("from C: back into the system", AgvnDriveZ.holds(new File(prefix, "drive_c/z/usr"), z));
    }
}
