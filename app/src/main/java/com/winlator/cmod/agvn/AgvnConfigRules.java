/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.ui.settings.EnvValueKind;
import com.winlator.cmod.ui.settings.EnvVariableSpec;
import com.winlator.cmod.ui.settings.EnvironmentVariablesEditorKt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Which settings, and which values of them, the app takes from a text a friend sent ("Nhận cấu hình", {@link
 * AgvnConfigRead}). The text went through chat apps and anybody can write one, so only what the app's own screens and
 * fixes can set passes; the rest is dropped. No path, no file and no library to load is among it. Pure Java.
 */
final class AgvnConfigRules {
    private static final String ON = "[01]", VERSION = "[A-Za-z0-9][A-Za-z0-9 ()._+-]{0,79}", NUMBER = "\\d{1,5}";
    private static final Map<String, Pattern> SETTINGS = new HashMap<>(), DRIVER = new HashMap<>(), DIRECTX = new HashMap<>(),
            VARIABLES = new HashMap<>();
    /** The Windows parts of "Thành phần Windows": from Wine, or the real ones. */
    private static final Pattern COMPONENTS = Pattern.compile("(?:(?:direct3d|directsound|directmusic|directshow|directplay|xaudio|vcrun2010)=[01](?:,|$))+");
    /** What engines are told on their command line, as the app's lists and fixes do, or as players commonly do. */
    private static final Pattern ARGUMENT = Pattern.compile("(?i)--?force-(?:gfx-direct|d3d11-singlethreaded|dx9|d3d9|d3d11|d3d12|glcore|vulkan)"
            + "|/d3d9|-popupwindow|-screen-(?:width|height) \\d{3,4}|-screen-fullscreen [01]|-window-mode (?:exclusive|borderless|windowed)"
            + "|-nothreadtimeout|-(?:dx|d3d)(?:9|11|12)|-vulkan|-opengl|-sm[45]|-windowed|-fullscreen|-res[xy]=\\d{3,4}"
            + "|--rendering-method (?:mobile|forward_plus|gl_compatibility)"
            + "|--rendering-driver (?:vulkan|d3d12|opengl3|opengl3_angle|opengl3_es)|--video-driver GLES[23]");
    /** Of the GPU the text was made on: nothing for another one. */
    private static final Pattern GPU_VARIABLE = Pattern.compile("(?:TU|FD|IR3)_.*");
    /** The player's own taste, or found again from the game's folder: neither taken nor replaced. */
    private static final List<String> LEFT = Arrays.asList("DXVK_HUD", "GALLIUM_HUD", "WINEDLLOVERRIDES");

    static {
        for (String key : Arrays.asList("fullscreenStretched", "exclusiveXInput", "disableXinput", "enableRelativeMouse",
                "disableMouse", "simTouchScreen", "syncCpuTopology", "autoMesaGlVersionOverride", "rendererNative",
                "useDisplayX", "trueDisplayX", "displayXPerformanceMode", "displayXPresentAtRefreshRate",
                "displayXBackPressure", "displayXPrecisePresentation", "rendererSwapRB", "nativeFpsLimiterEnabled",
                "agvnVsyncPacing", AgvnSharpScreen.EXTRA_CHOICE, AgvnUnityQuality.EXTRA_OWN, AgvnRgssFiles.EXTRA_FRAME_SKIP,
                AgvnMenuChoices.SOFT_STRETCH, AgvnTouchMode.EXTRA_POINT, AgvnTouchMode.EXTRA_HOLD)) put(SETTINGS, key, ON);
        put(SETTINGS, "screenSize", "[1-9]\\d{2,3}x[1-9]\\d{2,3}");
        put(SETTINGS, AgvnQuality.EXTRA_QUALITY, "LOWEST|LOW|MEDIUM|HIGH|HIGHEST|FULL_HD");
        put(SETTINGS, AgvnGameImporter.EXTRA_TEXTURE_POOL, "\\d{1,4}");
        put(SETTINGS, "nativeFpsLimit", "\\d{1,3}");
        put(SETTINGS, "graphicsFpsPreset", "\\d{1,2}");
        for (String key : Arrays.asList("graphicsFilterMode", "graphicsPostFXMode", "graphicsColorMode", "rendererFilterMode"))
            put(SETTINGS, key, "\\d");
        for (String key : Arrays.asList("graphicsSharpness", "sharpnessLevel", "sharpnessDenoise"))
            put(SETTINGS, key, "\\d{1,3}(?:\\.\\d{1,3})?");
        put(SETTINGS, "sharpnessEffect", "None|CAS|DLS");
        put(SETTINGS, "surfaceFormat", "rgba8|bgra8");
        put(SETTINGS, "rendererPresentMode", "mailbox|fifo");
        put(SETTINGS, "rendererDriverId", VERSION);
        put(SETTINGS, "graphicsDriver", "wrapper|freedreno");
        put(SETTINGS, "dxwrapper", "wined3d|dxvk|dxvk\\+vkd3d");
        put(SETTINGS, "audioDriver", "alsa|pulseaudio|pulse-audio-gn|oboe");
        put(SETTINGS, "emulator", "(?i)fexcore|box64|wowbox64");
        put(SETTINGS, "fexcoreVersion", VERSION);
        put(SETTINGS, "box64Version", VERSION);
        put(SETTINGS, "fexcorePreset", "STABILITY|COMPATIBILITY|INTERMEDIATE|PERFORMANCE"); // "CUSTOM-1" is the other phone's own
        put(SETTINGS, "box64Preset", "STABILITY|COMPATIBILITY|INTERMEDIATE|PERFORMANCE");
        put(SETTINGS, "inputType", "\\d{1,2}");
        put(SETTINGS, "startupSelection", "[0-2]");
        put(SETTINGS, "cpuList", "\\d{1,2}(?:,\\d{1,2}){0,15}");
        SETTINGS.put("lc_all", AgvnLocale.VALID);
        put(SETTINGS, AgvnCameraSettings.EXTRA, "(?:[A-Za-z]{1,12}=[0-9.]{1,6}(?:;|$)){1,10}");

        put(DRIVER, "version", VERSION);
        put(DRIVER, "vulkanVersion", "1\\.[0-4]");
        put(DRIVER, "blacklistedExtensions", "[A-Za-z0-9_,]{0,2000}");
        put(DRIVER, "maxDeviceMemory", NUMBER);
        put(DRIVER, "presentMode", "mailbox|fifo|immediate|relaxed");
        for (String key : Arrays.asList("syncFrame", "disablePresentWait", "bcnEmulationCache")) put(DRIVER, key, ON);
        put(DRIVER, "resourceType", "auto|dmabuf|ahb|opaque");
        put(DRIVER, "bcnEmulation", "none|partial|full|auto");
        put(DRIVER, "bcnEmulationType", String.join("|", AgvnBcnLayer.TYPES));
        put(DRIVER, "gpuName", "[A-Za-z0-9 ()._+/-]{1,80}");

        for (String key : Arrays.asList("version", "vkd3dVersion", "ddrawrapper")) put(DIRECTX, key, VERSION);
        put(DIRECTX, "vkd3dLevel", "\\d{1,2}_\\d");
        for (String key : Arrays.asList("async", "asyncCache", "strict_shader_math", "maxFrameLatency")) put(DIRECTX, key, ON);
        put(DIRECTX, "csmt", "[0-3]");
        put(DIRECTX, "framerate", NUMBER);
        put(DIRECTX, "videoMemorySize", NUMBER);
        put(DIRECTX, "OffscreenRenderingMode", "fbo|backbuffer");
        put(DIRECTX, "renderer", "vulkan|gl");
        put(DIRECTX, "gpuName", "[A-Za-z0-9 ()._+/-]{1,80}");

        for (EnvVariableSpec known : EnvironmentVariablesEditorKt.getKnownEnvironmentVariables()) {
            List<String> values = new ArrayList<>();
            for (String option : known.getOptions()) values.add(Pattern.quote(option));
            String one = values.isEmpty() ? "[A-Za-z0-9._+-]{1,40}" : "(?:" + String.join("|", values) + ")";
            put(VARIABLES, known.getName(), known.getKind() == EnvValueKind.MULTI ? one + "(?:," + one + ")*" : one);
        }
        for (String name : Arrays.asList("DXVK_ASYNC", "WINE_OLD_MEDIA_SOURCE", "GC_DONT_GC",
                AgvnWrapperPasses.CONSTANTS, AgvnWrapperPasses.CLIP)) put(VARIABLES, name, ON);
        put(VARIABLES, "TU_AUTOTUNE_ALGO", "[a-z_]{1,20}");
        put(VARIABLES, "DXVK_FRAME_RATE", "\\d{1,3}");
        put(VARIABLES, "GC_INITIAL_HEAP_SIZE", "\\d{1,12}[kKmMgG]?");
        for (String name : LEFT) VARIABLES.remove(name);
    }

    private AgvnConfigRules() {}

    private static void put(Map<String, Pattern> rules, String key, String value) {
        rules.put(key, Pattern.compile(value));
    }

    /** True for a setting the app takes, whatever its value. */
    static boolean known(String key) {
        return SETTINGS.containsKey(key) || Arrays.asList("graphicsDriverConfig", "dxwrapperConfig", "wincomponents",
                "envVars", "execArgs").contains(key);
    }

    /**
     * {@code value} of setting {@code key} as a game may have it, put on {@code now}, what the game has; null when nothing of
     * it passes. What does not is named in {@code left}. {@code sameGpu}: this phone has the GPU the text was made on.
     */
    static String clean(String key, String value, String now, boolean sameGpu, List<String> left) {
        switch (key) {
            case "graphicsDriverConfig": return config(DRIVER, value, now, ';', left);
            case "dxwrapperConfig": return config(DIRECTX, value, now, ',', left);
            case "envVars": return variables(value, now, sameGpu, left);
            case "execArgs": return arguments(value, now, left);
            default:
                Pattern rule = key.equals("wincomponents") ? COMPONENTS : SETTINGS.get(key);
                if (rule != null && rule.matcher(value).matches()) return value;
                left.add(key);
                return null;
        }
    }

    /** {@code now} with each part of {@code config} that is known; null without any. */
    private static String config(Map<String, Pattern> rules, String config, String now, char separator, List<String> left) {
        String out = now;
        boolean any = false;
        for (String part : config.split(String.valueOf(separator))) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            Pattern rule = rules.get(part.substring(0, eq));
            if (rule == null || !rule.matcher(part.substring(eq + 1)).matches()) {
                if (eq < part.length() - 1) left.add(part.substring(0, eq)); // else it says nothing: "version="
                continue;
            }
            out = AgvnFixEdits.withConfigValue(out, part.substring(0, eq), part.substring(eq + 1), separator);
            any = true;
        }
        return any ? out : null;
    }

    /** The known variables of {@code vars}, beside those of {@code now} that no text decides ({@link #LEFT}, own ones). */
    private static String variables(String vars, String now, boolean sameGpu, List<String> left) {
        EnvVars out = new EnvVars();
        for (String part : now.split(" ")) {
            int eq = part.indexOf('=');
            if (eq > 0 && !taken(part.substring(0, eq), sameGpu)) out.put(part.substring(0, eq), part.substring(eq + 1));
        }
        for (String part : vars.trim().split("\\s+")) {
            int eq = part.indexOf('=');
            String name = eq > 0 ? part.substring(0, eq) : part;
            if (taken(name, sameGpu) && eq > 0 && VARIABLES.get(name).matcher(part.substring(eq + 1)).matches())
                out.put(name, part.substring(eq + 1));
            else if (!name.isEmpty() && !LEFT.contains(name) && (sameGpu || !GPU_VARIABLE.matcher(name).matches())) left.add(name);
        }
        return out.toString();
    }

    private static boolean taken(String name, boolean sameGpu) {
        return VARIABLES.containsKey(name) && (sameGpu || !GPU_VARIABLE.matcher(name).matches());
    }

    /**
     * The known arguments of {@code args} in place of those of {@code now}, whose others (the game's own, of its profile)
     * stay where they are; null when none is known.
     */
    private static String arguments(String args, String now, List<String> left) {
        List<String> theirs = split(args), out = new ArrayList<>();
        for (String each : split(now)) if (!ARGUMENT.matcher(each).matches() || theirs.contains(each)) out.add(each);
        for (String each : theirs) // what the game here has too is not left out
            if (!out.contains(each)) (ARGUMENT.matcher(each).matches() ? out : left).add(each);
        return theirs.stream().anyMatch(each -> ARGUMENT.matcher(each).matches()) ? String.join(" ", out) : null;
    }

    /** The arguments of {@code args}, in their order; a known one with its value is one. */
    private static List<String> split(String args) {
        List<String> out = new ArrayList<>();
        String[] words = args.trim().split("\\s+");
        for (int i = 0; i < words.length; i++) {
            String two = i + 1 < words.length ? words[i] + " " + words[i + 1] : "";
            boolean pair = ARGUMENT.matcher(two).matches();
            if (pair) i++;
            if (!words[i].isEmpty()) out.add(pair ? two : words[i]);
        }
        return out;
    }
}
