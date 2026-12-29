/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Everything "Lưu hồ sơ game" saw set for a game on this phone, for when it is added again after it left the library.
 * agvn-profile.json in the game's folder holds only what suits any phone ({@link AgvnProfileSettings}): the driver,
 * screen, Đồ họa, keys and FPS a player chose here went with the library entry. This file keeps them, in
 * AGVN-Player/game-configs on the phone's storage (a reinstall keeps it), one per game folder, and "Thêm game" on that
 * folder takes them back ({@link AgvnReimport#keep}) while its exe is the same. Pure Java but {@link #root}.
 */
final class AgvnSavedConfig {
    private static final String PATH = "#path=", EXE = "#exe=";

    private AgvnSavedConfig() {}

    static File root() {
        return new File(AgvnGameImporter.getProfilesRoot().getParentFile(), "game-configs");
    }

    /** The file for game folder {@code gameDir} under {@code root}. */
    static File fileFor(File root, File gameDir) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1")
                    .digest(gameDir.getAbsolutePath().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 10; i++) hex.append(String.format("%02x", hash[i] & 0xff));
            return new File(root, hex + ".txt");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Writes the player's settings of {@code s} ({@link AgvnReimport#PLAYER}); false when it could not. */
    static boolean save(File root, Shortcut s, File gameDir, String exe) {
        return save(root, s::getExtra, gameDir, exe);
    }

    /** {@link #save} with the game's settings read by {@code extra} ("" for none). */
    static boolean save(File root, Function<String, String> extra, File gameDir, String exe) {
        StringBuilder out = new StringBuilder(PATH).append(gameDir.getAbsolutePath()).append('\n');
        out.append(EXE).append(exe == null ? "" : exe).append('\n');
        for (String key : AgvnReimport.PLAYER) {
            String value = extra.apply(key);
            if (!value.isEmpty() && value.indexOf('\n') < 0) out.append(key).append('=').append(value).append('\n');
        }
        root.mkdirs();
        return FileUtils.writeString(fileFor(root, gameDir), out.toString());
    }

    /** {@code from} is {@code to} now: what was saved for a game in it is found for its new folder. */
    static void moved(File root, File from, File to) {
        File[] files = root.listFiles((dir, name) -> name.endsWith(".txt"));
        if (files != null) for (File file : files) {
            String text = FileUtils.readString(file);
            int end = text.indexOf('\n');
            String now = end > 0 && text.startsWith(PATH) ? AgvnFollowGames.path(text.substring(PATH.length(), end), from, to) : null;
            File there = now != null ? fileFor(root, new File(now)) : file;
            if (!there.equals(file) && FileUtils.writeString(there, PATH + now + text.substring(end))) file.delete();
        }
    }

    /** The settings saved for {@code gameDir} with exe {@code exe} (relative to it); empty when none or another exe. */
    static Map<String, String> load(File root, File gameDir, String exe) {
        Map<String, String> out = new LinkedHashMap<>();
        File file = fileFor(root, gameDir);
        if (!file.isFile()) return out;
        String path = null, savedExe = null;
        for (String line : FileUtils.readLines(file)) {
            if (line.startsWith(PATH)) path = line.substring(PATH.length());
            else if (line.startsWith(EXE)) savedExe = line.substring(EXE.length());
            else if (line.indexOf('=') > 0 && AgvnReimport.PLAYER.contains(line.substring(0, line.indexOf('='))))
                out.put(line.substring(0, line.indexOf('=')), line.substring(line.indexOf('=') + 1));
        }
        boolean same = gameDir.getAbsolutePath().equals(path) && exe != null && savedExe != null
                && sameExe(exe, savedExe);
        if (!same) out.clear(); // another game in that folder now
        return out;
    }

    private static boolean sameExe(String a, String b) {
        return a.replace('\\', '/').equalsIgnoreCase(b.replace('\\', '/'));
    }
}
