/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnSystemInstall.Failure;
import com.winlator.cmod.agvn.AgvnSystemInstall.Problem;

import org.junit.Test;

import java.io.File;
import java.io.IOException;

/** The app's own system, installed the first time: on a full phone, from a damaged package, closed midway. */
public class AgvnSystemInstallTest extends AgvnSystemFixture {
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
}
