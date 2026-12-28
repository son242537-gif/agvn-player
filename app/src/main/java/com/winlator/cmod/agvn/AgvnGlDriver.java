/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.List;

/**
 * Keeps the OpenGL driver installed in the imagefs in step with the one bundled in the APK
 * (assets/graphics_driver/opengl_*.tzst). A start re-installs it when the mark beside its files differs, so a new
 * bundled build reaches games that already ran, and the libgallium of the previous Mesa version is removed. All
 * containers run on the same files. The mark was each container's own: once a game in one had put Zink there, a
 * freedreno game in another started on Zink's files ("failed to load driver: kgsl"), and the app noted for good that
 * freedreno does not open this phone's GPU ({@link AgvnOpenGlCheck}).
 */
public final class AgvnGlDriver {
    /**
     * Bump when a bundled opengl_zink.tzst changes. 1 = Ludashi's Mesa 24.3.0 debug build (aborted games that bind a
     * too-big uniform buffer); 2 = AGVN's Mesa 25.1.9 release build (scripts/agvn/zink/build-zink.sh); 3 = the same
     * with the freed-buffer cache capped at 256 MB (patch 0007).
     */
    static final int ZINK_REVISION = 3;
    /** The {@link #marker} of the driver installed last, beside its files. */
    private static final String MARK = "usr/lib/.agvn-opengl-driver";
    /** The container extra the mark was in up to 0.1.148. */
    static final String OLD_MARK = "installedOpenGLDriver";

    private AgvnGlDriver() {}

    /**
     * Godot asks for an OpenGL 3.3 core context and stops with "Unable to initialize video driver" when the driver
     * offers less. On Zink (phones without Turnip) a Godot game ({@code engine} "GODOT") gets
     * MESA_GL_VERSION_OVERRIDE=3.3 and MESA_GLSL_VERSION_OVERRIDE=330, so Zink offers 3.3; Godot's renderer needs
     * nothing above it. Values the player set stay.
     */
    public static void forGodot(String engine, EnvVars env) {
        if (!"GODOT".equals(engine)) return;
        if (!env.has("MESA_GL_VERSION_OVERRIDE")) env.put("MESA_GL_VERSION_OVERRIDE", "3.3");
        if (!env.has("MESA_GLSL_VERSION_OVERRIDE")) env.put("MESA_GLSL_VERSION_OVERRIDE", "330");
    }

    /** What the mark says once {@code driver} is installed. */
    public static String marker(String driver) {
        return "zink".equals(driver) ? "zink@" + ZINK_REVISION : driver;
    }

    /** The {@link #marker} of the driver whose files are in {@code rootDir}; "" when none is known to be. */
    public static String installed(File rootDir) {
        return FileUtils.readString(new File(rootDir, MARK));
    }

    /** {@code marker}'s files are in {@code rootDir} now. */
    public static void setInstalled(File rootDir, String marker) {
        FileUtils.writeString(new File(rootDir, MARK), marker);
    }

    /** True when more than one container has an {@link #OLD_MARK}: one of them may have run on the other's files. */
    static boolean mayHaveMixed(List<String> oldMarks) {
        int marked = 0;
        for (String mark : oldMarks) if (!mark.isEmpty()) marked++;
        return marked > 1;
    }

    /**
     * Deletes usr/lib/libgallium-*.so (up to 85 MB each) so only the one the next extraction brings stays, and the mark
     * first: an extraction that fails leaves none.
     */
    public static void removeOldGallium(File rootDir) {
        new File(rootDir, MARK).delete();
        File[] old = new File(rootDir, "usr/lib").listFiles((dir, name) -> isGallium(name));
        if (old == null) return;
        for (File f : old) f.delete();
    }

    static boolean isGallium(String name) {
        return name.startsWith("libgallium-") && name.endsWith(".so");
    }
}
