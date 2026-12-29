/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.webkit.WebView;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * What the app adds to a web game's page that games ran without until now, so that it can be turned off for one game:
 * "Trang game" in the menu, on a page where one of these applies. What the player picked is kept by the game's address;
 * until then it depends on the day the game came to the library ({@link #EXTRA}).
 *
 * <p>{@link #LAYER}, a TyranoBuilder game: html-recover.js (its picture lost for good: the page is loaded again) and
 * html-stop.js (an error that stopped it is told). For a game added from now on, and for one whose page has reported an
 * error nobody caught, from its next start. Never the stand-ins for NW.js: with a require there, one such game took
 * jQuery for a module and lost it (03/11/2026).
 *
 * <p>{@link #WINDOW}, a page made for a window of a PC ({@link AgvnHtmlPcWindow}): laid out in that window and shown
 * smaller. Only for a game whose player turns it on: see {@link #WINDOW_ADDED}.
 *
 * <p>{@link #MAIN}, an Electron game whose main script serves its page ({@link AgvnHtmlMainPart}): that script runs too.
 * Only for a game whose player turns it on: no phone has run one yet.
 *
 * <p>An RPG Maker game: how its message window writes ({@link AgvnHtmlWriting}), its music ({@link AgvnHtmlMusic}), and
 * the list of its plugins ({@link AgvnHtmlPlugins}).
 *
 * <p>{@link #FILES}, a game that writes files with Node's fs ({@link AgvnHtmlDisk}): real files. See {@link #FILES_ADDED}.
 */
final class AgvnHtmlChoices {
    /** In the extras of a game added since these choices are there: they start turned on for it. */
    static final String EXTRA = "agvnWebPage", NEW = "1";
    static final String LAYER = "layer", WINDOW = "window", MAIN = "main", FILES = "files";
    /** WINDOW starts turned on for a game added from now on. Not before a phone has shown the sample page right. */
    private static final boolean WINDOW_ADDED = false;
    /** FILES too: not before a phone has kept a picture a plugin saved, after the game was left and opened again. */
    private static final boolean FILES_ADDED = false;
    static final String FILE = "agvn_web_page";

    private final AgvnHtmlActivity activity;
    private final SharedPreferences kept;
    private final String host;
    private final boolean tyrano;
    /** {@link AgvnHtmlPcWindow#of}, looked for in the background: only a page that uses it, or the menu, waits for it. */
    private final Future<int[]> size;
    /** The plugins of an RPG Maker game ({@link AgvnHtmlPlugins#of}), read in the background; null for another. */
    private final Future<List<String>> plugins;
    /** The page has written a file, or has some in the folder for them. */
    private volatile boolean writes;
    /** What an Electron game has beside its page; null for another game. */
    final AgvnHtmlMainPart part;
    private WebView web;
    private float width, height;

    /**
     * {@code tyrano}: a TyranoBuilder game in a folder, which gets nothing else of html-compat.js; {@code page}: looks for
     * the window of a PC its page was made for, null for a game that has none; {@code electron}: the folder of an Electron
     * game, or null; {@code rpgMaker}: an RPG Maker MV/MZ game in a folder.
     */
    AgvnHtmlChoices(AgvnHtmlActivity activity, String host, boolean tyrano, Callable<int[]> page, File electron,
            boolean rpgMaker) {
        part = electron != null ? new AgvnHtmlMainPart(activity, electron) : null;
        size = page != null ? AgvnPlayTime.DISK.submit(page) : null;
        plugins = rpgMaker ? AgvnPlayTime.DISK.submit(() -> AgvnHtmlPlugins.of(activity.index())) : null;
        this.activity = activity;
        this.host = host;
        this.tyrano = tyrano;
        kept = activity.getSharedPreferences(FILE, 0);
    }

    private boolean on(String what) {
        String key = what + "." + host;
        return kept.contains(key) ? kept.getBoolean(key, false) : (what.equals(LAYER) || what.equals(WINDOW) && WINDOW_ADDED || what.equals(FILES) && FILES_ADDED) && added();
    }

    /** True for a game added since {@link #EXTRA}. */
    private boolean added() {
        String card = activity.getIntent().getStringExtra("shortcut_path");
        return card != null && NEW.equals(AgvnHtmlGame.readExtras(new File(card)).get(EXTRA));
    }

    /** The scripts before the game's own, or null; {@code texts}: what they say, in the app's language. */
    String scripts(String texts) {
        if (!tyrano || !on(LAYER)) return null;
        String recover = FileUtils.readString(activity, "agvn/html-recover.js"), stop = FileUtils.readString(activity, "agvn/html-stop.js");
        return texts + "window.__agvnStory = true;\nwindow.__agvnText.glReloaded = "
                + AgvnHtmlKeys.js(activity.getString(R.string.agvn_nc_page_reloaded)) + ";\n" + recover + "\n" + stop + "\n";
    }

    /** {@code compatJs} with the main script of an Electron game, when that is turned on. */
    String withPart(String compatJs) {
        return part != null && on(MAIN) ? part.with(compatJs) : compatJs;
    }

    /** True when the game has a main script for its page, and it is turned on ({@code on}), or off. */
    boolean part(boolean on) {
        return part != null && on(MAIN) == on && part.there();
    }

    /** Turned on, and the game starts again with it. */
    void partOn() {
        kept.edit().putBoolean(MAIN + "." + host, true).apply();
        activity.recreate();
    }

    /** True the first time the page of this game asks for its main script, while that is off. */
    boolean partFirstAsked() {
        String key = "asked." + host;
        if (on(MAIN) || kept.contains(key)) return false;
        kept.edit().putBoolean(key, true).apply();
        return true;
    }

    /** The files the page in {@code root}, first page {@code index}, writes. */
    AgvnHtmlDisk disk(File root, File index) {
        writes = on(FILES);
        return new AgvnHtmlDisk(root, () -> AgvnHtmlStorePlace.folder(AgvnLightGame.folderOf(index),
                new File(SettingsFragment.DEFAULT_WINLATOR_PATH)), writes, () -> writes = true);
    }

    /** The scripts for how an RPG Maker game writes and for its music; "" for another, and while nothing is turned on. */
    String writing() {
        return plugins == null ? "" : AgvnHtmlMusic.script(this::on) + AgvnHtmlWriting.script(this::on, asset -> FileUtils.readString(activity, asset));
    }

    private int[] size() {
        return got(size);
    }

    private static <T> T got(Future<T> read) {
        try {
            return read != null ? read.get() : null;
        } catch (ExecutionException | InterruptedException e) {
            return null;
        }
    }

    /** The script that lays the page out in its window of a PC, before every other; "" for a page that is not to be. */
    String window(WebView web) {
        int[] pc = size != null && on(WINDOW) ? size() : null;
        String js = pc != null ? FileUtils.readString(activity, AgvnHtmlPcWindow.SCRIPT) : null;
        if (js == null) return "";
        this.web = web;
        web.getSettings().setUseWideViewPort(true); // its scale below 1, as in Chrome
        web.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> fit(r - l, b - t));
        return "window.__agvnPcWindow = [" + pc[0] + ", " + pc[1] + "];\n" + js + "\n";
    }

    /** The page's place on the screen: told when it changes, but not when only the keyboard takes a part of its height. */
    private void fit(int w, int h) {
        if (w == width && h <= height) return;
        width = w;
        height = h;
        loaded();
    }

    /** As the page has loaded: it began with the size of the whole screen. */
    void loaded() {
        if (web == null || width == 0) return;
        float density = activity.getResources().getDisplayMetrics().density;
        web.evaluateJavascript("window.__agvnFit&&__agvnFit(" + width / density + "," + height / density + ")", null);
    }

    /** {@code problems} with an ear for an error the game's page did not catch. */
    Consumer<String> hears(Consumer<String> problems) {
        if (!tyrano) return problems;
        return problem -> {
            if (error(problem) && !kept.contains(LAYER + "." + host)) kept.edit().putBoolean(LAYER + "." + host, true).apply();
            problems.accept(problem);
        };
    }

    /** True for an error of the game's scripts; a sound stopped before it began is none. */
    static boolean error(String problem) {
        return problem.startsWith("Uncaught") && !problem.contains("AbortError");
    }

    /** The menu's row, or 0 when there is nothing to choose. */
    int label() {
        if (plugins != null) return R.string.agvn_nc_words;
        return tyrano || size() != null || part != null && part.there() || writes ? R.string.agvn_nc_page : 0;
    }

    void open() {
        List<String> names = new ArrayList<>(), keys = new ArrayList<>();
        if (tyrano) {
            names.add(activity.getString(R.string.agvn_nc_page_layer));
            keys.add(LAYER);
        }
        int[] pc = size();
        if (pc != null) {
            names.add(activity.getString(R.string.agvn_nc_page_window, pc[0], pc[1]));
            keys.add(WINDOW);
        }
        if (part != null && part.there()) {
            names.add(activity.getString(R.string.agvn_nc_page_main));
            keys.add(MAIN);
        }
        if (writes) {
            names.add(activity.getString(R.string.agvn_nc_page_files));
            keys.add(FILES);
        }
        List<String> its = got(plugins);
        if (its != null) {
            List<Integer> words = new ArrayList<>();
            AgvnHtmlWriting.rows(its, keys, words);
            for (int word : words) names.add(activity.getString(word));
            if (AgvnHtmlMusic.fits(activity.index())) {
                names.add(activity.getString(R.string.agvn_nc_words_music));
                keys.add(AgvnHtmlMusic.EARLY);
            }
        }
        boolean[] now = new boolean[keys.size()];
        for (int i = 0; i < now.length; i++) now[i] = on(keys.get(i));
        TextView lost = new TextView(activity);
        lost.setText(R.string.agvn_nc_reload_detail);
        int space = Math.round(24 * activity.getResources().getDisplayMetrics().density);
        lost.setPadding(space, space / 2, space, 0);
        AlertDialog.Builder box = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        if (its != null && !its.isEmpty()) box.setNeutralButton(R.string.agvn_nc_plugins, (d, w) -> AgvnHtmlPlugins.open(activity,
                activity.index(), activity.getIntent().getStringExtra("shortcut_name"), activity::recreate, null));
        box.setTitle(label())
                .setMultiChoiceItems(names.toArray(new String[0]), now, (d, i, on) -> now[i] = on)
                .setView(lost)
                .setNegativeButton(R.string.agvn_cancel, null)
                .setPositiveButton(R.string.agvn_nc_reload_yes, (d, w) -> {
                    SharedPreferences.Editor edit = kept.edit();
                    for (int i = 0; i < now.length; i++) edit.putBoolean(keys.get(i) + "." + host, now[i]);
                    edit.apply();
                    activity.recreate();
                }).show();
    }
}
