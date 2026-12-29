/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** The command line of a game in "Nhận cấu hình" ({@link AgvnConfigRules}): what of a friend's goes into the player's own. */
final class AgvnConfigArguments {
    /** What engines are told on their command line, as the app's lists and fixes do, or as players commonly do. */
    private static final Pattern ARGUMENT = Pattern.compile("(?i)--?force-(?:gfx-direct|d3d11-singlethreaded|dx9|d3d9|d3d11|d3d12|glcore|vulkan)"
            + "|/d3d9|-popupwindow|-screen-(?:width|height) \\d{3,4}|-screen-fullscreen [01]|-window-mode (?:exclusive|borderless|windowed)"
            + "|-nothreadtimeout|-(?:dx|d3d)(?:9|11|12)|-vulkan|-opengl|-sm[45]|-windowed|-fullscreen|-res[xy]=\\d{3,4}"
            + "|--rendering-method (?:mobile|forward_plus|gl_compatibility)"
            + "|--rendering-driver (?:vulkan|d3d12|opengl3|opengl3_angle|opengl3_es)|--video-driver GLES[23]");
    /** Those that go by the phone, how the game draws and how large: not taken from one with another GPU. */
    private static final Pattern PHONE_ARGUMENT = Pattern.compile("(?i)--?force-(?:dx9|d3d9|d3d11|d3d12|glcore|vulkan)|/d3d9"
            + "|-screen-(?:width|height) .*|-(?:dx|d3d)(?:9|11|12)|-vulkan|-opengl|-sm[45]|-res[xy]=.*|--(?:rendering|video)-.*");

    private AgvnConfigArguments() {}

    /**
     * The known arguments of {@code args} in place of those of {@code now}, whose others (the game's own, of its profile)
     * stay where they are; null when none is known, but for a line that is the game's own without what was added here.
     */
    static String merge(String args, String now, boolean sameGpu, List<String> left) {
        List<String> theirs = split(args), out = new ArrayList<>();
        if (!sameGpu) theirs.removeIf(each -> PHONE_ARGUMENT.matcher(each).matches());
        for (String each : split(now)) if (!known(each, sameGpu) || theirs.contains(each)) out.add(each);
        boolean theirsAlone = !theirs.isEmpty() && out.containsAll(theirs);
        for (String each : theirs) // what the game here has too is not left out
            if (!out.contains(each)) (known(each, sameGpu) ? out : left).add(each);
        return theirsAlone || theirs.stream().anyMatch(each -> known(each, sameGpu)) ? String.join(" ", out) : null;
    }

    private static boolean known(String argument, boolean sameGpu) {
        return ARGUMENT.matcher(argument).matches() && (sameGpu || !PHONE_ARGUMENT.matcher(argument).matches());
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
