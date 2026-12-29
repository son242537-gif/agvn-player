/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The settings "Nhận cấu hình" is about to change ({@link AgvnConfigTake}), under the names the game's settings page has. */
final class AgvnConfigLabels {
    /** In the order they are shown; the value is shown too, unless it is one of {@link #LONG}. */
    private static final Map<String, Integer> NAMES = new LinkedHashMap<>();
    private static final List<String> LONG = Arrays.asList("graphicsDriverConfig", "dxwrapperConfig", "envVars",
            AgvnNoNetwork.EXTRA, AgvnCameraSettings.EXTRA, AgvnLayouts.EXTRA_PROFILE);

    static {
        NAMES.put("screenSize", R.string.agvn_ui_library_resolution);
        NAMES.put("nativeFpsLimit", R.string.agvn_ui_library_fps_limit);
        NAMES.put("graphicsDriverConfig", R.string.agvn_nc_cfg_driver);
        NAMES.put("dxwrapper", R.string.agvn_nc_cfg_directx);
        NAMES.put("dxwrapperConfig", R.string.agvn_nc_cfg_directx);
        NAMES.put("audioDriver", R.string.agvn_ui_library_audio_driver);
        NAMES.put(AgvnNoNetwork.EXTRA, R.string.agvn_nc_no_network);
        NAMES.put("lc_all", R.string.agvn_ui_library_locale);
        NAMES.put("execArgs", R.string.agvn_ui_library_exec_args);
        NAMES.put("envVars", R.string.agvn_ui_app_env_vars);
        NAMES.put("emulator", R.string.agvn_ui_library_emulator_32);
        NAMES.put("sharpnessEffect", R.string.agvn_ui_library_sharpness_effect);
        NAMES.put(AgvnLayouts.EXTRA_PROFILE, R.string.agvn_ui_library_controls_profile);
        NAMES.put(AgvnCameraSettings.EXTRA, R.string.agvn_camera_title);
    }

    private AgvnConfigLabels() {}

    /** "\n• Độ phân giải: 1280x720 → 960x544" for each of {@code settings} with a name, {@code most} at most, and how many more. */
    static String lines(Context ctx, Map<String, String> settings, Map<String, String> extras, Map<String, String> here, int most) {
        StringBuilder out = new StringBuilder();
        List<String> rows = rows(settings, most);
        for (String key : rows) {
            String to = settings.get(key);
            out.append("\n• ").append(ctx.getString(NAMES.get(key)));
            String was = extras.getOrDefault(key, here.getOrDefault(key, ""));
            if (!LONG.contains(key)) out.append(": ").append(was.isEmpty() ? "" : was + " → ").append(to);
        }
        int more = more(settings, rows);
        if (more > 0) out.append("\n• ").append(ctx.getString(R.string.agvn_nc_cfg_more, more));
        return out.toString();
    }

    /** The settings that get a row of their own, {@code most} at most. */
    static List<String> rows(Map<String, String> settings, int most) {
        List<String> rows = new ArrayList<>();
        for (String key : NAMES.keySet()) if (settings.containsKey(key) && !along(key, settings) && rows.size() < most) rows.add(key);
        return rows;
    }

    /** How many are only counted. */
    static int more(Map<String, String> settings, List<String> rows) {
        int more = 0;
        for (Map.Entry<String, String> e : settings.entrySet()) // "" goes along with another setting
            if (!e.getValue().isEmpty() && !along(e.getKey(), settings) && !rows.contains(e.getKey())) more++;
        return more;
    }

    /** The versions of what draws the game have the name of what draws it: one row says both. */
    private static boolean along(String key, Map<String, String> settings) {
        return key.equals("dxwrapperConfig") && settings.containsKey("dxwrapper");
    }
}
