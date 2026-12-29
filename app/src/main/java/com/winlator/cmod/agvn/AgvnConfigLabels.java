/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The settings "Nhận cấu hình" is about to change ({@link AgvnConfigTake}), under the names the game's settings page has. */
final class AgvnConfigLabels {
    /** In the order they are shown; the value is shown too, unless it is one of {@link #LONG}. */
    private static final Map<String, Integer> NAMES = new LinkedHashMap<>();
    private static final List<String> LONG = Arrays.asList("graphicsDriverConfig", "dxwrapperConfig", "envVars",
            AgvnCameraSettings.EXTRA, AgvnLayouts.EXTRA_PROFILE);

    static {
        NAMES.put("screenSize", R.string.agvn_ui_library_resolution);
        NAMES.put("nativeFpsLimit", R.string.agvn_ui_library_fps_limit);
        NAMES.put("graphicsDriverConfig", R.string.agvn_nc_cfg_driver);
        NAMES.put("dxwrapper", R.string.agvn_nc_cfg_directx);
        NAMES.put("dxwrapperConfig", R.string.agvn_nc_cfg_directx);
        NAMES.put("audioDriver", R.string.agvn_ui_library_audio_driver);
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
        int named = 0;
        for (Map.Entry<String, Integer> name : NAMES.entrySet()) {
            String key = name.getKey(), to = settings.get(key);
            if (to == null || named == most) continue;
            named++;
            out.append("\n• ").append(ctx.getString(name.getValue()));
            String was = extras.getOrDefault(key, here.getOrDefault(key, ""));
            if (!LONG.contains(key)) out.append(": ").append(was.isEmpty() ? "" : was + " → ").append(to);
        }
        int more = -named; // "" goes along with another setting
        for (String to : settings.values()) if (!to.isEmpty()) more++;
        if (more > 0) out.append("\n• ").append(ctx.getString(R.string.agvn_nc_cfg_more, more));
        return out.toString();
    }
}
