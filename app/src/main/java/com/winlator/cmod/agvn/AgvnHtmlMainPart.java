/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.JavascriptInterface;

import com.winlator.cmod.R;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * The part of an Electron game that its page does not have: the main script, and the preload script it gives the page. A
 * game that keeps its saves or its data there died at its first call, or played on and never saved, and the app said
 * nothing. The two can run in the page (assets/agvn/html-electron-main.js), which is off until the player turns it on
 * ({@link AgvnHtmlChoices#MAIN}): at the bar of a game that stopped ({@link AgvnHtmlStop}), at the bar here, once, when
 * the page asks the main script for something of its saves, or in "Trang game". Only for a game whose main script serves
 * its page ({@link AgvnElectronMain#serves}). window.{@value #NAME} hears of both from the page, on WebView's thread.
 */
final class AgvnHtmlMainPart {
    static final String NAME = "AgvnMainPart";
    private static final String[] SCRIPTS = {"agvn/html-node-esm.js", "agvn/html-electron-side.js", "agvn/html-electron-main.js"};

    final AgvnElectronFiles files;
    private final AgvnHtmlActivity activity;
    private final File gameDir;
    /** The main script when it serves its page, else null. */
    private final Future<String> script;

    AgvnHtmlMainPart(AgvnHtmlActivity activity, File gameDir) {
        this.activity = activity;
        this.gameDir = gameDir;
        files = new AgvnElectronFiles(gameDir);
        script = AgvnPlayTime.DISK.submit(() -> {
            String js = AgvnElectronGame.mainScript(gameDir);
            return AgvnElectronMain.serves(js) ? js : null;
        });
    }

    private String script() {
        try {
            return script.get();
        } catch (ExecutionException | InterruptedException e) {
            return null;
        }
    }

    /** True for a game that has such a part. Waits for its main script to be read. */
    boolean there() {
        return script() != null;
    }

    /** {@code compatJs} with the two scripts, for a game whose player turned them on. */
    String with(String compatJs) {
        File main = AgvnElectronGame.main(gameDir);
        if (main == null) return compatJs;
        StringBuilder all = new StringBuilder("window.__agvnMain = " + AgvnHtmlKeys.js(files.path(main)) + ";\n").append(compatJs);
        for (String asset : SCRIPTS) all.append('\n').append(FileUtils.readString(activity, asset));
        return all.append('\n').toString();
    }

    /** The page sent the main script {@code channel}, a message about saves by its name, and it does not run. */
    @JavascriptInterface
    public void asked(String channel) {
        String js = script();
        if (js == null || !AgvnElectronMain.hears(js, channel) || !activity.choices.partFirstAsked()) return;
        Log.w("AGVN", "Electron game: its page asks the main script for " + channel);
        activity.runOnUiThread(this::tell);
    }

    /** The main script was turned on and did not run, for {@code why}. */
    @JavascriptInterface
    public void failed(String why) {
        Log.w("AGVN", "Electron game: its main script failed: " + why);
    }

    private void tell() {
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_main_save_title), activity.getString(R.string.agvn_nc_main_save),
                false, new AgvnWarningBar.Choice(R.string.agvn_nc_main_on, activity.choices::partOn),
                new AgvnWarningBar.Choice(R.string.agvn_logs_send, () -> {
                    String name = activity.getIntent().getStringExtra("shortcut_name");
                    AgvnLogShare.share(activity, name != null ? name : "", gameDir, this::tell);
                }), new AgvnWarningBar.Choice(R.string.agvn_close, null));
    }
}
