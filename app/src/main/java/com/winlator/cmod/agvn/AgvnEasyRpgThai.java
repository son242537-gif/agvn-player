/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Thai text on EasyRPG Player: its built-in fonts have no Thai letters, and each one came out as "?". A game that says
 * its text is Thai gets the phone's own Thai font; a letter that font lacks still comes from the built-in ones. Pure
 * Java (JVM-testable).
 */
final class AgvnEasyRpgThai {
    static final File PHONE_FONTS = new File("/system/fonts");
    /** RPG_RT.ini, [EasyRPG]: the code page of the game's text, a number. The Player never finds Thai by itself. */
    private static final Pattern THAI = Pattern.compile("(?im)^[ \\t]*Encoding[ \\t]*=[ \\t]*874\\b");
    /** Kept by the Player's own settings screen: a font the player picked there. */
    private static final Pattern PICKED = Pattern.compile("(?m)^[ \\t]*Font[12][ \\t]*=[ \\t]*\\S");

    private AgvnEasyRpgThai() {}

    /** More of the Player's command line for {@code gameDir}; empty when its text is not Thai or a font is picked. */
    static List<String> args(File gameDir, File configDir, File phoneFonts) {
        if (!THAI.matcher(read(AgvnRgssGame.child(gameDir, "RPG_RT.ini"))).find()
                || PICKED.matcher(read(new File(configDir, "config.ini"))).find()) return Collections.emptyList();
        String font = font(phoneFonts);
        List<String> args = new ArrayList<>();
        if (font != null) for (String option : new String[]{"--font1", "--font2"}) { // a game picks one of the two
            args.add(option);
            args.add(font);
        }
        return args;
    }

    /** The phone's Thai font of a plain weight, the one made for low lines of text ("UI") first; null when it has none. */
    private static String font(File dir) {
        String best = null;
        int bestScore = 0;
        for (File f : AgvnRgssGame.list(dir)) {
            String name = f.getName();
            if (!name.matches("(?i).*thai.*\\.(ttf|otf)") || name.matches("(?i).*(bold|serif|italic|looped).*")) continue;
            int score = 1 + (name.contains("ThaiUI") ? 2 : 0) + (name.contains("Regular") ? 1 : 0);
            if (score > bestScore) {
                best = f.getPath();
                bestScore = score;
            }
        }
        return best;
    }

    private static String read(File f) {
        try {
            return f != null && f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1) : "";
        } catch (IOException e) {
            return "";
        }
    }
}
