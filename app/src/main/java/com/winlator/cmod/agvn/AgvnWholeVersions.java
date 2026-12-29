/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.contents.ContentsManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The versions of DXVK, VKD3D, D7VK, FEXCore and Box64 a game of a library's copy was set to. Those the player had
 * downloaded are not in the copy, and a start with one that is not there said nothing: the game drew with Wine's own
 * Direct3D, also after the version was downloaded again, as its environment counted it as unpacked. The game gets one this
 * phone has, and the player is told which it had. Pure Java but {@link #here}.
 */
final class AgvnWholeVersions {
    private static final String CONFIG = "dxwrapperConfig", D7VK = "D7VK-";

    private AgvnWholeVersions() {}

    /** Tells whether a version, "DXVK-2.4-1" or "FEXCore-2601", is on this phone, as a game's start looks for it. */
    static Predicate<String> here(Context ctx) {
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        return entry -> {
            if (contents.getProfileByEntryName(entry) != null) return true;
            try (InputStream in = ctx.getAssets().open(asset(entry))) {
                return true;
            } catch (IOException e) {
                Log.i("AGVN", "not on this phone: " + entry);
                return false;
            }
        };
    }

    /** Where the app has {@code entry}, if it came with the app. */
    static String asset(String entry) {
        int dash = entry.indexOf('-');
        String type = entry.substring(0, dash).toLowerCase(Locale.ROOT);
        return (type.equals("dxvk") || type.equals("vkd3d") ? "dxwrapper" : type) + "/" + type + entry.substring(dash) + ".tzst";
    }

    /**
     * Changes what {@code settings} name and is not {@code here}, and returns the names of that. {@code own}: the DirectX
     * settings the game has without the copy, the first choice first; the rest of the copy's stay. {@code box64}: the kind
     * its Wine takes, "Box64" or "WOWBox64".
     */
    static List<String> fit(Map<String, String> settings, String box64, Predicate<String> here, String... own) {
        List<String> gone = new ArrayList<>();
        String config = settings.get(CONFIG);
        if (config != null) {
            config = fit(config, "version", "DXVK-", here, gone, own);
            if (!AgvnVkd3d.none(value(config, AgvnVkd3d.KEY))) config = fit(config, AgvnVkd3d.KEY, "VKD3D-", here, gone, own);
            String ddraw = value(config, "ddrawrapper");
            if (ddraw.startsWith(D7VK) && !here.test(ddraw)) {
                gone.add(name(ddraw));
                config = AgvnFixEdits.withConfigValue(config, "ddrawrapper", "d7vk", ','); // the one in the app
            }
            settings.put(CONFIG, config);
        }
        for (String[] kind : new String[][]{{"fexcoreVersion", "FEXCore-"}, {"box64Version", box64 + "-"}}) {
            String version = settings.getOrDefault(kind[0], "");
            if (version.isEmpty() || here.test(kind[1] + version)) continue;
            gone.add(name(kind[1] + version));
            settings.remove(kind[0]); // the card's, or its environment's
        }
        return gone;
    }

    private static String fit(String config, String key, String type, Predicate<String> here, List<String> gone, String... own) {
        String version = value(config, key);
        if (version.isEmpty() || here.test(type + version)) return config;
        gone.add(name(type + version));
        for (String other : own) {
            String to = value(other, key);
            if (!to.isEmpty() && (to.equalsIgnoreCase("None") || here.test(type + to)))
                return AgvnFixEdits.withConfigValue(config, key, to, ',');
        }
        return config;
    }

    private static String value(String config, String key) {
        return AgvnFixEdits.configValue(config, key, ',');
    }

    /** As the game's settings show it: "DXVK 2.4" of "DXVK-2.4-1". */
    private static String name(String entry) {
        return entry.replaceFirst("-", " ").replaceFirst("-\\d+$", "");
    }
}
