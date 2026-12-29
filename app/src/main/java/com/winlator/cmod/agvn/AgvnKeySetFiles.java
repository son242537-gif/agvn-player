/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/**
 * What the player does with a key set as a whole ({@link AgvnKeySets}): another name or away with it, from [⋮] in
 * "Bộ phím ảo" ({@link AgvnKeySetMenu}), and from one phone to another: "Gửi cho bạn bè" writes it as a file, "Nhập" in
 * "Điều khiển" takes a friend's file in as one more set. AGVN's own layouts are never touched. Pure Java, files only.
 */
public final class AgvnKeySetFiles {
    /** Beside the sets, whose folder holds nothing else: the highest number a deleted set had. */
    private static final String NUMBERS = "agvn-key-sets.properties", GONE = "gone";

    private AgvnKeySetFiles() {}

    private static File file(File dir, int id) {
        return new File(dir, "controls-" + id + ".icp");
    }

    /**
     * Gives the player's set {@code id} another name, with a number when another set has it. Its file keeps its time: with
     * a new one a "Chạy nhẹ" game would take the set for one with new keys, and put the player's own of that game aside
     * ({@link AgvnLightPick#ownIsNewest}). False when it cannot.
     */
    static boolean rename(File dir, int id, String name) {
        if (AgvnControlsFork.isReservedId(id) || !file(dir, id).isFile()) return false;
        Set<String> taken = new HashSet<>();
        for (AgvnKeySets.Entry set : AgvnKeySets.list(dir)) if (set.id != id) taken.add(set.name);
        long edited = file(dir, id).lastModified();
        if (AgvnKeySets.save(dir, AgvnKeySets.json(dir, id), AgvnControlsFork.uniqueName(name, taken), id) != id) return false;
        file(dir, id).setLastModified(edited);
        return true;
    }

    /**
     * Writes a set as "Điều khiển" saves it. When only its name or its gamepads changed, not the keys on the screen, the
     * file keeps its time, for the reason above.
     */
    public static boolean write(File file, String json) {
        long edited = file.lastModified();
        boolean same = false;
        try {
            JsonElement keys = JsonParser.parseString(json).getAsJsonObject().get("elements");
            same = keys != null && keys.equals(JsonParser.parseString(FileUtils.readString(file)).getAsJsonObject().get("elements"));
        } catch (RuntimeException e) {
            // a new set, or a file that was none
        }
        if (!FileUtils.writeString(file, json)) return false;
        if (same && edited > 0) file.setLastModified(edited);
        return true;
    }

    static void delete(File dir, int id) {
        if (AgvnControlsFork.isReservedId(id)) return;
        goes(dir, id);
        file(dir, id).delete();
    }

    /**
     * The number of a new set, never one that a deleted set had. A game knows its set by the number alone, so every
     * game that used the deleted one would start with the new set's keys, and [✎] would change them for both games.
     */
    public static int nextId(File dir) {
        Set<Integer> ids = AgvnControlsFork.idsOf(dir.list());
        ids.add(lastGone(dir));
        return AgvnControlsFork.nextForkId(ids);
    }

    /** Set {@code id} is about to be deleted: {@link #nextId} goes on from it. */
    public static void goes(File dir, int id) {
        if (AgvnControlsFork.isReservedId(id) || id <= lastGone(dir)) return;
        Properties numbers = new Properties();
        numbers.setProperty(GONE, String.valueOf(id));
        AgvnPropsFile.store(numbers, new File(dir.getParentFile(), NUMBERS), "AGVN Player: key sets");
    }

    private static int lastGone(File dir) {
        return AgvnControlsFork.parseId(AgvnPropsFile.load(new File(dir.getParentFile(), NUMBERS)).getProperty(GONE));
    }

    /** Whether the set a game was given ({@code controlsProfile}) is no longer there: the game would start without keys. */
    static boolean gone(File dir, String id) {
        int set = AgvnControlsFork.parseId(id);
        return set > 0 && !file(dir, set).isFile();
    }

    /** Set {@code id} as a file in {@code folder}, called as the set is; null when it cannot be read or written. */
    static File forFriend(File dir, int id, File folder) {
        String json = AgvnKeySets.json(dir, id), name = AgvnKeySets.name(json);
        String set = AgvnKeySets.profileJson(json, id, name);
        if (set == null) return null;
        File out = new File(folder, AgvnLogFolders.safeName(name) + ".icp");
        try {
            Files.createDirectories(folder.toPath());
            Files.write(out.toPath(), set.getBytes(StandardCharsets.UTF_8));
            return out;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * The set in a file from "Gửi cho bạn bè" or "Xuất", to keep as set {@code id} beside those named {@code taken}: two
     * players' sets for one game have the same name, and the player could not tell his own from it. Null when the file
     * holds no key set.
     */
    public static String received(String json, int id, Collection<String> taken) {
        String name = AgvnKeySets.name(json);
        return name.isEmpty() ? null : AgvnKeySets.profileJson(json, id, AgvnControlsFork.uniqueName(name, taken));
    }
}
