/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * libagvnmovie.so (app/src/main/cpp/agvn/movie/layer.h) for a game whose movies go through NV12 textures on Turnip,
 * an Unreal game with Electra ({@link AgvnElectra}): Turnip copies the brightness of such a frame with an eighth of its
 * rows' length, so the movie was thin stripes. The layer has it copied row by row, which comes out right. Only such a
 * game loads it: the games' Vulkan loader looks for the variable.
 */
public final class AgvnMovieRows {
    /** "1" from the app; "0" among the game's own variables leaves the layer out, to compare. */
    static final String ENV = "AGVN_MOVIE_ROWS";
    static final String LIB = "libagvnmovie.so", MANIFEST = "usr/share/vulkan/implicit_layer.d/libagvnmovie.json";
    private static volatile String note;

    private AgvnMovieRows() {}

    /** XServerDisplayActivity, as it sets up the games' driver, before the game's own variables. */
    public static void apply(Context ctx, EnvVars env, File rootDir) {
        note = null;
        if (!AgvnElectra.noLock()) return;
        File lib = new File(ctx.getApplicationInfo().nativeLibraryDir, LIB); // another folder after every update
        if (!lib.isFile() || !FileUtils.writeString(new File(rootDir, MANIFEST), manifest(lib.getPath()))) {
            Log.w("AGVN", "the games' Vulkan loader cannot be told of " + LIB);
            return;
        }
        env.put(ENV, "1");
        note = ", hình của phim chép từng hàng (" + LIB + ")";
    }

    /** Pure: for the games' Vulkan loader, which loads {@code library} only for a game with {@link #ENV}. */
    static String manifest(String library) {
        return "{\"file_format_version\": \"1.1.2\", \"layer\": {\"name\": \"VK_LAYER_AGVN_movie\","
                + " \"type\": \"GLOBAL\", \"library_path\": \"" + library + "\", \"api_version\": \"1.3.0\","
                + " \"implementation_version\": \"1\", \"description\": \"NV12 frames copied row by row\","
                + " \"enable_environment\": {\"" + ENV + "\": \"1\"},"
                + " \"disable_environment\": {\"AGVN_MOVIE_ROWS_OFF\": \"1\"}}}\n";
    }

    /** What the session's events say of it after {@link AgvnElectra}'s line, once; "" when the layer is out. */
    static String takeNote() {
        String n = note;
        note = null;
        return n == null ? "" : n;
    }
}
