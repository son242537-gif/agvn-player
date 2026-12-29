/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the Windows version of a page game (Tyrano, NW.js, Electron) has saved, and the way there and back
 * ({@link AgvnPageSaveMove}): its page's storage in the Chromium profile of NW.js or Electron ({@link AgvnChromeStore},
 * {@link AgvnOldChromeStore}), a Tyrano game's .sav files ({@link AgvnTyranoSav}), and the files its scripts write, in the
 * game's folder, which "Chạy nhẹ" reads as they are, or in the Windows user folder.
 */
final class AgvnWindowsPageSaves {
    private static final String STORAGE = "Local Storage";
    private static final Pattern OWN_PROFILE = Pattern.compile("--user-data-dir=\\\\?\"?([^\"\\s\\\\]+)");
    /** Of Chromium in an Electron game's folder of data, no save of the game's. */
    private static final Pattern CHROMIUM = Pattern.compile("(?i)(?:local|session|shared|blob)[ _]?storage.*|indexeddb|databases|network.*"
            + "|partitions|.*cache|crash.*|dictionaries|shared dictionary|service worker|webstorage|web data.*|preferences|local state"
            + "|cookies.*|lockfile|lock|dips.*|trust tokens.*|transportsecurity|quotamanager.*|origin bound certs.*|gpu.*|logs"
            + "|interestgroups.*|privateaggregation.*|sharedstorage.*|devtoolsactiveport|video ?decode.*|singleton.*");

    private final File gameDir, index, profile;
    /** package.json's names, the one it shows first. */
    private final List<String> names = new ArrayList<>();
    private final boolean electron;
    private String text = "";

    /** The game with first page {@code index}, and the Windows user folder {@code profile} it ran in, null for none. */
    AgvnWindowsPageSaves(File index, File profile) {
        this.index = index;
        this.profile = profile;
        gameDir = AgvnLightGame.folderOf(index);
        electron = AgvnElectronGame.gameDirOf(index) != null;
        String json = electron ? AgvnElectronGame.packageJson(gameDir) : AgvnNwjsGame.read(new File(gameDir, AgvnNwjsGame.PACKAGE));
        if (json != null) text = json;
        for (String key : new String[]{"productName", "name"}) {
            String name = string(text, key);
            if (name != null && name.matches("[^/\\\\:*?\"<>|\\p{Cntrl}]*[^/\\\\:*?\"<>|\\p{Cntrl}. ]") && !names.contains(name)) names.add(name);
        }
    }

    private static String string(String json, String key) {
        try {
            JsonElement all = JsonParser.parseString(json);
            JsonElement e = all.isJsonObject() ? ((JsonObject) all).get(key) : null;
            return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The folders whose "Local Storage" may be the game's. */
    private List<File> homes() {
        List<File> out = new ArrayList<>();
        Matcher own = OWN_PROFILE.matcher(text); // "chromium-args", in the game's folder
        if (!electron && own.find()) out.add(new File(gameDir, own.group(1).replace('\\', '/') + "/Default"));
        if (profile != null) for (String name : names) {
            if (electron) out.add(new File(profile, "AppData/Roaming/" + name));
            else for (String at : new String[]{"/User Data/Default", ""}) out.add(new File(profile, "AppData/Local/" + name + at));
        }
        return out;
    }

    /** What the page has on Windows; nothing when it was never there. */
    Map<String, String> read() throws IOException {
        Map<String, String> out = new TreeMap<>();
        for (File home : homes()) {
            AgvnChromeStore store = AgvnChromeStore.open(new File(home, STORAGE + "/leveldb"));
            File old = store == null ? AgvnOldChromeStore.file(new File(home, STORAGE)) : null;
            if (store != null) out.putAll(store.values());
            else if (old != null) out.putAll(AgvnOldChromeStore.values(old));
            if (!out.isEmpty()) break;
        }
        out.putAll(AgvnTyranoSav.read(gameDir));
        return out;
    }

    /**
     * {@code values}, all the page has on "Chạy nhẹ", to Windows; {@code written}: the folder of the files it wrote there
     * ({@link AgvnHtmlDisk}). False when Windows has no place for them: the game has never run there.
     */
    boolean write(Map<String, String> values, File written) throws IOException {
        Map<String, String> storage = new TreeMap<>(values);
        storage.keySet().removeIf(key -> key.startsWith(AgvnHtmlDisk.PREFIX));
        boolean files = AgvnTyranoSav.used(index.getParentFile()), there = files || storage.isEmpty();
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            if (files) AgvnTyranoSav.write(storage, gameDir, copy);
            for (Map.Entry<String, String> e : values.entrySet()) {
                File to = e.getKey().startsWith(AgvnHtmlDisk.PREFIX) ? file(e.getKey().substring(AgvnHtmlDisk.PREFIX.length())) : null;
                if (to != null) copy.add(new ByteArrayInputStream(AgvnHtmlDisk.bytes(e.getValue())), to, System.currentTimeMillis());
            }
            int base = written.getPath().length();
            for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(written, "", null))) {
                File to = file(f.getPath().substring(base).replace(File.separatorChar, '/'));
                if (to != null) copy.add(f, to);
            }
            if (!files && !storage.isEmpty()) for (File home : homes()) {
                AgvnChromeStore store = AgvnChromeStore.open(new File(home, STORAGE + "/leveldb"));
                File old = store == null ? AgvnOldChromeStore.file(new File(home, STORAGE)) : null;
                if (store == null && old == null) continue;
                if (store != null) store.replace(storage);
                else AgvnOldChromeStore.replace(old, storage);
                there = true;
                break;
            }
            if (there) copy.finish(false);
        }
        return there;
    }

    /**
     * Where Windows has the file the game's scripts know as {@code path}: in the user folder, or the game's. Null for one
     * that may not go there: in an app.asar, or in the place of a file of the game that is no save by its folder.
     */
    private File file(String path) throws IOException {
        if ((path + "/").contains("/../")) return null;
        if (path.startsWith("/AppData/")) return profile != null ? new File(profile, path.substring(1)) : null;
        boolean pc = path.startsWith(AgvnElectronFiles.PREFIX + "/");
        String in = pc ? path.substring(AgvnElectronFiles.PREFIX.length()) : path;
        File root = pc ? gameDir : index.getParentFile(), to = AgvnHtmlFs.walk(root, in.replace("%", "%25"));
        if (AgvnAsar.archiveOf(new File(root, in)) != null) return null;
        return to == null ? new File(root, in.substring(1)) : to.isFile() && in.matches("(?i)/(?:www/)?(?:user)?sav[^/]*/.*") ? to : null;
    }

    /** The files an Electron game's main script keeps in the Windows user folder, by their paths there. */
    Map<String, File> files() throws IOException {
        Map<String, File> out = new TreeMap<>();
        if (electron && profile != null) for (String name : names) {
            File home = new File(profile, "AppData/Roaming/" + name);
            File[] all = home.listFiles();
            if (all != null) for (File top : all) {
                if (CHROMIUM.matcher(top.getName()).matches()) continue;
                if (top.isFile()) out.put("AppData/Roaming/" + name + "/" + top.getName(), top);
                else for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(top, "", null)))
                    out.put(f.getPath().substring(profile.getPath().length() + 1).replace(File.separatorChar, '/'), f);
            }
        }
        return out;
    }

    /**
     * What the page is to have on "Chạy nhẹ" once it takes {@code windows}, with {@code page} there now, last changed at
     * {@code time}. Of the files its scripts write the newest counts: those Windows has written since are read where they
     * are, and those in the user folder go to {@code written}, where the game's main script finds them
     * ({@link AgvnHtmlMainPart}).
     */
    Map<String, String> toLight(Map<String, String> windows, Map<String, String> page, long time, File written) throws IOException {
        Map<String, String> out = new TreeMap<>(windows.isEmpty() ? page : windows); // none: only files, and it keeps what it has
        for (Map.Entry<String, String> e : page.entrySet()) {
            if (!e.getKey().startsWith(AgvnHtmlDisk.PREFIX)) continue;
            File there = file(e.getKey().substring(AgvnHtmlDisk.PREFIX.length()));
            if (there == null || there.lastModified() <= time) out.put(e.getKey(), e.getValue());
            else out.remove(e.getKey());
        }
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            int base = written.getPath().length();
            for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(written, "", null))) {
                File there = file(f.getPath().substring(base).replace(File.separatorChar, '/'));
                if (there != null && there.lastModified() > f.lastModified()) copy.add(there, f);
            }
            for (Map.Entry<String, File> e : files().entrySet())
                if (!new File(written, e.getKey()).exists() && !out.containsKey(AgvnHtmlDisk.PREFIX + "/" + e.getKey()))
                    copy.add(e.getValue(), new File(written, e.getKey()));
            copy.finish(false);
        }
        return out;
    }
}
