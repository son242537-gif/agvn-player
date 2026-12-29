/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the Windows version of a page game (Tyrano, NW.js, Electron) has saved, and the way there and back
 * ({@link AgvnPageSaveMove}): its page's storage in the Chromium profile of NW.js or Electron ({@link AgvnPageProfile}),
 * a Tyrano game's .sav files ({@link AgvnTyranoSav}), and the files its scripts write, in the game's folder, which "Chạy
 * nhẹ" reads as they are, or in the Windows user folder. Whatever is replaced on the way, there or here, is first kept in
 * the game's folder under a name with the date.
 */
final class AgvnWindowsPageSaves {
    private static final Pattern OWN_PROFILE = Pattern.compile("--user-data-dir=\\\\?\"?([^\"\\s\\\\]+)");

    private final File gameDir, index, profile;
    /** package.json's names ({@link AgvnPageNames}), without those in {@link #taken}. */
    private final List<String> names;
    /** Names other games of the library go by: what is kept under one may be theirs, and is left alone. */
    private final Set<String> taken = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    /** The saves in the Windows user folder may be another game's, by every name this one has. */
    final boolean shared;
    private final boolean electron;
    private final String text;

    /**
     * The game with first page {@code index}, and the Windows user folder {@code profile} it ran in, null for none; {@code
     * others}: gives the names of the library's other games ({@link AgvnPageNames#others}), asked only where they matter.
     */
    AgvnWindowsPageSaves(File index, File profile, Supplier<Set<String>> others) {
        this.index = index;
        this.profile = profile;
        gameDir = AgvnLightGame.folderOf(index);
        electron = AgvnElectronGame.gameDirOf(index) != null;
        text = AgvnPageNames.json(gameDir, electron);
        names = AgvnPageNames.of(text);
        String in = electron ? "AppData/Roaming/" : "AppData/Local/";
        boolean there = false;
        if (profile != null) for (String name : names) there |= new File(profile, in + name).isDirectory();
        if (there) taken.addAll(others.get());
        shared = names.removeIf(taken::contains) && names.isEmpty();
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
        AgvnPageProfile there = AgvnPageProfile.in(homes());
        Map<String, String> out = there != null ? new TreeMap<>(there.values) : new TreeMap<>();
        out.putAll(AgvnTyranoSav.read(gameDir));
        return out;
    }

    enum Step { NOTHING, MOVE, ASK }

    /**
     * What to do about the saves as the game goes to "Chạy nhẹ" ({@code light}) or to Windows: nothing when that side has all
     * of the other's, a move when it has none, else ask. {@code page} changed last at {@code time}; the rest: {@link #write}.
     */
    Step step(Map<String, String> page, File written, long time, boolean light) throws IOException {
        Map<String, String> there = read();
        Map<String, File> files = files();
        boolean here = !page.isEmpty() || written.isDirectory(), differs = false, all = true;
        AgvnPageWritten own = new AgvnPageWritten(page, written, time);
        for (Map.Entry<String, File> e : places(own).entrySet()) {
            boolean same = own.same(e.getKey(), e.getValue());
            all &= same;
            differs |= !same && e.getValue().isFile() && (!light || own.older(e.getKey(), e.getValue()));
        }
        if (light) {
            files.keySet().removeIf(path -> own.has("/" + path));
            if (!differs && files.isEmpty() && page.entrySet().containsAll(there.entrySet())) return Step.NOTHING;
            return here ? Step.ASK : Step.MOVE;
        }
        if (!here || all && there.entrySet().containsAll(storage(page).entrySet())) return Step.NOTHING;
        return differs || !there.isEmpty() || !files.isEmpty() ? Step.ASK : Step.MOVE;
    }

    /** What of {@code page} goes to the page's storage on Windows, or to a Tyrano game's .sav files. */
    private Map<String, String> storage(Map<String, String> page) {
        Map<String, String> out = new TreeMap<>(page);
        boolean files = AgvnTyranoSav.used(index.getParentFile());
        out.keySet().removeIf(key -> key.startsWith(AgvnHtmlDisk.PREFIX) || files && !AgvnTyranoSav.is(key));
        return out;
    }

    /** Where Windows has each of the files the page wrote, there or not. */
    private Map<String, File> places(AgvnPageWritten own) throws IOException {
        Map<String, File> out = new LinkedHashMap<>();
        for (String path : own.paths()) {
            File to = file(path);
            if (to != null) out.put(path, to);
        }
        return out;
    }

    /**
     * {@code values}, all the page has on "Chạy nhẹ", to Windows, beside what else is there; {@code written}: the folder of
     * the files it wrote there ({@link AgvnHtmlDisk}). False when Windows has no place for them: the game has never run
     * there, or the place may be another game's ({@link #shared}).
     */
    boolean write(Map<String, String> values, File written) throws IOException {
        Map<String, String> storage = storage(values), was = read();
        boolean files = AgvnTyranoSav.used(index.getParentFile());
        AgvnPageProfile there = files || storage.isEmpty() ? null : AgvnPageProfile.in(homes());
        if (!files && !storage.isEmpty() && there == null) return false;
        File kept = AgvnPageWritten.kept(written, "windows");
        try (AgvnSaveCopy copy = new AgvnSaveCopy(); AgvnSaveCopy before = new AgvnSaveCopy()) {
            if (files) AgvnTyranoSav.write(storage, gameDir, copy);
            AgvnPageWritten own = new AgvnPageWritten(values, written, 0);
            for (Map.Entry<String, File> e : places(own).entrySet()) {
                if (own.same(e.getKey(), e.getValue())) continue;
                if (e.getValue().isFile()) before.add(e.getValue(), new File(kept, e.getKey()));
                own.add(e.getKey(), e.getValue(), copy);
            }
            if (!was.isEmpty() && !was.entrySet().containsAll(storage.entrySet())) AgvnHtmlStoreFile.keep(new File(kept.getPath() + ".json"), was);
            before.finish(false);
            if (there != null) there.put(storage);
            copy.finish(false);
        }
        return true;
    }

    /**
     * Where Windows has the file the game's scripts know as {@code path}: in the user folder, or the game's. Null for one
     * that may not go there: in an app.asar, or in the place of a file of the game that is no save by its folder.
     */
    private File file(String path) throws IOException {
        if ((path + "/").contains("/../")) return null;
        if (path.startsWith("/AppData/")) {
            String[] parts = path.split("/"); // "", AppData, Roaming, the game's name
            return profile != null && !(parts.length > 3 && taken.contains(parts[3])) ? new File(profile, path.substring(1)) : null;
        }
        boolean pc = path.startsWith(AgvnElectronFiles.PREFIX + "/");
        String in = pc ? path.substring(AgvnElectronFiles.PREFIX.length()) : path;
        File root = pc ? gameDir : index.getParentFile(), to = AgvnHtmlFs.walk(root, in.replace("%", "%25"));
        if (AgvnAsar.archiveOf(new File(root, in)) != null) return null;
        return to == null ? new File(root, in.substring(1)) : to.isFile() && in.matches("(?i)/(?:www/)?(?:user)?sav[^/]*/.*") ? to : null;
    }

    /** The files an Electron game's main script keeps in the Windows user folder, by their paths there. */
    Map<String, File> files() throws IOException {
        return electron && profile != null ? AgvnPageProfile.files(profile, names) : new TreeMap<>();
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
        File kept = AgvnPageWritten.kept(written, "light");
        try (AgvnSaveCopy copy = new AgvnSaveCopy(); AgvnSaveCopy before = new AgvnSaveCopy()) {
            for (Map.Entry<String, File> e : places(new AgvnPageWritten(Collections.emptyMap(), written, 0)).entrySet()) {
                File own = new File(written, e.getKey()), there = e.getValue();
                if (there.lastModified() <= own.lastModified() || FileUtils.contentEquals(there, own)) continue;
                before.add(own, new File(kept, e.getKey()));
                copy.add(there, own);
            }
            for (Map.Entry<String, File> e : files().entrySet())
                if (!new File(written, e.getKey()).exists() && !out.containsKey(AgvnHtmlDisk.PREFIX + "/" + e.getKey()))
                    copy.add(e.getValue(), new File(written, e.getKey()));
            before.finish(false);
            copy.finish(false);
        }
        return out;
    }
}
