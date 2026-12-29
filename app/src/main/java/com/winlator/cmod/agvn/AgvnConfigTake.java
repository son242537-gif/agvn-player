/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;

/**
 * "Nhận cấu hình" in a game's menu: the text or the file a friend made with "Chia sẻ cấu hình" ({@link AgvnConfigShare}) is
 * read ({@link AgvnConfigRead}), what it changes is shown, and only then put on the game; the same place takes it back.
 */
public final class AgvnConfigTake {
    /** A text with a key set in it is some 20 KB. */
    private static final int LARGEST = 1 << 20;
    /** Settings named one by one before they are changed; more are counted. */
    private static final int MOST = 8;

    /** What the player is shown, and what is done on his yes. */
    private static final class Plan {
        AgvnConfigRead read;
        AgvnConfigRead.Changes changes;
        String text = "";
    }

    private AgvnConfigTake() {}

    /** {@code pickFile} asks for a file, for {@link #file}; {@code changed} runs once the game has other settings. */
    public static void open(Activity a, Shortcut s, Runnable pickFile, Runnable changed) {
        AgvnSaveDialogs.read(a, R.string.agvn_nc_cfg_unread, () -> AgvnConfigRead.canGoBack(AgvnGoodConfig.load(a, s)), taken -> {
            List<String> ways = new ArrayList<>(Arrays.asList(a.getString(R.string.agvn_nc_cfg_paste), a.getString(R.string.agvn_nc_cfg_file)));
            if (taken) ways.add(a.getString(R.string.agvn_nc_cfg_back));
            new AlertDialog.Builder(a).setTitle(R.string.agvn_nc_cfg_take).setItems(ways.toArray(new String[0]), (d, which) -> {
                if (which == 1) pickFile.run();
                else if (which == 2) run(a, () -> back(a, s), changed);
                else {
                    String text = copied(a);
                    if (text.trim().isEmpty()) AgvnSaveDialogs.message(a, a.getString(R.string.agvn_nc_cfg_empty, a.getString(R.string.agvn_ui_library_share_config)));
                    else show(a, s, () -> text, changed);
                }
            }).setNegativeButton(R.string.agvn_cancel, null).show();
        }, () -> {});
    }

    /** The file the player picked. */
    public static void file(Activity a, Shortcut s, Uri uri, Runnable changed) {
        show(a, s, () -> {
            try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] block = new byte[8192];
                for (int n; in != null && out.size() < LARGEST && (n = in.read(block)) > 0; ) out.write(block, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        }, changed);
    }

    private static void run(Activity a, Callable<String> job, Runnable changed) {
        AgvnSaveDialogs.run(a, R.string.agvn_nc_cfg_working, R.string.agvn_nc_cfg_failed, job, changed);
    }

    private static String copied(Activity a) {
        ClipboardManager board = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = board != null ? board.getPrimaryClip() : null;
        CharSequence text = clip != null && clip.getItemCount() > 0 ? clip.getItemAt(0).getText() : null;
        return text == null ? "" : text.toString();
    }

    private static void show(Activity a, Shortcut s, Callable<String> text, Runnable changed) {
        AgvnSaveDialogs.read(a, R.string.agvn_nc_cfg_unread, () -> plan(a, AgvnShortcutReload.of(s), AgvnConfigRead.of(text.call())), plan -> {
            if (plan.changes == null || plan.changes.settings.isEmpty() && plan.read.keys == null) {
                AgvnSaveDialogs.message(a, plan.text);
                return;
            }
            new AlertDialog.Builder(a).setTitle(R.string.agvn_nc_cfg_take).setMessage(plan.text)
                    .setPositiveButton(R.string.agvn_nc_cfg_use, (d, w) -> run(a, () -> put(a, s, plan), changed))
                    .setNegativeButton(R.string.agvn_cancel, null).show();
        }, () -> {});
    }

    private static Plan plan(Activity a, Shortcut s, AgvnConfigRead read) {
        Plan plan = new Plan();
        plan.read = read;
        if (read == null) {
            plan.text = a.getString(R.string.agvn_nc_cfg_not_one, a.getString(R.string.agvn_ui_library_share_config));
            return plan;
        }
        boolean light = AgvnRunMode.isLight(s), sameGpu = read.gpu.equals(AgvnDeviceFacts.gpu(a));
        Map<String, String> extras = AgvnReimport.extras(s.file), here = AgvnConfigShare.environment(s.container);
        AgvnConfigRead.Changes changes = plan.changes = read.changes(extras, here, sameGpu, light);
        List<String> gone = versions(a, s, changes.settings, extras, here);

        List<String> out = new ArrayList<>();
        out.add(a.getString(R.string.agvn_nc_cfg_of, read.game));
        String engine = extras.getOrDefault(AgvnGameImporter.EXTRA_ENGINE, "");
        // a web game packed in one file is of no known engine until its pages are unpacked, on one phone and not the other
        String unknown = GameExeResolver.Engine.UNKNOWN.name();
        boolean told = !Arrays.asList("", unknown).contains(read.engine) && !Arrays.asList("", unknown).contains(engine);
        if (told && !read.engine.equals(engine)) out.add(a.getString(R.string.agvn_nc_cfg_other_game));
        if (changes.settings.isEmpty() && read.keys == null) out.add(a.getString(R.string.agvn_nc_cfg_same));
        else out.add(a.getString(R.string.agvn_nc_cfg_will) + AgvnConfigLabels.lines(a, changes.settings, extras, here, MOST)
                + (read.keys == null ? "" : "\n• " + a.getString(R.string.agvn_nc_cfg_keys, name(read, s))));
        if (read.keysMissing) out.add(a.getString(R.string.agvn_nc_cfg_keys_missing));
        if (!sameGpu) out.add(a.getString(R.string.agvn_nc_cfg_other_phone, read.gpu.isEmpty() ? "?" : read.gpu));
        if (!gone.isEmpty()) out.add(a.getString(R.string.agvn_nc_cfg_versions, String.join(", ", gone)));
        if (AgvnHtmlGame.isLight(read.runner) != light) out.add(a.getString(R.string.agvn_nc_cfg_runner, a.getString(R.string.agvn_runner_action)));
        else if (!light && !read.wine.isEmpty() && !read.wine.equals(s.container.getWineVersion())) out.add(a.getString(R.string.agvn_nc_cfg_wine, read.wine));
        if (!changes.left.isEmpty()) out.add(a.getString(R.string.agvn_nc_cfg_left, changes.left.size()));
        plan.text = String.join("\n\n", out);
        return plan;
    }

    /** Versions {@code settings} name that this phone does not have go out of them; their names. */
    private static List<String> versions(Activity a, Shortcut s, Map<String, String> settings, Map<String, String> extras, Map<String, String> here) {
        boolean arm64ec = s.container.getWineVersion().toLowerCase(Locale.ROOT).contains("arm64ec");
        String key = "graphicsDriverConfig", config = "dxwrapperConfig";
        List<String> gone = AgvnWholeVersions.fit(settings, arm64ec ? "WOWBox64" : "Box64", AgvnWholeVersions.here(a),
                extras.getOrDefault(config, ""), here.get(config));
        String driver = AgvnFixEdits.configValue(settings.get(key), "version", ';'), now = extras.getOrDefault(key, here.get(key)),
                was = AgvnFixEdits.configValue(now, "version", ';');
        if (!driver.isEmpty() && !driver.equals(was) && !DriverSafety.isUsable(a, driver)) {
            gone.add(driver);
            settings.put(key, AgvnFixEdits.withConfigValue(settings.get(key), "version", was, ';'));
        }
        String drawing = settings.getOrDefault("rendererDriverId", "");
        if (!drawing.isEmpty() && !DriverSafety.isUsable(a, drawing)) {
            if (!gone.contains(drawing)) gone.add(drawing);
            settings.remove("rendererDriverId");
        }
        for (String each : new String[]{key, config}) // nothing is left of it
            if (settings.containsKey(each) && settings.get(each).equals(extras.getOrDefault(each, here.get(each)))) settings.remove(each);
        return gone;
    }

    private static String name(AgvnConfigRead read, Shortcut s) {
        String name = AgvnWholeKeys.name(read.keys);
        return name.isEmpty() ? s.name : name;
    }

    private static String put(Activity a, Shortcut shown, Plan plan) throws IOException {
        Shortcut s = AgvnShortcutReload.of(shown);
        Map<String, String> was = AgvnReimport.extras(s.file), had = AgvnRepair.snapshot(s), settings = plan.changes.settings;
        if (AgvnDxvk3.DXVK.equals(AgvnFixEdits.configValue(settings.get("dxwrapperConfig"), "version", ','))
                && !AgvnDxvk3.DXVK.equals(AgvnFixEdits.configValue(AgvnFixes.dxvkConfig(s), "version", ',')))
            AgvnDxvk3.keepBefore(s); // it may not run on this game's Proton or driver
        for (Map.Entry<String, String> e : settings.entrySet()) s.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
        if (settings.containsKey("dxwrapperConfig")) // on a Mali: what unpacks this one's textures
            AgvnBcnLayer.follow(s, AgvnDeviceFacts.gpu(a), AgvnFixEdits.configValue(settings.get("dxwrapperConfig"), "version", ','));
        if (plan.read.keys != null) {
            new InputControlsManager(a).getProfiles(); // the app's own sets come first: it copies them only into an empty folder
            File sets = InputControlsManager.getProfilesDir(a);
            int set = AgvnWholeKeys.put(sets, plan.read.keys, name(plan.read, s));
            if (set <= 0) throw new IOException(a.getString(R.string.agvn_sets_failed));
            for (Map.Entry<String, String> e : AgvnKeySets.pickExtras(set).entrySet()) s.putExtra(e.getKey(), e.getValue());
        }
        s.saveData();
        Map<String, String> now = AgvnReimport.extras(s.file);
        if (now.equals(was)) return a.getString(plan.read.keys != null && settings.isEmpty() ? R.string.agvn_nc_cfg_same : R.string.agvn_nc_cfg_failed);
        Properties state = AgvnGoodConfig.load(a, s);
        if (AgvnTuneRules.on(state)) { // not measured, and only this much of the settings is the app's own change
            AgvnTuneRules.keep(state, AgvnRepair.before(state), had);
            AgvnRepair.clear(state);
        }
        AgvnConfigRead.remember(state, was, now);
        AgvnGoodConfig.save(a, s, state);
        return a.getString(R.string.agvn_nc_cfg_done, a.getString(R.string.agvn_nc_cfg_take), a.getString(R.string.agvn_nc_cfg_back));
    }

    private static String back(Activity a, Shortcut shown) {
        Shortcut s = AgvnShortcutReload.of(shown);
        Properties state = AgvnGoodConfig.load(a, s);
        for (Map.Entry<String, String> e : AgvnConfigRead.back(state, AgvnReimport.extras(s.file)).entrySet())
            s.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
        s.saveData();
        AgvnConfigRead.forget(state);
        AgvnGoodConfig.save(a, s, state);
        return a.getString(R.string.agvn_nc_cfg_undone);
    }
}
