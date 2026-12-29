/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.Locale;

/**
 * BCn (DXT) texture emulation in the Vulkan wrapper. Turnip reads BCn textures itself on Adreno, so emulating them
 * only adds load time and RAM: a DXT1 texture unpacked to RGBA is 8 times bigger. Bannerlator turns it off there too.
 * The Qualcomm drivers (System, v863) do not expose BCn on Android and Mali never does, so they keep the setting.
 */
public final class AgvnBcn {
    /** How many times larger an unpacked BCn texture is, at the least (BC3, BC5, BC7 to RGBA8; BC1 is 8 times). */
    static final int UNPACKED = 4;
    /** And with {@link AgvnBcnLayer#PACK}: twice for BC1, BC4 and BC5; BC2, BC3 and BC7 keep their size. */
    static final int PACKED = 2;
    /** The smallest Unreal texture pool AGVN shrinks a pool to, in MB. */
    static final int MIN_POOL_MB = 64;

    private AgvnBcn() {}

    /** The bcnEmulation value to use with this Vulkan driver: "none" under Turnip and every driver to download, which read or
     * unpack such textures themselves, otherwise the player's setting. */
    public static String effective(String setting, String driverId) {
        return driverId != null && driverId.toLowerCase(Locale.ROOT).contains("turnip") || AgvnDriverParts.isPart(driverId)
                ? "none" : setting;
    }

    /**
     * How many times larger BCn textures get with this driver and these settings (an unset {@code setting} means the
     * default, "auto"); 1 where they are read as they are.
     */
    static int grows(String setting, String type, String driverId) {
        if ("none".equals(effective(setting, driverId))) return 1;
        return AgvnBcnLayer.PACK.equals(type) ? PACKED : UNPACKED;
    }

    /**
     * The Unreal texture pool (r.Streaming.PoolSize, MB) for {@code poolMb}: Unreal counts its textures at their BCn
     * size, so where they get {@code grows} times larger a pool takes that many times the RAM it is set to. Legend
     * Cleaner, an Unreal game, reached 4.1 GB and was ended for memory while loading on a Mali-G610 phone with 7.2 GB.
     */
    static int texturePool(int poolMb, int grows) {
        return grows > 1 && poolMb > 0 ? Math.min(poolMb, Math.max(MIN_POOL_MB, poolMb / grows)) : poolMb;
    }

    /**
     * True when a game with the driver config {@code config} may hold less RAM on the GPU {@code gpu} with the textures
     * unpacked by the wrapper itself, on the CPU ("software"), than by the compute layer (libbcn_layer.so): the layer
     * makes 4 bytes a pixel of BC4 and BC5, the wrapper 1 and 2; the other formats are as big in both. No phone here
     * has a Mali to measure it on, and the game loads slower, so it is the player's choice. {@code dxvk}: the version
     * the game starts with. Both know only the copy command of DXVK 1.x (vkCmdCopyBufferToImage; 2.3.1 uses its
     * successor).
     */
    static boolean cpuHelps(String config, String gpu, String dxvk) {
        String mode = AgvnFixEdits.configValue(config, "bcnEmulation", ';');
        return AgvnWrapperPasses.mali(gpu) && (mode.equals("auto") || mode.equals("full"))
                && "compute".equals(AgvnFixEdits.configValue(config, "bcnEmulationType", ';'))
                && dxvk != null && (dxvk.startsWith("1.") || AgvnDxvkPick.isSarek(dxvk));
    }
}
