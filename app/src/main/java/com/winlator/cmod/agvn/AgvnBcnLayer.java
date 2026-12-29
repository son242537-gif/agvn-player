/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.GPUInformation;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * libagvnbcn.so (app/src/main/cpp/agvn/bcn/layer.h), the app's own unpacker of BCn (DXT) textures for a GPU that
 * cannot read them. The two it had, the wrapper's ("software") and libbcn_layer.so ("compute"), know only the copy
 * command and the question of DXVK 1.x, so a Mali showed no texture right with DXVK 2.x. This one knows both, and adds
 * two values to a game's "bcnEmulationType":
 * <ul>
 *   <li>{@link #UNPACK}: on the GPU, as "compute" does. "Đổi DXVK sang bản 2.3.1" sets it with the version on a
 *   Mali;</li>
 *   <li>{@link #PACK}: colours are packed again as ASTC, which a Mali reads by itself, in a quarter of the RAM. "Tự sửa
 *   lỗi" offers it ({@link #FIX}) for a game that ran out of RAM, and for one closed as DXVK 2.x could not read such a
 *   texture.</li>
 * </ul>
 * No phone here has a Mali to measure it on, so no game gets either by itself. A game goes back with "compute".
 */
public final class AgvnBcnLayer {
    static final String FIX = "bcn-astc", COMPUTE = "compute", UNPACK = "compute2", PACK = "astc";
    /** Every value of bcnEmulationType, for the settings screens. */
    public static final List<String> TYPES = Arrays.asList("software", COMPUTE, UNPACK, PACK);

    static final String LIB = "libagvnbcn.so", MANIFEST = "usr/share/vulkan/implicit_layer.d/libagvnbcn.json";
    private static final int QUALCOMM = 0x5143;

    private AgvnBcnLayer() {}

    /**
     * XServerDisplayActivity, as it sets up the games' driver: true when this start's textures go through the layer,
     * and the two older unpackers are to stay off. {@code mode} and {@code type}: the game's bcnEmulation and its type.
     * Adreno never needs it, as for "compute".
     */
    public static boolean on(Context ctx, EnvVars env, File rootDir, String mode, String type) {
        if (!wanted(mode, type) || GPUInformation.getVendorID(null, null) == QUALCOMM) return false;
        File lib = new File(ctx.getApplicationInfo().nativeLibraryDir, LIB); // another folder after every update
        if (!lib.isFile() || !FileUtils.writeString(new File(rootDir, MANIFEST), manifest(lib.getPath()))) {
            Log.w("AGVN", "the games' Vulkan loader cannot be told of " + LIB + ", using the older unpackers");
            return false;
        }
        for (String name : variables(mode, type)) env.put(name, "1");
        return true;
    }

    /** Pure: for the games' Vulkan loader, which loads {@code library} only for a game with {@code AGVN_BCN=1}. */
    static String manifest(String library) {
        return "{\"file_format_version\": \"1.1.2\", \"layer\": {\"name\": \"VK_LAYER_AGVN_bcn\","
                + " \"type\": \"GLOBAL\", \"library_path\": \"" + library + "\", \"api_version\": \"1.3.0\","
                + " \"implementation_version\": \"1\", \"description\": \"BCn textures on a GPU without them\","
                + " \"enable_environment\": {\"AGVN_BCN\": \"1\"},"
                + " \"disable_environment\": {\"AGVN_BCN_OFF\": \"1\"}}}\n";
    }

    /** Pure: a game set to one of the layer's types, whose textures are unpacked. */
    static boolean wanted(String mode, String type) {
        return unpacks(mode) && (UNPACK.equals(type) || PACK.equals(type));
    }

    /** Pure: what turns the layer on, packing too, and "full": also the formats the driver says it reads. */
    static List<String> variables(String mode, String type) {
        String pack = PACK.equals(type) ? ",AGVN_BCN_ASTC" : "", all = "full".equals(mode) ? ",AGVN_BCN_ALL" : "";
        return Arrays.asList(("AGVN_BCN" + pack + all).split(","));
    }

    private static boolean unpacks(String mode) {
        return "auto".equals(mode) || "full".equals(mode);
    }

    /** Pure: whether {@link #FIX} changes something for a game with the driver config {@code config} on {@code gpu}. */
    static boolean helps(String config, String gpu) {
        return AgvnWrapperPasses.mali(gpu) && unpacks(AgvnFixEdits.configValue(config, "bcnEmulation", ';'))
                && !PACK.equals(AgvnFixEdits.configValue(config, "bcnEmulationType", ';'));
    }

    /**
     * Pure: the type a game needs with DXVK {@code dxvk}, or null to leave its own. Only the layer knows the copies of
     * 2.x and 3; a game that got {@link #UNPACK} with one is back on "compute" with 1.10.3 or a Sarek.
     */
    static String typeFor(String config, String gpu, String dxvk) {
        String mode = AgvnFixEdits.configValue(config, "bcnEmulation", ';');
        String now = AgvnFixEdits.configValue(config, "bcnEmulationType", ';');
        if (!AgvnWrapperPasses.mali(gpu) || !unpacks(mode)) return null;
        if (dxvk.startsWith("1.") || AgvnDxvkPick.isSarek(dxvk)) return UNPACK.equals(now) ? COMPUTE : null;
        return UNPACK.equals(now) || PACK.equals(now) ? null : UNPACK;
    }

    /** {@link AgvnFixApply} changed the game's DXVK to {@code dxvk}: its unpacker follows. The caller saves. */
    static void follow(Shortcut s, String gpu, String dxvk) {
        String config = AgvnFixes.driverConfig(s), type = typeFor(config, gpu, dxvk);
        if (type != null)
            s.putExtra("graphicsDriverConfig", AgvnFixEdits.withConfigValue(config, "bcnEmulationType", type, ';'));
    }
}
