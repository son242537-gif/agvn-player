/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Quay video" (15/12/2026): the picture's size, and what the app is and is not allowed to record. */
public class AgvnRecordSizeTest {
    @Test
    public void theShortSideIsAtMost720AndBothSidesEven() {
        assertArrayEquals(new int[]{1600, 720}, AgvnRecordSize.of(2400, 1080, false));
        assertArrayEquals(new int[]{720, 1600}, AgvnRecordSize.of(1080, 2400, false));
        assertArrayEquals(new int[]{1280, 720}, AgvnRecordSize.of(1280, 720, false));
        assertArrayEquals("a small screen is not made bigger", new int[]{960, 540}, AgvnRecordSize.of(960, 540, false));
        int[] odd = AgvnRecordSize.of(2772, 1240, false); // POCO F8 Pro
        assertEquals(720, odd[1]);
        assertEquals(0, odd[0] % 2);
        assertArrayEquals(new int[]{2, 2}, AgvnRecordSize.of(0, 0, false));
    }

    /** The player's choice, the plain picture until then: a weak phone keeps its frames. */
    @Test
    public void aSharperPictureOnlyWhenThePlayerPicksIt() throws Exception {
        assertArrayEquals(new int[]{2400, 1080}, AgvnRecordSize.of(2400, 1080, true));
        assertArrayEquals(new int[]{1080, 2400}, AgvnRecordSize.of(1080, 2400, true));
        assertEquals(1080, AgvnRecordSize.of(2772, 1240, true)[1]); // POCO F8 Pro
        assertArrayEquals("a 720p screen has nothing more to give", AgvnRecordSize.of(1600, 720, false),
                AgvnRecordSize.of(1600, 720, true));
        assertEquals("the bits follow the points", 12_441_600, AgvnRecordSize.bitrate(2400, 1080));
        assertEquals(5_529_600, AgvnRecordSize.bitrate(1600, 720));
        assertEquals(42, AgvnRecordSize.minuteMb(new int[]{1600, 720}));
        assertEquals(94, AgvnRecordSize.minuteMb(new int[]{2400, 1080}));
        assertTrue(read("src/main/java/com/winlator/cmod/agvn/AgvnRecordActivity.java").contains("getBoolean(PREF_SHARP, false)"));
    }

    @Test
    public void theBitrateFollowsThePictureWithinBounds() {
        assertEquals(4_423_680, AgvnRecordSize.bitrate(1280, 720));
        assertEquals(AgvnRecordSize.MIN_BITRATE, AgvnRecordSize.bitrate(320, 240));
        assertEquals(AgvnRecordSize.MAX_BITRATE, AgvnRecordSize.bitrate(3840, 2160));
        assertEquals("AGVN-20261215-213045.mp4", AgvnRecordSize.fileName("20261215-213045"));
    }

    /** Only the app's own sound, never the microphone; the video stays on the phone. */
    @Test
    public void onlyTheAppsOwnSoundAndNothingLeavesThePhone() throws Exception {
        String recorder = read("src/main/java/com/winlator/cmod/agvn/AgvnRecorder.java");
        assertTrue(recorder.contains(".addMatchingUid(Process.myUid())"));
        assertFalse("no microphone", recorder.contains("MediaRecorder.AudioSource"));
        assertFalse("no microphone", recorder.contains("AudioSource.MIC"));
        for (String name : new String[]{"AgvnRecorder", "AgvnRecordService", "AgvnRecordActivity", "AgvnRecordMux"}) {
            String code = read("src/main/java/com/winlator/cmod/agvn/" + name + ".java");
            assertFalse(name, code.contains("http") || code.contains("java.net") || code.contains("Socket"));
        }
        String manifest = read("src/main/AndroidManifest.xml");
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION"));
        assertTrue(manifest.contains("android:foregroundServiceType=\"mediaProjection\""));
        // Android's own question for the screen every time: the service starts only with its answer
        String activity = read("src/main/java/com/winlator/cmod/agvn/AgvnRecordActivity.java");
        assertTrue(activity.contains("createScreenCaptureIntent()"));
        assertTrue(activity.contains("request == ASK_SCREEN && result == RESULT_OK && data != null"));
    }

    /** 0.1.142: the sound is the player's choice, kept; a KiriKiri game records from its notification. */
    @Test
    public void theSoundIsThePlayersChoiceAndKirikiriHasItsButton() throws Exception {
        String activity = read("src/main/java/com/winlator/cmod/agvn/AgvnRecordActivity.java");
        assertTrue(activity.contains("getBoolean(PREF_SOUND, true)"));
        assertTrue("no leave to record sound is asked for with the sound off",
                activity.contains("if (withSound && checkSelfPermission(Manifest.permission.RECORD_AUDIO)"));
        assertTrue(activity.contains("boolean sound = wanted"));
        String keep = read("src/main/java/com/winlator/cmod/agvn/AgvnKeepAlive.java");
        int krkr = keep.indexOf("class Krkr2"), godot = keep.indexOf("class Godot");
        int button = keep.indexOf("AgvnRecordActivity.class");
        assertTrue(krkr > 0 && button > krkr && button < godot);
    }

    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
