package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** What a driver's test pictures say, also when the driver took the test down (AgvnDriverTest). */
public class AgvnDriverTestTest {
    private static final String BEGUN = "driver=turnip26.2.0\n";
    private static final String DRAWN = BEGUN + "gpu=Turnip Adreno (TM) 710\nms=118\nwrong-plain=0\nwrong-cut=0\nrounds=12\ninterrupted=11\n";

    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void everyPictureRight() {
        String report = DRAWN + "wrong-interrupted=0\n";
        assertEquals(AgvnDriverTest.Answer.RIGHT, AgvnDriverTest.answer(report));
        assertEquals(14, AgvnDriverTest.pictures(report));
        assertEquals("turnip26.2.0 · Turnip Adreno (TM) 710 · sai 0 / 0 / 0 điểm (vẽ liền / vẽ hai lượt / bị ngắt)"
                + " · 11 trên 12 ảnh bị ngắt thật · 118 ms một ảnh", AgvnDriverTest.line(report));
    }

    @Test
    public void wrongOnlyWhenInterruptedIsWrong() {
        String report = DRAWN + "wrong-interrupted=4096\n";
        assertEquals(AgvnDriverTest.Answer.WRONG, AgvnDriverTest.answer(report));
        assertTrue(AgvnDriverTest.line(report).contains("sai 0 / 0 / 4096 điểm"));
    }

    @Test
    public void withoutAnInterruptedPictureItSaysNothingOfTheDriver() {
        String none = DRAWN.replace("interrupted=11", "interrupted=0");
        assertEquals(AgvnDriverTest.Answer.UNKNOWN, AgvnDriverTest.answer(none + "wrong-interrupted=0\n"));
        assertTrue("the log tells why", AgvnDriverTest.line(none + "wrong-interrupted=0\n")
                .contains("sai 0 / 0 / 0 điểm (vẽ liền / vẽ hai lượt / bị ngắt) · 0 trên 12 ảnh bị ngắt thật"));
        assertEquals("wrong is wrong all the same", AgvnDriverTest.Answer.WRONG, AgvnDriverTest.answer(none + "wrong-interrupted=9\n"));
    }

    @Test
    public void aTestThatNeverEndedIsTheDrivers() {
        assertEquals("process gone at once", AgvnDriverTest.Answer.ENDED, AgvnDriverTest.answer(BEGUN));
        assertEquals("turnip26.2.0 · tắt luôn app thử", AgvnDriverTest.line(BEGUN));
        String hung = BEGUN + "gpu=Adreno 710\nhung=wait -4\n";
        assertEquals(AgvnDriverTest.Answer.ENDED, AgvnDriverTest.answer(hung));
        assertEquals("turnip26.2.0 · Adreno 710 · treo (wait -4)", AgvnDriverTest.line(hung));
    }

    @Test
    public void aTestThatCouldNotBeginSaysNothingOfTheDriver() throws Exception {
        assertEquals(AgvnDriverTest.Answer.UNKNOWN, AgvnDriverTest.answer(BEGUN + "error=no driver\n"));
        assertEquals("the process never started", AgvnDriverTest.Answer.UNKNOWN, AgvnDriverTest.answer(""));
        File file = new File(folder.getRoot(), AgvnDriverTest.FILE);
        assertEquals("", AgvnDriverTest.read(file));
        assertNull("no line in the log without a test", AgvnDriverTest.line(AgvnDriverTest.read(file)));
        Files.write(file.toPath(), BEGUN.getBytes(StandardCharsets.UTF_8));
        assertEquals(BEGUN, AgvnDriverTest.read(file));
    }

    @Test
    public void onlyForProblemsWithThePicture() {
        assertTrue(AgvnDriverTestDialog.picture("report-artifacts"));
        assertFalse(AgvnDriverTestDialog.picture("report-sound"));
        assertFalse(AgvnDriverTestDialog.picture("report-bars"));
    }

    /** A driver that crashes must not take the library along, and nothing outside the app may start the test. */
    @Test
    public void theTestHasAProcessOfItsOwn() throws Exception {
        String manifest = new String(Files.readAllBytes(new File("src/main/AndroidManifest.xml").toPath()), StandardCharsets.UTF_8);
        int at = manifest.indexOf("com.winlator.cmod.agvn.AgvnDriverTestService");
        String service = manifest.substring(at, manifest.indexOf("/>", at));
        assertTrue(service.contains("android:process=\":driver\""));
        assertTrue(service.contains("android:exported=\"false\""));
    }
}
