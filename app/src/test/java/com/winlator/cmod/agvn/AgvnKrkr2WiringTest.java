/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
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

/**
 * The KiriKiri runner in the app: who gets it, and that the engine's Java side (app/src/krkr2) holds nothing that
 * sends, fetches or opens anything outside the app.
 */
public class AgvnKrkr2WiringTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final byte[] SCRIPT = "// startup.tjs\n".getBytes(StandardCharsets.US_ASCII);

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    private File game(String name, boolean locked) throws Exception {
        File dir = tmp.newFolder(name);
        byte[] kept = SCRIPT.clone();
        for (int i = 0; i < kept.length; i++) kept[i] ^= (byte) (i * 37 + 1);
        byte[] archive = Xp3Fixture.archive(true, true, true, new String[] {"startup.tjs"}, new byte[][] {SCRIPT},
                locked ? new byte[][] {kept} : null);
        Files.write(new File(dir, "data.xp3").toPath(), archive);
        return dir;
    }

    @Test
    public void aRunnerLikeTheOthers() {
        assertTrue(AgvnHtmlGame.isLight(AgvnHtmlGame.RUNNER_KRKR2));
        assertTrue(AgvnHtmlGame.isValidRunner(AgvnHtmlGame.RUNNER_KRKR2));
        assertEquals("Kirikiroid2 (KiriKiri)", AgvnLightDoctor.runnerName(AgvnHtmlGame.RUNNER_KRKR2));
    }

    @Test
    public void offeredInCachChayToAGameTheEngineCanRead() throws Exception {
        GameExeResolver.Engine kirikiri = GameExeResolver.Engine.KIRIKIRI;
        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, kirikiri, game("Open", false), null);
        assertEquals(AgvnHtmlGame.RUNNER_KRKR2, light.runner);
        assertNull(light.index);
        // a game with a locked archive has no "Chạy nhẹ": it stays on Windows
        assertNull(AgvnRunMode.lightFor(null, kirikiri, game("Locked", true), null));
        // the folder alone does not make a KiriKiri game of another engine's
        assertNull(AgvnRunMode.lightFor(null, GameExeResolver.Engine.UNITY, game("Unity", false), null));
    }

    /**
     * The engine has run on no device yet: a newly added game goes to Windows as before, and "Tự sửa lỗi" does not
     * offer the engine. The player chooses it in "Cách chạy" (AgvnRunModeDialog, which asks AgvnRunMode.lightFor).
     */
    @Test
    public void neverTheImportersChoiceNorAFixYet() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        assertFalse(source(dir + "AgvnGameImporter.java").contains("KRKR2"));
        assertFalse(source(dir + "AgvnFixes.java").contains("KRKR2"));
        assertFalse(source("src/main/assets/" + AgvnProblemCatalog.ASSET).contains("krkr2"));
        assertTrue(source(dir + "AgvnRunModeDialog.java").contains("AgvnRunMode.lightFor(shortcut)"));
        assertTrue(source(dir + "AgvnHtmlGame.java").contains("AgvnKrkr2Activity.start(activity, from, extras)"));
    }

    @Test
    public void itsOwnProcessAndItsOwnLibrary() throws Exception {
        String manifest = source("src/main/AndroidManifest.xml");
        for (String name : new String[] {"AgvnKrkr2Activity", "AgvnKeepAlive$Krkr2"}) {
            int at = manifest.indexOf("android:name=\"com.winlator.cmod.agvn." + name + "\"");
            assertTrue(name, at > 0);
            String entry = manifest.substring(at, manifest.indexOf("/>", at));
            assertTrue(name, entry.contains("android:process=\":krkr2\""));
            assertTrue(name, entry.contains("android:exported=\"false\""));
        }
        // cocos2d-x would read the library's name from the manifest; the activity names it
        assertFalse(manifest.contains("android.app.lib_name"));
        String activity = source("src/main/java/com/winlator/cmod/agvn/AgvnKrkr2Activity.java");
        assertTrue(activity.contains("System.loadLibrary(\"krkr2yuri\")"));
        assertTrue(new File("src/main/jniLibs/arm64-v8a/libkrkr2yuri.so").isFile());
        assertTrue(source("agvn-krkr2.gradle").contains("krkr2_so_sha256"));
        // the engine's own files, where the patched library looks for them
        for (String asset : new String[] {"ui/MainFileSelector.csb", "locale/en_us.xml", "DroidSansFallback.ttf"}) {
            assertTrue(asset, new File("src/main/assets/agvn/krkr2/" + asset).isFile());
        }
        assertTrue(new File("src/main/assets/agvn/krkr2-license.txt").length() > 100_000);
    }

    /** The bar, the keys and the menu of the other light games, and an error that says so instead of a plain exit. */
    @Test
    public void theBarTheErrorAndTheLogAreThere() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String activity = source(dir + "AgvnKrkr2Activity.java");
        assertTrue(activity.contains("AgvnLightTools.attach(this, AgvnLayouts.VN, name, gameDir, new AgvnKrkr2Host(this))"));
        // the engine reads the keys as it starts
        assertTrue(activity.indexOf("AgvnKrkr2Keys.prepare(gameDir)") < activity.indexOf("super.onCreate(savedInstanceState)"));
        assertTrue(activity.contains("AgvnLightSession.shown(this, text)") && activity.contains("AgvnRgssFailure.ask(this, text"));
        assertTrue(activity.contains("() -> answerMessage(0)")); // the engine waits for it, and quits by itself then
        assertTrue(source("src/krkr2/java/org/tvp/kirikiri2/KR2Activity.java")
                .contains("if (sInstance != null && sInstance.onEngineMessage(title, text, Buttons)) return;"));
        assertTrue(source("src/krkr2/java/org/cocos2dx/lib/Cocos2dxRenderer.java").contains("if (drawn != null) drawn.run();"));
        assertTrue(source(dir + "AgvnLiveLogs.java").contains("AgvnKrkr2Log.copy(gameDir, "));
    }

    /** Hard rule 3: nothing is sent or fetched, no link leaves the app, no other app is talked to. */
    @Test
    public void theEnginesJavaSideReachesNothingOutside() throws Exception {
        File lib = new File("src/krkr2/java/org/cocos2dx/lib");
        String[] names = lib.list();
        assertTrue(names != null && names.length >= 18);
        for (String name : names) {
            String lower = name.toLowerCase(java.util.Locale.ROOT);
            // the classes the library's leftover download code would need are not there, so it cannot run
            assertFalse(name, lower.contains("downloader") || lower.contains("http") || lower.contains("webview")
                    || lower.contains("video") || lower.contains("javabridge"));
            String text = source(new File(lib, name).getPath());
            assertFalse(name, text.contains("HttpURLConnection") || text.contains("java.net.URL"));
            assertFalse(name, text.contains("IGameTuningService") || text.contains("OifaceGameEngineManager"));
            assertFalse(name, text.contains("bindService(") || text.contains("Intent.ACTION_VIEW"));
        }
        String helper = source(new File(lib, "Cocos2dxHelper.java").getPath());
        assertTrue(helper.contains("return false; // AGVN: no link leaves the app"));
        // started from the library, the activity is not the root of its task: cocos2d-x's own check would close it
        assertFalse(source(new File(lib, "Cocos2dxActivity.java").getPath()).contains("if (!isTaskRoot())"));
        String kr2 = source("src/krkr2/java/org/tvp/kirikiri2/KR2Activity.java");
        assertTrue(kr2.contains("static public String getStartupPath() { return sStartupPath; }"));
        assertFalse(kr2.contains("READ_PHONE_STATE") || kr2.contains("initDump(this"));
        assertFalse(kr2.contains("java.net.") || kr2.contains("Intent.ACTION_VIEW"));
        // and the native side: the patch that cuts the upload, the link and unRAR is the one the build applies
        String patch = source("../scripts/agvn/kirikiri/patches/0001-agvn-player.patch");
        assertTrue(patch.contains("DumpSend.cpp # AGVN: nothing is sent off the phone"));
        assertTrue(patch.contains("-\tcocos2d::Application::getInstance()->openURL("));
        assertTrue(patch.contains("getStartupPath"));
        String check = source("../scripts/agvn/kirikiri/check.sh");
        String[] cut = {"avgfun", "upload_dump", "Kirikiroid2_patch", "google_breakpad", "RAROpenArchive"};
        for (String gone : cut) {
            assertTrue(gone, check.contains(gone));
        }
    }
}
