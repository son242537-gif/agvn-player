/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Profiles shipped inside the app (assets/agvn/game-profiles.json), tested by AGVN on real phones: a game folder without
 * its own agvn-profile.json still gets tuned settings when it matches an entry. Offline, no player data leaves the phone.
 * <pre>
 * {"schemaVersion": 1, "entries": [{"id": "my-game", "match": ["MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe"],
 *   "profile": {"name": "My Game", "exe": "MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe", "fpsLimit": 30}}]}
 * </pre>
 * An entry matches when every "match" path exists in the folder ("match" defaults to the profile exe). A generic exe
 * name such as Game.exe alone is rejected: add a second path that only this game has. A wrong entry is passed by, and a
 * wrong value in a profile left out ({@link AgvnProfileMend}): one game's slip costs the others nothing.
 * <p>The root's "catalogVersion" says which of two lists is the newer: the phone uses the one in the APK unless the
 * player's "Kiểm tra cập nhật" brought a newer one from this repository's Releases ({@link AgvnProfileList}). An
 * entry with "minApp" is for apps of that version code and up; an older app passes it by.
 */
public final class AgvnProfileCatalog {
    public static final String ASSET = "agvn/game-profiles.json";
    /** Exe names many unrelated games share; mirrored by tools/agvn/them-vao-kho-cau-hinh.py. */
    static final List<String> GENERIC = Arrays.asList("game.exe", "rpg_rt.exe", "nw.exe", "launcher.exe", "start.exe",
            "play.exe", "main.exe", "setup.exe");
    static final AgvnProfileCatalog EMPTY = new AgvnProfileCatalog(new ArrayList<>());

    private static AgvnProfileCatalog current;

    static final class Entry {
        final String id;
        final List<String> match;
        final JsonObject profile;
        /** The lowest app version code this entry is for; 0: every app. */
        final long minApp;

        Entry(String id, List<String> match, JsonObject profile, long minApp) {
            this.id = id;
            this.match = match;
            this.profile = profile;
            this.minApp = minApp;
        }
    }

    private final List<Entry> entries;
    /** The list's "catalogVersion"; 0 when it has none. */
    final int version;

    private AgvnProfileCatalog(List<Entry> entries) {
        this(entries, 0);
    }

    private AgvnProfileCatalog(List<Entry> entries, int version) {
        this.entries = entries;
        this.version = version;
    }

    /**
     * The list this phone uses: the one in the APK, or the downloaded one when that is the newer. Empty (never
     * null) when the asset is missing or broken.
     */
    public static synchronized AgvnProfileCatalog get(Context ctx) {
        if (current == null) {
            AgvnProfileCatalog own = EMPTY;
            try {
                own = parse(FileUtils.readString(ctx, ASSET));
            } catch (Exception ignored) {
                // a broken asset: games get automatic settings
            }
            current = newer(own, AgvnProfileList.stored(ctx, own.version)).forApp(AgvnUpdater.installedCode(ctx));
        }
        return current;
    }

    /** A newer list has just been stored: the next {@link #get} reads it. */
    static synchronized void reload() {
        current = null;
    }

    /** Pure: {@code downloaded} only when it is there and newer than the app's {@code own} list. */
    static AgvnProfileCatalog newer(AgvnProfileCatalog own, AgvnProfileCatalog downloaded) {
        return downloaded != null && downloaded.version > own.version ? downloaded : own;
    }

    /** Pure: this list without the entries meant for a newer app than {@code appCode}. */
    AgvnProfileCatalog forApp(long appCode) {
        List<Entry> fit = new ArrayList<>();
        for (Entry e : entries) if (e.minApp <= appCode) fit.add(e);
        return fit.size() == entries.size() ? this : new AgvnProfileCatalog(fit, version);
    }

    /** The list in {@code json}, without the entries that are wrong; throws for what is no list of this format. */
    public static AgvnProfileCatalog parse(String json) throws AgvnProfileException {
        List<Entry> entries = new ArrayList<>();
        int version;
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.get("schemaVersion").getAsInt() != 1) throw new AgvnProfileException("Kho cấu hình: sai schemaVersion.");
            version = root.has("catalogVersion") ? root.get("catalogVersion").getAsInt() : 0;
            for (JsonElement el : root.getAsJsonArray("entries")) {
                try {
                    entries.add(entry(el.getAsJsonObject(), String.valueOf(entries.size())));
                } catch (AgvnProfileException | RuntimeException e) { // one game's slip took the whole list with it
                    Log.w("AGVN", "an entry of the list of game profiles is passed by: " + e.getMessage());
                }
            }
        } catch (AgvnProfileException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AgvnProfileException("Kho cấu hình bị lỗi định dạng JSON.");
        }
        return new AgvnProfileCatalog(entries, version);
    }

    private static Entry entry(JsonObject e, String number) throws AgvnProfileException {
        JsonObject profile = e.getAsJsonObject("profile");
        if (profile == null) throw new AgvnProfileException("Kho cấu hình: một mục thiếu \"profile\".");
        List<String> match = new ArrayList<>();
        JsonArray m = e.getAsJsonArray("match");
        if (m != null) for (JsonElement p : m) match.add(p.getAsString().replace('\\', '/'));
        if (match.isEmpty() && profile.has("exe")) match.add(profile.get("exe").getAsString().replace('\\', '/'));
        String id = e.has("id") ? e.get("id").getAsString() : number;
        if (!isSpecific(match)) throw new AgvnProfileException("Kho cấu hình: \"" + id + "\" cần đường dẫn riêng của game.");
        return new Entry(id, match, profile, e.has("minApp") ? e.get("minApp").getAsLong() : 0);
    }

    /** True unless the paths are empty, climb out of the folder, or are just one generic exe name. */
    static boolean isSpecific(List<String> match) {
        if (match.isEmpty()) return false;
        for (String p : match) if (p.isEmpty() || p.startsWith("/") || p.contains("..") || p.contains(":")) return false;
        if (match.size() > 1) return true;
        String only = match.get(0);
        return only.contains("/") || !GENERIC.contains(only.toLowerCase(Locale.ROOT));
    }

    public int size() {
        return entries.size();
    }

    /** A fresh profile for {@code gameDir} (name defaults to the folder title), or null when no entry matches. */
    public AgvnProfile find(File gameDir) {
        for (Entry e : entries) {
            boolean all = true;
            for (String p : e.match) if (!new File(gameDir, p).exists()) { all = false; break; }
            if (!all) continue;
            Map<String, String> wrong = new LinkedHashMap<>();
            AgvnProfile p = AgvnProfileMend.read(e.profile.toString(), gameDir, wrong);
            if (!wrong.isEmpty()) Log.w("AGVN", "game profile " + e.id + ": left out: " + wrong);
            if (p != null) return p; // else nothing in it can be used: the folder falls back to auto settings
        }
        return null;
    }
}
