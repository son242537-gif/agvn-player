/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.pm.ApplicationInfo;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Which Godot plays a game: the one in the APK up to 4.7, the part for 4.8 alone, and nothing new while it is not published. */
public class AgvnGodotEngineTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    /** The header of a pack of Godot 4.{@code minor} and an empty directory. */
    private AgvnGodotPack pack(int minor) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(200).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(AgvnGodotFiles.MAGIC).putInt(2).putInt(4).putInt(minor).putInt(0);
        File f = tmp.newFile();
        Files.write(f.toPath(), b.array());
        AgvnGodotPack pack = AgvnGodotPack.open(f);
        assertNotNull(pack);
        return pack;
    }

    @Test
    public void onlyAGameOfGodot48TakesTheNewEngine() throws IOException {
        for (int minor = 0; minor <= 7; minor++) {
            assertFalse("4." + minor + " keeps the engine it runs well on", AgvnGodotEngine.inPart(pack(minor)));
            assertEquals(AgvnGodotLight.Fit.OK, AgvnGodotLight.fit(pack(minor), AgvnGodotEngine.IN_APK));
            assertEquals(AgvnGodotLight.Fit.OK, AgvnGodotLight.fit(pack(minor), AgvnGodotEngine.IN_PART));
        }
        assertTrue(AgvnGodotEngine.inPart(pack(8)));
        assertEquals(AgvnGodotLight.Fit.NEWER, AgvnGodotLight.fit(pack(8), AgvnGodotEngine.IN_APK));
        assertEquals(AgvnGodotLight.Fit.OK, AgvnGodotLight.fit(pack(8), AgvnGodotEngine.IN_PART));
        assertEquals(AgvnGodotLight.Fit.NEWER, AgvnGodotLight.fit(pack(9), AgvnGodotEngine.IN_PART));
    }

    @Test
    public void nothingChangesWhileThePartIsNotPublished() throws IOException {
        assertTrue(Arrays.asList(AgvnParts.ALL).contains(AgvnGodotEngine.PART));
        if (AgvnGodotEngine.PART.published()) return;
        assertEquals(AgvnGodotEngine.IN_APK, AgvnGodotEngine.newest());
        assertEquals("a 4.8 game still goes to Windows", AgvnGodotLight.Fit.NEWER, AgvnGodotLight.fit(pack(8)));
    }

    @Test
    public void thePartIsFoundBeforeTheApk() {
        File dir = new File("engine");
        String s = File.pathSeparator, jar = new File(dir, "godot.jar").getPath();
        assertArrayEquals(new String[]{jar + s + "base.apk", "engine" + s + "lib"}, AgvnGodotEngine.paths(dir, "base.apk", null, "lib"));
        assertArrayEquals(new String[]{jar + s + "base.apk" + s + "split.apk", "engine" + s + "lib"},
                AgvnGodotEngine.paths(dir, "base.apk", new String[]{"split.apk"}, "lib"));
        // every other process keeps the class loader Android made
        ClassLoader own = getClass().getClassLoader();
        assertSame(own, new AgvnGodotEngine.Loader().instantiateClassLoader(own, new ApplicationInfo()));
    }

    /** Godot 4.8's GodotLib, as far as {@link AgvnGodotInput} needs it. */
    public static final class Lib48 {
        static List<Object> got;

        public static void dispatchMouseEvent(int event, int buttons, float x, float y, float dx, float dy, boolean twice,
                                              boolean relative, float pressure, float tiltX, float tiltY, boolean emulated) {
            got = new ArrayList<>(Arrays.asList(event, buttons, x, y, dx, dy, twice, relative, pressure, tiltX, tiltY, emulated));
        }
    }

    @Test
    public void aMouseButtonReachesGodot48() {
        AgvnGodotEngine.mouse(Lib48.class, 8, 2, 10f, 20f, 0f, -1f, false, false, 1f, 0f, 0f);
        assertEquals(Arrays.<Object>asList(8, 2, 10f, 20f, 0f, -1f, false, false, 1f, 0f, 0f, false), Lib48.got);
    }

    /** The app, its manifest and the build script name the same process, classes and file. */
    @Test
    public void theNamesFit() throws IOException {
        String manifest = read("src/main/AndroidManifest.xml"), script = read("../scripts/agvn/godot/build-godot.sh");
        assertEquals("the screen and its keep-alive service", 3, manifest.split("android:process=\"" + AgvnGodotEngine.PROCESS + "\"", -1).length);
        assertTrue(manifest.contains("android:appComponentFactory=\"" + AgvnGodotEngine.Loader.class.getName() + "\""));
        assertTrue(script.contains(AgvnGodotEngine.CLASSES));
        assertTrue(script.contains("godot-$SERIES-arm64.zip"));
        assertEquals("4." + AgvnGodotEngine.IN_PART, AgvnGodotEngine.PART.file.replaceAll("^godot-(.*)-arm64\\.zip$", "$1"));
        assertTrue(read("../scripts/agvn/godot/sources-4.8.lock").contains("\ngodot 4." + AgvnGodotEngine.IN_PART + " "));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8);
    }
}
