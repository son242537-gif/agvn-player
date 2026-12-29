/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * "Đây là bản mới" ({@link AgvnImportTwin}): the card of a version just added goes on where the old one's was. A new version
 * joined the old one's environment and got its saves, but began with the settings of any new game: the player set the
 * screen, the driver and the keys again at each update of a game that has one a month. Only by that button: the same exe
 * name and title may be another game's. The old card stays as it is; {@link AgvnOldVersion} asks about it later.
 */
final class AgvnNewVersion {
    /** What a card has beside its settings ({@link AgvnReimport#PLAYER}) that is of the player, not of the files. */
    private static final String[] OWN = {"favorite", "lastRunAt", AgvnEasyRpgRtp.EXTRA_DECLINED, AgvnKeyCard.EXTRA};
    private static final String COVER = "customCoverArtPath";

    private AgvnNewVersion() {}

    /** {@code to}, just added, takes over what the player set for {@code from}. Reads and writes files. False: it did not. */
    static boolean take(Context ctx, Shortcut from, Shortcut to) {
        try {
            Map<String, String> old = AgvnReimport.extras(from.file);
            AgvnProfile was = AgvnReimport.profile(old.get(AgvnGameImporter.EXTRA_PROFILE_PATH));
            Map<String, String> gave = was != null ? AgvnReimport.given(old, was, DeviceTierManager.getRules(ctx)) : Collections.emptyMap();
            for (Map.Entry<String, String> e : taken(old, gave).entrySet())
                to.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
            File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
            AgvnNamedFiles.pictures(root, from.name, to.name);
            File cover = new File(from.getExtra(COVER));
            File copy = new File(to.container.getRootDir(), "app_data/cover_arts/" + to.name + ".png"); // as AgvnDuplicate
            if (cover.isFile() && FileUtils.copy(cover, copy)) to.putExtra(COVER, copy.getPath());
            if (toWindows(old.get(AgvnHtmlGame.EXTRA_RUNNER), to.getExtra(AgvnHtmlGame.EXTRA_RUNNER), AgvnGameVersions.exeOf(to)))
                to.putExtra(AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_WINE);
            to.saveData();
            new AgvnLightPrefs(ctx.getFilesDir()).carry(AgvnImportTwin.folderOf(from).getPath(), AgvnImportTwin.folderOf(to).getPath());
            choices(ctx, AgvnImportTwin.folderOf(from), AgvnImportTwin.folderOf(to));
            AgvnPlayRecord played = AgvnPlayTime.of(ctx, old.get("uuid"), from.name);
            to.genUUID();
            AgvnPlayRecord.add(AgvnPlayTime.dir(ctx), to.getExtra("uuid"), played.time, played.starts);
            PreLaunchCheck.applyUeConfig(ctx, to);
            AgvnOldVersion.note(ctx, from, to);
            return true;
        } catch (RuntimeException e) { // the game itself is added
            Log.w("AGVN", "settings of " + from.name + " not taken over", e);
            return false;
        }
    }

    /**
     * The extras the new card gets from {@code old}, the old one's ({@code gave}: what its profile gave it), "" for one it is
     * not to have. Not the mark that a key set is its own: it shows the same keys, and gets its own once they are edited.
     */
    static Map<String, String> taken(Map<String, String> old, Map<String, String> gave) {
        Map<String, String> out = new LinkedHashMap<>(AgvnReimport.kept(old, gave));
        out.remove(AgvnControlsFork.EXTRA_OWN);
        for (String key : OWN) out.put(key, old.getOrDefault(key, ""));
        return out;
    }

    /** What was picked in "Trang game" and of the plugins ({@link AgvnHtmlChoices}), kept by the address of the game's page. */
    @SuppressWarnings("unchecked")
    private static void choices(Context ctx, File from, File to) {
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        SharedPreferences kept = ctx.getSharedPreferences(AgvnHtmlChoices.FILE, 0);
        SharedPreferences.Editor edit = kept.edit();
        for (Map.Entry<String, Object> e : choices(kept.getAll(), AgvnHtmlGame.hostFor(root, new File(from, "index.html")),
                AgvnHtmlGame.hostFor(root, new File(to, "index.html"))).entrySet()) {
            if (e.getValue() instanceof Boolean) edit.putBoolean(e.getKey(), (Boolean) e.getValue());
            else if (e.getValue() instanceof Set) edit.putStringSet(e.getKey(), (Set<String>) e.getValue());
        }
        edit.apply();
    }

    /** Those of {@code kept} for the page at {@code from}, for the one at {@code to}, but where that has its own. */
    static Map<String, Object> choices(Map<String, ?> kept, String from, String to) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, ?> e : kept.entrySet()) {
            if (!e.getKey().endsWith("." + from)) continue;
            String there = e.getKey().substring(0, e.getKey().length() - from.length()) + to;
            if (!kept.containsKey(there)) out.put(there, e.getValue());
        }
        return out;
    }

    /** The player had the old version ({@code was}: its runner) on Windows and the new one is on "Chạy nhẹ" with an exe. */
    static boolean toWindows(String was, String now, File exe) {
        return AgvnHtmlGame.RUNNER_WINE.equals(was) && !now.isEmpty() && !AgvnHtmlGame.RUNNER_WINE.equals(now)
                && GameExeResolver.isExe(exe.getName()) && exe.isFile();
    }

    /** What the player is told of it; {@code saves}: what is said of the saves ({@link AgvnGameVersions#copyFolderSaves}), or null. */
    static String told(Context ctx, Shortcut to, String saves) {
        if (saves == null) saves = ctx.getString(R.string.agvn_import_done, to.name) + "\n\n" + ctx.getString(R.string.agvn_nc_ver_no_saves);
        return saves + "\n\n" + ctx.getString(R.string.agvn_nc_ver_taken);
    }
}
