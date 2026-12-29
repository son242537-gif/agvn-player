/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;

/** The APK of an update made of the installed one and a patch, with a patch tools/agvn/ban-va.py made of two small zips. */
public class AgvnUpdatePatchTest {
    private static final byte[] INSTALLED = Base64.getDecoder().decode(""
            + "UEsDBBQAAAAAAAAAnV3LUhAoHgAAAB4AAAALAAAAY2xhc3Nlcy5kZXhtYSBjdSBtYSBjdSBtYSBjdSBtYSBjdSBtYSBjdSBQSwME"
            + "FAAAAAAAAACdXRuHp6ksAQAALAEAAAgAAABsaWIvYS5zbwAAAAAAAAEBAgIDAwQFBgcICQoLDA0PEBITFRYYGhweICIkJigqLS8y"
            + "NDc5PD9CRUhLTlFUV1teYmVpbHB0eHyAhIiMkJSZnaKmq6+0ub7DyM3S19zh5+zy9/0CCA4UGiAmLDI4PkVLUlhfZWxzeoGIj5ad"
            + "pKuzusLJ0djg6PD4AAgQGCAoMTlCSlNbZG12f4iRmqOstb/I0tvl7vgCDBYgKjQ+SFJdZ3J8h5Gcp7K9yNPe6fT/CxYiLTlEUFxo"
            + "dICMmKSwvMnV4u77BxQhLjtIVWJvfImXpLK/zdro9gQSIC48SlhmdYOSoK+9zNvq+QgXJjVEU2NygpGhsMDQ4PAAECAwQFBhcYKS"
            + "o7PE1eb3CBkqO0xdb4CSo7XG2Or8DiAyRFZoeo2fssTX6VBLAQIUABQAAAAAAAAAnV3LUhAoHgAAAB4AAAALAAAAAAAAAAAAAACA"
            + "AQAAAABjbGFzc2VzLmRleFBLAQIUABQAAAAAAAAAnV0bh6epLAEAACwBAAAIAAAAAAAAAAAAAACAAUcAAABsaWIvYS5zb1BLBQYA"
            + "AAAAAgACAG8AAACZAQAAAgBjdQ==");
    private static final byte[] PATCH = Base64.getDecoder().decode(""
            + "QUdWTlZBMQr9N3pYWgAABObWtEYCACEBFgAAAHQv5aPgAQIAgF0AAIA9uCtKJJvs6GYnSsY+a7HIVvcng93i+UF09F7svjzJVDjv"
            + "vJCRv9OBPFxaKXuNg7DyYmF6uB+vQY7C1dYORL22L/jRFxqe1Jy5l0BEE+NxQy7lIEOxUjxmXyJTD7uhjIx9UweA9Iqh3whANdWR"
            + "Q+wwcaCD8dLZgktMQ+l7YwAAu7kO8DQb4zEAAZwBgwIAAO7m+WixxGf7AgAAAAAEWVo=");
    private static final int NEW_SIZE = 570;
    private static final String NEW_SHA = "9440a2f28728bdcbea588676eb1a7eff68ba7a323c6260a55a0e46cbbd5b2d55";
    /** Another one for each test: the app remembers a version whose patch did not do. */
    private static int code = 100;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private final AtomicBoolean usable = new AtomicBoolean(true);
    private final AgvnUpdateFetch fetch = new AgvnUpdateFetch(usable::get);
    private AgvnPartHost host;
    private AgvnUpdateInfo info;
    private AgvnUpdateInfo.Patch patch;
    private File installed, apk;
    private String said = "";
    private long waitBefore, patienceBefore, lookBefore;

    @Before
    public void setUp() throws Exception {
        waitBefore = AgvnPartFetch.waitMs;
        patienceBefore = AgvnUpdateFetch.patienceMs;
        lookBefore = AgvnUpdateFetch.lookMs;
        AgvnPartFetch.waitMs = 1;
        AgvnUpdateFetch.patienceMs = 50;
        AgvnUpdateFetch.lookMs = 0;
        host = new AgvnPartHost(PATCH.clone());
        installed = tmp.newFile("base.apk");
        Files.write(installed.toPath(), INSTALLED);
        apk = new File(tmp.getRoot(), "AGVN-Player-" + ++code + ".apk");
        String line = "4 " + INSTALLED.length + " " + PATCH.length + " " + host.sha256();
        info = AgvnUpdateInfo.parse("versionCode=" + code + "\nversionName=0.2\napk=" + AgvnUpdateInfo.APK_PREFIX
                + "v0.2/AGVN-Player.apk\nsize=" + NEW_SIZE + "\nsha256=" + NEW_SHA + "\npatch=" + line);
        Matcher here = AgvnUpdateInfo.Patch.LINE.matcher(line);
        assertTrue(here.matches());
        patch = new AgvnUpdateInfo.Patch(here, host.url());
    }

    @After
    public void tearDown() throws IOException {
        AgvnPartFetch.waitMs = waitBefore;
        AgvnUpdateFetch.patienceMs = patienceBefore;
        AgvnUpdateFetch.lookMs = lookBefore;
        host.close();
    }

    /** Runs it; {@link #said} is what the player would see. */
    private void build() throws IOException {
        said = "";
        AgvnUpdatePatch.build(installed, patch, info, apk, fetch, new AgvnUpdatePatch.Steps() {
            @Override
            public void at(long have, long size) {
                if (!said.endsWith("d")) said += "d";
            }

            @Override
            public void building(long done, long size) {
                assertEquals(NEW_SIZE, size);
                if (!said.endsWith("b")) said += "b";
            }

            @Override
            public void wholeInstead(IOException why) {
                said += "w";
            }
        });
        assertFalse("the half-made APK takes no room", AgvnUpdatePatch.built(apk).exists());
    }

    private AgvnUpdateInfo.Patch choice(long versionCode) {
        return AgvnUpdatePatch.choose(info, versionCode, installed, apk);
    }

    @Test
    public void thePatchMakesThePublishedApkToTheByte() throws Exception {
        Files.write(apk.toPath(), new byte[100]); // a download of the whole one that was left
        assertEquals(PATCH.length, choice(4).size);
        host.cutAfter = 90;
        host.cuts = 1;
        build();
        assertEquals("db", said);
        assertEquals("it goes on after a break", "[GET /ban-va-tu-ma-4.bin, GET /ban-va-tu-ma-4.bin Range=bytes=90-]",
                host.asked.toString());
        assertEquals(NEW_SIZE, apk.length());
        assertTrue(fetch.verify(apk, NEW_SIZE, NEW_SHA));
        assertFalse(AgvnUpdatePatch.file(apk).exists());
        assertArrayEquals("the installed one is only read", INSTALLED, Files.readAllBytes(installed.toPath()));
        assertNull("nothing is left to download", choice(4));
    }

    @Test
    public void onlyThePhoneItWasMadeForTakesIt() throws Exception {
        assertNotNull(choice(4));
        assertNull("another version", choice(3));
        Files.write(apk.toPath(), new byte[NEW_SIZE - PATCH.length + 10]);
        assertNull("less is left of the whole APK", choice(4));
        Files.delete(apk.toPath());
        Files.write(installed.toPath(), new byte[INSTALLED.length + 1]);
        assertNull("another APK under the same code", choice(4));
    }

    /** The installed APK has the size and code but not the bytes: the whole one is downloaded, from where it was. */
    @Test
    public void aResultThatIsNotThePublishedApkIsNotUsed() throws Exception {
        byte[] other = INSTALLED.clone();
        other[200] ^= 1;
        Files.write(installed.toPath(), other);
        Files.write(apk.toPath(), new byte[100]);
        build();
        assertEquals("dbw", said);
        assertArrayEquals(new byte[100], Files.readAllBytes(apk.toPath()));
        assertNull("not tried again", choice(4));
    }

    @Test
    public void aPatchThatIsNotThereOrDamagedLeadsToTheWholeApk() throws Exception {
        host.refuse = 404;
        build();
        assertEquals("w", said);
        host.refuse = 0;
        host.file[150] ^= 1;
        build();
        assertEquals("dw", said);
        assertFalse(AgvnUpdatePatch.file(apk).exists());
        assertFalse(apk.exists());
    }

    /** Without a network the whole APK would not come either: the player is told, and what came of the patch stays. */
    @Test
    public void aLostNetworkIsNoReasonForTheWholeApk() throws Exception {
        host.cutAfter = 90;
        host.cuts = 1;
        host.hangUps = 1000;
        try {
            build();
            fail();
        } catch (AgvnPartFetch.Refused | AgvnPartFetch.Stopped e) {
            throw e;
        } catch (IOException expected) {
            assertEquals("d", said);
        }
        assertEquals(90, AgvnUpdatePatch.file(apk).length());
        assertNotNull(choice(4));
    }

    @Test
    public void cancellingEndsItAlsoWhileItIsPutTogether() throws Exception {
        Files.write(AgvnUpdatePatch.file(apk).toPath(), PATCH);
        AgvnUpdateFetch one = new AgvnUpdateFetch(() -> true);
        try {
            AgvnUpdatePatch.build(installed, patch, info, apk, one, new AgvnUpdatePatch.Steps() {
                @Override
                public void at(long have, long size) {}

                @Override
                public void building(long done, long size) {
                    one.cancel();
                }

                @Override
                public void wholeInstead(IOException why) {
                    fail();
                }
            });
            fail();
        } catch (AgvnPartFetch.Stopped expected) {
            assertFalse(AgvnUpdatePatch.built(apk).exists());
            assertFalse(apk.exists());
        }
    }

    /** What only a phone runs: a yes to a few MB of mobile data is none to the whole APK. */
    @Test
    public void theWholeApkOverMobileDataNeedsAYesOfItsOwn() throws Exception {
        String source = new String(Files.readAllBytes(new File(
                "src/main/java/com/winlator/cmod/agvn/AgvnUpdateDownload.java").toPath()), "UTF-8");
        String after = source.substring(source.indexOf("public void wholeInstead("));
        assertTrue(after.substring(0, after.indexOf("}")).contains("mobileAgreed = false;"));
    }
}
