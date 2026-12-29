/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.TextView;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * The plugins of an RPG Maker MV/MZ game on "Chạy nhẹ", each with a switch: a game that one broken plugin stops opens
 * without it. In "Tự sửa lỗi" ({@link #offer}), on the bar over a game whose error names a plugin ({@link AgvnHtmlStop})
 * and in the game's menu ({@link AgvnHtmlChoices}). What is off is kept by the game's address and holds only while the game
 * runs (assets/agvn/html-plugins.js): no file of it changes, and every plugin can be turned on again in the same list.
 */
final class AgvnHtmlPlugins {
    static final String FIX = "plugins", SCRIPT = "agvn/html-plugins.js";
    private static final String KEY = "plugins.", LIST = "/js/plugins.js";
    /** The problems a plugin can be behind, besides every one a player reports. */
    private static final List<String> PROBLEMS = java.util.Arrays.asList("light-script-error", "light-frozen", "corrupt-files");
    /** Plugins that break the lines of a text by themselves. */
    private static final Pattern WRAPS = Pattern.compile("message.?core|word.?wrap|text.?wrap|line.?break|auto.?break|改行", Pattern.CASE_INSENSITIVE);

    private AgvnHtmlPlugins() {}

    /** The plugins switched on in the game whose first page is {@code index}, in its order; none when it has no list. */
    static List<String> of(File index) {
        try (InputStream in = open(index)) {
            return in != null ? names(in) : Collections.emptyList();
        } catch (IOException e) {
            Log.w("AGVN", "plugin list not read: " + e);
            return Collections.emptyList();
        }
    }

    private static InputStream open(File index) throws IOException {
        if (index.isFile()) {
            File list = AgvnHtmlFiles.resolve(index.getParentFile(), LIST);
            return list != null ? new FileInputStream(list) : null;
        }
        AgvnHtmlAsar asar = AgvnHtmlAsar.forPage(index);
        return asar != null ? asar.open(LIST) : null;
    }

    /** The names in js/plugins.js ("var $plugins = [{"name":"A","status":true,...},...];"), as far as it can be read. */
    static List<String> names(InputStream in) throws IOException {
        BufferedReader text = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder head = new StringBuilder(); // up to the "=" after $plugins: a comment before it may hold brackets
        for (int c; (c = text.read()) >= 0 && !(c == '=' && head.indexOf("$plugins") >= 0); ) head.append((char) c);
        Set<String> names = new LinkedHashSet<>();
        JsonReader json = new JsonReader(text);
        json.setLenient(true);
        try {
            json.beginArray();
            while (json.hasNext()) {
                if (json.peek() != JsonToken.BEGIN_OBJECT) {
                    json.skipValue();
                    continue;
                }
                String name = "";
                boolean on = false;
                json.beginObject();
                while (json.hasNext()) {
                    String key = json.nextName();
                    if (key.equals("name")) name = json.nextString();
                    else if (key.equals("status")) on = json.nextBoolean();
                    else json.skipValue();
                }
                json.endObject();
                if (on && !name.isEmpty()) names.add(name);
            }
        } catch (IOException | IllegalStateException e) {
            Log.w("AGVN", "plugin list read up to number " + names.size() + ": " + e);
        }
        return new ArrayList<>(names);
    }

    /** True when one of {@code names} breaks the lines of a message by itself. */
    static boolean wraps(List<String> names) {
        for (String name : names) if (WRAPS.matcher(name).find()) return true;
        return false;
    }

    /** Those of {@code names} whose file the errors of session {@code p} name, the first named first. */
    static List<String> suspects(Properties p, List<String> names) {
        StringBuilder said = new StringBuilder(p.getProperty(AgvnLightSession.ERROR, ""));
        for (String item : p.getProperty(AgvnLightSession.PAGE, "").split(" \\| ")) // a warning blames nobody
            if (item.contains("Error")) said.append(' ').append(item);
        said.append(' ').append(p.getProperty(AgvnLightSession.MISSING, ""));
        String text = AgvnHtmlFiles.decode(said.toString()).toLowerCase(Locale.ROOT);
        TreeMap<Integer, String> at = new TreeMap<>();
        for (String name : names) {
            String file = name.toLowerCase(Locale.ROOT) + ".js"; // "Folder/Name" in MZ
            int first = text.indexOf("/" + file), alone = text.indexOf("(" + file.substring(file.lastIndexOf('/') + 1) + ":");
            if (first < 0 || alone >= 0 && alone < first) first = alone;
            if (first >= 0) at.putIfAbsent(first, name);
        }
        return new ArrayList<>(at.values());
    }

    /** "Tắt thử plugin của game" among {@code fixes} for a problem a plugin can be behind. */
    static void offer(Activity a, Shortcut s, AgvnProblemCatalog.Finding f, List<AgvnFixes.Fix> fixes) {
        if (!AgvnHtmlGame.RUNNER_HTML.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))
                || !PROBLEMS.contains(f.id()) && !f.id().startsWith("report-")) return;
        File index = new File(s.getExtra(AgvnHtmlGame.EXTRA_INDEX));
        boolean rpgMaker = GameExeResolver.Engine.RPGMAKER_MV.name().equals(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        if (rpgMaker && (!index.isFile() || AgvnHtmlFiles.resolve(index.getParentFile(), LIST) != null))
            fixes.add(AgvnFixes.end(fixes), new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_plugins_fix), null));
    }

    private static SharedPreferences kept(Context ctx) {
        return ctx.getSharedPreferences(AgvnHtmlChoices.FILE, 0);
    }

    static Set<String> off(Context ctx, String host) {
        return kept(ctx).getStringSet(KEY + host, Collections.emptySet());
    }

    /** The script that keeps this game's plugins off, before every other; "" while all are on. */
    static String script(Context ctx, String host) {
        Set<String> off = off(ctx, host);
        String js = off.isEmpty() ? null : FileUtils.readString(ctx, SCRIPT);
        if (js == null) return "";
        List<String> names = new ArrayList<>();
        for (String name : off) names.add(AgvnHtmlKeys.js(name));
        return "window.__agvnPluginsOff = [" + String.join(", ", names) + "];\n" + js + "\n";
    }

    /**
     * The list of the game {@code name}, first page {@code index}: ticked is on, those an error named come first. {@code
     * start} once it is changed, {@code left} (may be null) when the player goes without.
     */
    static void open(Activity a, File index, String name, Runnable start, Runnable left) {
        AgvnPlayTime.DISK.execute(() -> {
            List<String> names = of(index);
            Properties p = AgvnLightSession.read(a);
            if (p.isEmpty()) p = AgvnPropsFile.load(AgvnLightSession.lastFile(a));
            List<String> first = String.valueOf(name).equals(p.getProperty(AgvnLightSession.NAME)) ? suspects(p, names) : Collections.emptyList();
            Set<String> all = new LinkedHashSet<>(first);
            all.addAll(names);
            String host = AgvnHtmlGame.hostFor(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), index);
            a.runOnUiThread(() -> show(a, new ArrayList<>(all), !first.isEmpty(), host, start, left != null ? left : () -> {}));
        });
    }

    private static void show(Activity a, List<String> names, boolean blamed, String host, Runnable start, Runnable left) {
        if (a.isFinishing() || a.isDestroyed()) return;
        Set<String> off = off(a, host);
        boolean[] on = new boolean[names.size()];
        for (int i = 0; i < on.length; i++) on[i] = !off.contains(names.get(i));
        TextView note = new TextView(a);
        note.setText(names.isEmpty() ? R.string.agvn_nc_plugins_none : blamed ? R.string.agvn_nc_plugins_blamed : R.string.agvn_nc_plugins_note);
        int space = Math.round(24 * a.getResources().getDisplayMetrics().density);
        note.setPadding(space, space / 2, space, 0);
        AlertDialog.Builder box = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_plugins).setView(note)
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> left.run()).setOnCancelListener(d -> left.run());
        if (!names.isEmpty()) box.setMultiChoiceItems(names.toArray(new String[0]), on, (d, i, now) -> on[i] = now)
                .setPositiveButton(R.string.agvn_nc_plugins_play, (d, w) -> {
                    Set<String> next = new HashSet<>();
                    for (int i = 0; i < on.length; i++) if (!on[i]) next.add(names.get(i));
                    keep(a, host, next, start);
                });
        if (!off.isEmpty()) box.setNeutralButton(R.string.agvn_nc_plugins_all, (d, w) -> keep(a, host, Collections.emptySet(), start));
        box.show();
    }

    private static void keep(Activity a, String host, Set<String> off, Runnable start) {
        kept(a).edit().putStringSet(KEY + host, off).apply();
        start.run();
    }
}
