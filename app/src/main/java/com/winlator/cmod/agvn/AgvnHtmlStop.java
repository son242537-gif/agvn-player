/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * An error has stopped a web game (window.__agvnFatal: html-compat.js, html-recover.js, html-stop.js): a bar over it
 * says so and offers at once what "Tự sửa lỗi" offered only back in the library, "Chạy bằng Windows" and "Gửi nhật ký",
 * as the other "Chạy nhẹ" runners do. One row of buttons at the top: the engine's own message and its Retry button, in
 * the middle of the screen, stay in reach, and once Retry gets the game going again the bar goes. A script that an old
 * WebView could not read is told as that, with the way to update it ({@link AgvnOldWebView}). The library does not ask
 * again about an error the player answered here. On the UI thread, but the files.
 */
final class AgvnHtmlStop {
    /** Fixes of the problem catalogue, and its problem for a file the game lacks. */
    static final String WINDOWS = "run-windows", LOGS = "send-logs", FILES = "corrupt-files";
    /** Opens the page that updates the phone's WebView. */
    static final String UPDATE = "update-webview";
    /** Turns on the main script of an Electron game ({@link AgvnHtmlMainPart}). */
    static final String PART = "main-part";
    /** How much of a page game's error the bar shows. */
    private static final int BRIEF = 120;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private final AgvnHtmlActivity activity;
    private final WebView web;
    private final File folder;
    private final boolean rpgMaker, electron;
    private final String userAgent;
    /** The error the game stands still for; "" while it runs. */
    private String error = "";
    private boolean up;
    /** "Đóng": no more bars in this session; the library still hears of a later error, and of a game that went on. */
    private boolean closed;

    private AgvnHtmlStop(AgvnHtmlActivity activity, WebView web, File folder, boolean rpgMaker, boolean electron) {
        this.activity = activity;
        this.web = web;
        this.folder = folder;
        this.rpgMaker = rpgMaker;
        this.electron = electron;
        this.userAgent = web.getSettings().getUserAgentString();
    }

    /** Looks for an error every {@link AgvnHtmlConsole#FATAL_POLL_MS} until the game is left. */
    static void watch(AgvnHtmlActivity activity, WebView web, File folder, boolean rpgMaker, boolean electron) {
        new AgvnHtmlStop(activity, web, folder, rpgMaker, electron).next();
    }

    private void next() {
        web.postDelayed(() -> {
            if (over()) return;
            web.evaluateJavascript(AgvnHtmlConsole.FATAL, v -> {
                if (over()) return;
                seen(AgvnHtmlConsole.unquote(v));
                next();
            });
        }, AgvnHtmlConsole.FATAL_POLL_MS);
    }

    private boolean over() {
        return activity.isFinishing() || activity.isDestroyed();
    }

    private void seen(String now) {
        if (now.equals(error)) return;
        error = now;
        if (up) AgvnWarningBar.hide(activity);
        up = false;
        IO.execute(() -> {
            if (now.isEmpty()) AgvnLightSession.wentOn(activity);
            else look(now);
        });
    }

    /** The error is kept for "Tự sửa lỗi", and the bar offers what the library would for it. Off the UI thread. */
    private void look(String stop) {
        try {
            AgvnLightSession.error(activity, stop);
            Properties session = AgvnLightSession.read(activity);
            Shortcut s = AgvnLightDoctor.game(activity, session);
            AgvnProblemCatalog.Finding f = AgvnDoctor.catalog(activity).find(AgvnLightDoctor.evidence(session, null, null));
            List<String> fixes = new ArrayList<>();
            if (s != null && f != null) for (AgvnFixes.Fix fix : AgvnFixes.applicable(activity, s, f, AgvnGoodConfig.load(activity, s)))
                fixes.add(fix.id);
            if (AgvnHtmlPlugins.suspects(session, AgvnHtmlPlugins.of(activity.index())).isEmpty()) // the error names none of them
                fixes.remove(AgvnHtmlPlugins.FIX);
            boolean files = f != null && FILES.equals(f.id());
            AgvnOldWebView old = files ? null // else the error, or one its scripts gave before it
                    : AgvnOldWebView.behind(activity, userAgent, stop, session.getProperty(AgvnLightSession.PAGE));
            List<String> offers = offers(fixes, electron, old != null && old.canUpdate(), !files && activity.choices.part(false));
            activity.runOnUiThread(() -> show(stop, files, old, offers, s));
        } catch (RuntimeException e) {
            Log.w("AGVN", "stopped web game: no bar", e);
        }
    }

    /**
     * The bar's buttons, in order: the WebView's {@code update}; the {@code part} of the game that is off; its
     * plugins, when the error names one; Windows when it is among the library's {@code fixes}
     * (the game has an exe, and Windows was not tried in vain); and always the logs, before Windows for an Electron
     * game, which often freezes there.
     */
    static List<String> offers(List<String> fixes, boolean electron, boolean update, boolean part) {
        List<String> offers = new ArrayList<>();
        if (update) offers.add(UPDATE);
        if (part) offers.add(PART);
        if (fixes.contains(AgvnHtmlPlugins.FIX)) offers.add(AgvnHtmlPlugins.FIX);
        if (fixes.contains(WINDOWS) && !electron) offers.add(WINDOWS);
        offers.add(LOGS);
        if (fixes.contains(WINDOWS) && electron) offers.add(WINDOWS);
        return offers;
    }

    /** {@code files}: the game lacks a file, which the library explains at length once the game is left. */
    private void show(String stop, boolean files, AgvnOldWebView old, List<String> offers, Shortcut s) {
        if (closed || over() || !stop.equals(error)) return; // the last: the game went on meanwhile
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        for (String offer : offers) choices.add(offer.equals(WINDOWS)
                ? new AgvnWarningBar.Choice(R.string.agvn_runner_confirm_yes, () -> windows(stop, s))
                : offer.equals(PART) ? new AgvnWarningBar.Choice(R.string.agvn_nc_main_on, () -> {
                    answered(stop, files);
                    activity.choices.partOn();
                })
                : offer.equals(AgvnHtmlPlugins.FIX) ? new AgvnWarningBar.Choice(R.string.agvn_nc_plugins_off, () -> {
                    answered(stop, files);
                    AgvnHtmlPlugins.open(activity, activity.index(), activity.getIntent().getStringExtra("shortcut_name"),
                            activity::recreate, () -> show(stop, files, old, offers, s));
                })
                : offer.equals(UPDATE) ? new AgvnWarningBar.Choice(R.string.agvn_update_now, () -> {
                    answered(stop, files);
                    old.openUpdate(activity);
                    show(stop, files, old, offers, s); // there again when the player comes back
                }) : new AgvnWarningBar.Choice(R.string.agvn_logs_send, () -> {
                    answered(stop, files);
                    String name = activity.getIntent().getStringExtra("shortcut_name");
                    AgvnLogShare.share(activity, name != null ? name : "", folder, () -> show(stop, files, old, offers, s));
                }));
        choices.add(new AgvnWarningBar.Choice(R.string.agvn_close, () -> {
            answered(stop, files);
            closed = true;
        }));
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_rgss_failed_title), detail(stop, files, old, offers),
                false, choices.toArray(new AgvnWarningBar.Choice[0]));
        up = true;
    }

    private String detail(String stop, boolean files, AgvnOldWebView old, List<String> offers) {
        if (stop.equals(activity.getString(R.string.agvn_ui_agvn1_html_gl_lost_again))) return stop; // says what to do
        int text = files ? R.string.agvn_nc_stop_files : offers.contains(AgvnHtmlPlugins.FIX) && !offers.contains(UPDATE)
                ? R.string.agvn_nc_stop_plugin : offers.contains(UPDATE) ? R.string.agvn_nc_stop_webview_update
                : offers.contains(PART) ? R.string.agvn_nc_main_off : electron && activity.choices.part(true) ? R.string.agvn_nc_main_lacks
                : !offers.contains(WINDOWS) ? R.string.agvn_nc_stop_logs
                : offers.get(0).equals(WINDOWS) ? R.string.agvn_nc_stop_windows : R.string.agvn_nc_stop_logs_windows;
        String why = old == null ? "" : activity.getString(R.string.agvn_nc_stop_webview_old, old.name, old.version) + " ";
        String brief = stop.length() > BRIEF ? stop.substring(0, BRIEF) + "…" : stop;
        return why + activity.getString(text) + (rpgMaker ? "" : "\n" + brief); // RPG Maker's is on its own screen
    }

    private void answered(String stop, boolean files) {
        up = false;
        if (!files) IO.execute(() -> AgvnLightSession.shown(activity, stop));
    }

    /** The game goes on in Windows; back here with the same error, Windows is not offered again. */
    private void windows(String stop, Shortcut s) {
        answered(stop, false);
        IO.execute(() -> {
            Properties state = AgvnGoodConfig.load(activity, s);
            AgvnGoodConfig.addTried(state, WINDOWS);
            AgvnGoodConfig.save(activity, s, state);
        });
        activity.switchToWindows();
    }
}
