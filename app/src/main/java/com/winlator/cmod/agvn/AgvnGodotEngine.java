/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.util.Log;

import androidx.core.app.CoreComponentFactory;

import dalvik.system.PathClassLoader;

import java.io.File;
import java.lang.reflect.Method;

/**
 * Which Godot plays a game on "Chạy nhẹ": Godot 4.7.2, in the APK, every game up to 4.7; Godot 4.8 only the games it alone
 * reads, so that a game that runs well keeps its engine. Godot 4.8 is a part the app downloads (scripts/agvn/godot/
 * build-godot.sh 4.8) and brings Godot's Java classes too: they and the engine call each other by name and must be of one
 * version. Both versions' classes have the same names, so 4.8 has a process of its own ({@link #PROCESS}), whose class
 * loader ({@link Loader}) finds the part's before the APK's. While {@link #PART} is not published nothing changes.
 */
final class AgvnGodotEngine {
    /** The minor version of the Godot in the APK, and of the part. */
    static final int IN_APK = 7, IN_PART = 8;
    /** Not published yet: docs/agvn/thanh-phan-tai-khi-can.md says how the two values missing here come to be. */
    static final AgvnParts.Part PART = new AgvnParts.Part("Godot 4.8", "godot-4.8-arm64.zip", 0, "", false);
    private static final String FOLDER = "godot48";
    static final AgvnEnginePart ENGINE = new AgvnEnginePart(PART, FOLDER, 96L << 20);
    static final String PROCESS = ":godot48";
    /** Godot's Java classes in the part, beside libgodot_android.so. */
    static final String CLASSES = "godot.jar";

    private AgvnGodotEngine() {}

    /** The newest Godot 4 minor version whose games run: Android asks for a class loader of the app's from Android 10 on. */
    static int newest() {
        return PART.published() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? IN_PART : IN_APK;
    }

    /** True for a game of the part's Godot. */
    static boolean inPart(AgvnGodotPack pack) {
        return pack.minor > IN_APK;
    }

    /** Where {@link #PROCESS} finds classes and libraries: the engine of {@code dir} first, then the APK. */
    static String[] paths(File dir, String apk, String[] splits, String apkLibraries) {
        StringBuilder classes = new StringBuilder(new File(dir, CLASSES).getPath()).append(File.pathSeparator).append(apk);
        if (splits != null) for (String split : splits) classes.append(File.pathSeparator).append(split);
        return new String[]{classes.toString(), dir.getPath() + File.pathSeparator + apkLibraries};
    }

    /** GodotLib.dispatchMouseEvent of Godot 4.8: one more word than 4.7's, whether the mouse is a touch in truth. */
    static void mouse(Class<?> lib, Object... event) {
        for (Method m : lib.getMethods()) {
            if (!m.getName().equals("dispatchMouseEvent") || m.getParameterCount() != event.length + 1) continue;
            Object[] all = java.util.Arrays.copyOf(event, event.length + 1);
            all[event.length] = false;
            try {
                m.invoke(null, all);
            } catch (ReflectiveOperationException e) {
                Log.w("AGVN", "Godot: mouse event not sent", e);
            }
            return;
        }
    }

    /** The app's component factory (AndroidManifest.xml): as AndroidX's own, but for the class loader of {@link #PROCESS}. */
    @SuppressLint("RestrictedApi")
    public static final class Loader extends CoreComponentFactory {
        @Override
        public ClassLoader instantiateClassLoader(ClassLoader cl, ApplicationInfo info) {
            String process = Application.getProcessName();
            if (process == null || !process.endsWith(PROCESS)) return cl; // every process of the app but one
            File dir = new File(info.dataDir, "files/" + FOLDER);
            if (!new File(dir, CLASSES).isFile()) return cl;
            String[] paths = paths(dir, info.sourceDir, info.splitSourceDirs, info.nativeLibraryDir);
            return new PathClassLoader(paths[0], paths[1], cl.getParent());
        }
    }
}
